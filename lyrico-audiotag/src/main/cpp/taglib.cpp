#include "audio_file.h"
#include "jni_metadata.h"
#include "tag_writer.h"

#include <android/log.h>
#include <fcntl.h>
#include <tfilestream.h>
#include <unistd.h>

#include <exception>
#include <memory>

namespace {

// FileStream takes ownership only when fdopen succeeds. Kotlin owns the original fd.
std::unique_ptr<TagLib::FileStream> openStream(int borrowed, bool writable) {
    const int fd = fcntl(borrowed, F_DUPFD_CLOEXEC, 0);
    if (fd < 0) return nullptr;
    std::unique_ptr<TagLib::FileStream> stream;
    try {
        stream = std::make_unique<TagLib::FileStream>(fd, !writable);
    } catch (...) {
        close(fd);
        throw;
    }
    if (!stream->isOpen()) {
        close(fd);
        return nullptr;
    }
    if (writable && stream->readOnly()) return nullptr;
    return stream;
}

template<typename Result, typename Action>
Result withFile(int fd, bool readProperties, bool writable, Action action) noexcept {
    try {
        auto stream = openStream(fd, writable);
        if (!stream) return {};
        auto file = lyrico::openAudioFile(stream.get(), readProperties, writable);
        if (file) return action(*file);
    } catch (const std::exception &error) {
        __android_log_print(ANDROID_LOG_ERROR, "AudioTag", "%s", error.what());
    } catch (...) {
        __android_log_print(ANDROID_LOG_ERROR, "AudioTag", "Unexpected native error");
    }
    return {};
}

} // namespace

extern "C" JNIEXPORT jobject JNICALL
Java_com_lonx_audiotag_TagLib_read(JNIEnv *env, jclass, jint fd, jboolean readPictures) {
    return withFile<jobject>(fd, true, false, [&](TagLib::File &file) {
        return lyrico::toMetadata(env, file, readPictures);
    });
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_lonx_audiotag_TagLib_readPicture(JNIEnv *env, jclass, jint fd, jobjectArray types,
                                         jstring description, jboolean fallbackToAny) {
    return withFile<jbyteArray>(fd, false, false, [&](TagLib::File &file) {
        return lyrico::selectPicture(env, file, types, description, fallbackToAny);
    });
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_lonx_audiotag_TagLib_write(JNIEnv *env, jclass, jint fd, jobjectArray keys,
                                   jobjectArray values, jint rating, jobjectArray pictures) {
    return withFile<jboolean>(fd, false, true, [&](TagLib::File &file) {
        const auto updates = lyrico::toUpdates(env, keys, values);
        if (!pictures) return lyrico::saveTags(file, updates, rating, nullptr);
        const auto images = lyrico::toPictures(env, pictures);
        return lyrico::saveTags(file, updates, rating, &images);
    });
}
