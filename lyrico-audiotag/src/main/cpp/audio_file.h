#pragma once

#include <memory>
#include <tfile.h>

namespace lyrico {

// The caller owns the stream and must keep it alive until the file is destroyed.
std::unique_ptr<TagLib::File> openAudioFile(TagLib::IOStream *stream,
                                          bool readAudioProperties,
                                          bool writable);

}
