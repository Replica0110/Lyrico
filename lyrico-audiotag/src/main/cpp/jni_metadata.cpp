#include "jni_metadata.h"
#include "tag_writer.h"

#include <apefile.h>
#include <id3v1genres.h>
#include <mp4file.h>
#include <algorithm>
#include <limits>
#include <stdexcept>
#include <string>
#include <vector>

namespace {

using TagLib::ByteVector;
using TagLib::String;
using Pictures = TagLib::List<TagLib::VariantMap>;

jclass metadataClass, pictureClass, mapClass, stringClass;
jmethodID newMetadata, newPicture, newMap, put, ownerRank;
jmethodID getData, getMimeType, getDescription, getPictureType;

// Leave any pending Java exception intact and stop native work immediately.
void check(JNIEnv *env) {
    if (env->ExceptionCheck()) throw std::runtime_error("JNI call failed");
}

jclass loadClass(JNIEnv *env, const char *name) {
    auto local = env->FindClass(name);
    check(env);
    auto global = static_cast<jclass>(env->NewGlobalRef(local));
    env->DeleteLocalRef(local);
    check(env);
    return global;
}

jstring toJava(JNIEnv *env, const String &value) {
    // TagLib stores UTF-16 code units even on platforms with 32-bit wchar_t.
    const std::vector<jchar> data(value.begin(), value.end());
    auto text = env->NewString(data.data(), static_cast<jsize>(data.size()));
    check(env);
    return text;
}

String takeString(JNIEnv *env, jobject local) {
    check(env);
    if (!local) throw std::invalid_argument("Missing text");
    auto text = static_cast<jstring>(local);
    const auto length = env->GetStringLength(text);
    std::vector<jchar> data(length);
    if (length > 0) env->GetStringRegion(text, 0, length, data.data());
    env->DeleteLocalRef(text);
    check(env);
    return String(std::wstring(data.begin(), data.end()));
}

jbyteArray toBytes(JNIEnv *env, const ByteVector &data) {
    if (data.size() > std::numeric_limits<jsize>::max()) {
        throw std::length_error("Artwork exceeds JVM array size");
    }
    const auto size = static_cast<jsize>(data.size());
    auto bytes = env->NewByteArray(size);
    check(env);
    env->SetByteArrayRegion(bytes, 0, size, reinterpret_cast<const jbyte *>(data.data()));
    check(env);
    return bytes;
}

jobject toPropertyMap(JNIEnv *env, const TagLib::PropertyMap &properties) {
    auto map = env->NewObject(mapClass, newMap, static_cast<jint>(properties.size()));
    check(env);
    for (const auto &[key, values] : properties) {
        auto array = env->NewObjectArray(static_cast<jsize>(values.size()), stringClass, nullptr);
        check(env);
        jsize i = 0;
        for (const auto &value : values) {
            auto text = toJava(env, value);
            env->SetObjectArrayElement(array, i++, text);
            env->DeleteLocalRef(text);
            check(env);
        }
        auto name = toJava(env, key);
        env->CallObjectMethod(map, put, name, array);
        env->DeleteLocalRef(name);
        env->DeleteLocalRef(array);
        check(env);
    }
    return map;
}

jobjectArray toPictureArray(JNIEnv *env, const Pictures &pictures) {
    const auto count = std::count_if(pictures.begin(), pictures.end(), [](const auto &picture) {
        return !picture.value("data").toByteVector().isEmpty();
    });
    auto array = env->NewObjectArray(static_cast<jsize>(count), pictureClass, nullptr);
    check(env);
    jsize index = 0;
    for (const auto &picture : pictures) {
        const auto data = picture.value("data").toByteVector();
        if (data.isEmpty()) continue;
        if (env->PushLocalFrame(6) < 0) check(env);
        auto bytes = toBytes(env, data);
        auto mime = toJava(env, picture.value("mimeType").toString());
        auto description = toJava(env, picture.value("description").toString());
        auto type = toJava(env, picture.value("pictureType").toString());
        auto image = env->NewObject(pictureClass, newPicture, bytes, mime, description, type);
        check(env);
        env->SetObjectArrayElement(array, index++, image);
        env->PopLocalFrame(nullptr);
        check(env);
    }
    return array;
}

} // namespace

extern "C" JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *) {
    JNIEnv *env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) return JNI_ERR;
    try {
        auto method = [env](jclass cls, const char *name, const char *signature) {
            auto id = env->GetMethodID(cls, name, signature);
            check(env);
            return id;
        };
        metadataClass = loadClass(env, "com/lonx/audiotag/internal/NativeMetadata");
        newMetadata = method(metadataClass, "<init>",
                             "(IIIIIILjava/util/HashMap;[Lcom/lonx/audiotag/model/AudioPicture;)V");
        pictureClass = loadClass(env, "com/lonx/audiotag/model/AudioPicture");
        newPicture = method(pictureClass, "<init>",
                            "([BLjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V");
        getData = method(pictureClass, "getData", "()[B");
        getMimeType = method(pictureClass, "getMimeType", "()Ljava/lang/String;");
        getDescription = method(pictureClass, "getDescription", "()Ljava/lang/String;");
        getPictureType = method(pictureClass, "getPictureType", "()Ljava/lang/String;");
        mapClass = loadClass(env, "java/util/HashMap");
        newMap = method(mapClass, "<init>", "(I)V");
        put = method(mapClass, "put", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");
        stringClass = loadClass(env, "java/lang/String");
        ownerRank = env->GetStaticMethodID(metadataClass, "ownerRank",
                                           "(Ljava/lang/String;Ljava/lang/String;)I");
        check(env);
        return JNI_VERSION_1_6;
    } catch (...) {
        return JNI_ERR;
    }
}

extern "C" JNIEXPORT void JNI_OnUnload(JavaVM *vm, void *) {
    JNIEnv *env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) return;
    for (auto cls : {metadataClass, pictureClass, mapClass, stringClass}) env->DeleteGlobalRef(cls);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_lonx_audiotag_TagLib_id3GenreName(JNIEnv *env, jclass, jint index) {
    try {
        const auto name = TagLib::ID3v1::genre(index);
        return name.isEmpty() ? nullptr : toJava(env, name);
    } catch (...) {
        return nullptr;
    }
}

namespace lyrico {

jobject toMetadata(JNIEnv *env, TagLib::File &file, bool readPictures) {
    const auto *audio = file.audioProperties();
    auto properties = toPropertyMap(env, file.properties());
    auto images = toPictureArray(env, readPictures ? file.complexProperties("PICTURE") : Pictures{});
    const int support = dynamic_cast<TagLib::MP4::File *>(&file) ? 0
                      : dynamic_cast<TagLib::APE::File *>(&file) ? 1 : 2;
    return env->NewObject(metadataClass, newMetadata,
                          audio ? audio->lengthInMilliseconds() : 0, audio ? audio->bitrate() : 0,
                          audio ? audio->sampleRate() : 0, audio ? audio->channels() : 0,
                          readRating(file), support, properties, images);
}

jbyteArray selectPicture(JNIEnv *env, TagLib::File &file, jobjectArray types,
                         jstring description, bool fallbackToAny) {
    const auto pictures = file.complexProperties("PICTURE");
    const bool matchOwner = description && env->GetStringLength(description) > 0;
    const auto count = env->GetArrayLength(types);
    std::vector<String> priority;
    for (jsize i = 0; i < count; ++i) {
        priority.push_back(takeString(env, env->GetObjectArrayElement(types, i)));
    }

    // Prefer owner matches across all types, then unassigned pictures, then any image.
    ByteVector selected;
    const auto any = priority.size() * 2;
    auto best = fallbackToAny ? any + 1 : any;
    for (const auto &picture : pictures) {
        auto data = picture.value("data").toByteVector();
        if (data.isEmpty()) continue;
        auto it = std::find(priority.begin(), priority.end(), picture.value("pictureType").toString());
        auto rank = any;
        if (it != priority.end()) {
            rank = static_cast<size_t>(it - priority.begin());
            if (matchOwner) {
                auto text = toJava(env, picture.value("description").toString());
                const auto owner = env->CallStaticIntMethod(metadataClass, ownerRank, text, description);
                env->DeleteLocalRef(text);
                check(env);
                if (owner == 1) rank += priority.size();
                else if (owner == 2) rank = any;
            }
        }
        if (rank < best) {
            selected = data;
            best = rank;
            if (best == 0) break;
        }
    }
    return selected.isEmpty() ? nullptr : toBytes(env, selected);
}

TagLib::PropertyMap toUpdates(JNIEnv *env, jobjectArray keys, jobjectArray values) {
    TagLib::PropertyMap updates;
    const auto count = env->GetArrayLength(keys);
    if (env->GetArrayLength(values) != count) throw std::invalid_argument("Missing tag values");
    for (jsize i = 0; i < count; ++i) {
        auto key = takeString(env, env->GetObjectArrayElement(keys, i));
        auto value = takeString(env, env->GetObjectArrayElement(values, i));
        updates[key] = TagLib::StringList(value);
    }
    return updates;
}

Pictures toPictures(JNIEnv *env, jobjectArray pictures) {
    Pictures result;
    const auto count = env->GetArrayLength(pictures);
    for (jsize i = 0; i < count; ++i) {
        auto image = env->GetObjectArrayElement(pictures, i);
        check(env);
        if (!image) throw std::invalid_argument("Missing picture");
        auto bytes = static_cast<jbyteArray>(env->CallObjectMethod(image, getData));
        check(env);
        const auto size = env->GetArrayLength(bytes);
        if (!size) throw std::invalid_argument("Empty picture");
        ByteVector data(static_cast<unsigned int>(size));
        env->GetByteArrayRegion(bytes, 0, size, reinterpret_cast<jbyte *>(data.data()));
        env->DeleteLocalRef(bytes);
        check(env);
        TagLib::VariantMap picture;
        picture["data"] = data;
        picture["description"] = takeString(env, env->CallObjectMethod(image, getDescription));
        picture["pictureType"] = takeString(env, env->CallObjectMethod(image, getPictureType));
        picture["mimeType"] = takeString(env, env->CallObjectMethod(image, getMimeType));
        env->DeleteLocalRef(image);
        result.append(picture);
    }
    return result;
}

} // namespace lyrico
