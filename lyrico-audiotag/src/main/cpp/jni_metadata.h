#pragma once

#include <jni.h>
#include <tfile.h>
#include <tpropertymap.h>
#include <tvariant.h>

namespace lyrico {

jobject toMetadata(JNIEnv *env, TagLib::File &file, bool readPictures);
jbyteArray selectPicture(JNIEnv *env, TagLib::File &file, jobjectArray types,
                         jstring description, bool fallbackToAny);
TagLib::PropertyMap toUpdates(JNIEnv *env, jobjectArray keys, jobjectArray values);
TagLib::List<TagLib::VariantMap> toPictures(JNIEnv *env, jobjectArray pictures);

} // namespace lyrico
