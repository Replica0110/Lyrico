#include "audio_file.h"

#include <apefile.h>
#include <asffile.h>
#include <flacfile.h>
#include <id3v2header.h>
#include <mp4file.h>
#include <mpegfile.h>
#include <mpegheader.h>
#include <opusfile.h>
#include <tbytevectorstream.h>
#include <vorbisfile.h>
#include <wavfile.h>

namespace lyrico {
namespace {

using TagLib::ByteVector;
using TagLib::File;
using TagLib::IOStream;

constexpr unsigned headerSize = 1024;
constexpr unsigned recoverySize = 8192;

template<class Format>
std::unique_ptr<File> parse(IOStream *stream, bool readAudioProperties) {
    stream->seek(0);
    auto file = std::make_unique<Format>(
        stream, readAudioProperties, TagLib::AudioProperties::Average);
    // Vorbis and Opus may return before constructing their comment object.
    // Even querying properties() on such a file can dereference a null pointer.
    if (!file->isValid() || !file->tag()) {
        return nullptr;
    }
    return file;
}

// MPEG::Header needs a File even when the entire probe is in memory.
class HeaderReader final : public File {
public:
    explicit HeaderReader(IOStream *stream) : File(stream) {}
    TagLib::Tag *tag() const override { return nullptr; }
    TagLib::AudioProperties *audioProperties() const override { return nullptr; }
    bool save() override { return false; }
};

bool frameSync(const ByteVector &data, unsigned i) {
    const auto next = static_cast<unsigned char>(data[i + 1]);
    return static_cast<unsigned char>(data[i]) == 0xff && next != 0xff && (next & 0xe0) == 0xe0;
}

bool hasMpegFrames(const ByteVector &data, unsigned firstCandidate) {
    // Check candidate frames without seeking the original descriptor for each one.
    TagLib::ByteVectorStream memory(data);
    HeaderReader reader(&memory);
    for (unsigned i = firstCandidate; i + 4 <= data.size(); ++i) {
        if (frameSync(data, i)) {
            // checkLength=true also checks the header at the next frame boundary.
            const TagLib::MPEG::Header header(&reader, i, true);
            if (header.isValid() && (header.layer() == 3 || header.isADTS())) {
                return true;
            }
        }
    }
    return false;
}

std::unique_ptr<File> openOgg(IOStream *stream, const ByteVector &head, unsigned offset,
                              bool readAudioProperties) {
    // The Ogg segment table follows the fixed 27-byte page header.
    if (offset + 27 > head.size()) {
        return nullptr;
    }
    const auto packet = offset + 27 + static_cast<unsigned char>(head[offset + 26]);
    if (head.containsAt("\x01vorbis", packet)) {
        return parse<TagLib::Ogg::Vorbis::File>(stream, readAudioProperties);
    }
    if (head.containsAt("OpusHead", packet)) {
        return parse<TagLib::Ogg::Opus::File>(stream, readAudioProperties);
    }
    return nullptr;
}

std::unique_ptr<File> openApe(IOStream *stream, bool readAudioProperties, bool verifyAudio) {
    // APE::File alone can report a valid file even if no audio descriptor exists.
    auto file = parse<TagLib::APE::File>(stream, readAudioProperties || verifyAudio);
    if (verifyAudio && (!file || !file->audioProperties() ||
                        file->audioProperties()->sampleRate() <= 0 ||
                        file->audioProperties()->channels() <= 0)) {
        return nullptr;
    }
    return file;
}

std::unique_ptr<File> recoverUnlabelled(IOStream *stream, const ByteVector &head,
                                        bool readAudioProperties) {
    if (const int ogg = head.find("OggS"); ogg >= 0) {
        return openOgg(stream, head, ogg, readAudioProperties);
    }
    if (head.find("fLaC") >= 0) {
        return parse<TagLib::FLAC::File>(stream, readAudioProperties);
    }
    if (head.find("MAC ") >= 0) {
        return openApe(stream, readAudioProperties, true);
    }
    return hasMpegFrames(head, 0) ? parse<TagLib::MPEG::File>(stream, readAudioProperties)
                                 : nullptr;
}

} // namespace

std::unique_ptr<File> openAudioFile(IOStream *stream, bool readAudioProperties, bool writable) {
    if (!stream || !stream->isOpen() || (writable && stream->readOnly())) {
        return nullptr;
    }
    stream->seek(0);
    ByteVector head = stream->readBlock(headerSize);
    if (head.size() < 4) {
        return nullptr;
    }

    // Resolve container signatures before looking for sync bytes in their payload.
    if (head.startsWith("RIFF")) {
        return head.containsAt("WAVE", 8)
            ? parse<TagLib::RIFF::WAV::File>(stream, readAudioProperties) : nullptr;
    }
    if (head.containsAt("ftyp", 4)) {
        return parse<TagLib::MP4::File>(stream, readAudioProperties);
    }
    if (head.startsWith("OggS")) {
        return openOgg(stream, head, 0, readAudioProperties);
    }
    if (head.startsWith("\x30\x26\xb2\x75") && TagLib::ASF::File::isSupported(stream)) {
        return parse<TagLib::ASF::File>(stream, readAudioProperties);
    }

    const bool direct = head.startsWith("fLaC") || head.startsWith("MAC ") || frameSync(head, 0);
    int id3 = direct ? -1 : head.find("ID3");
    if (!direct && (id3 < 0 || id3 + TagLib::ID3v2::Header::size() > head.size())) {
        // Some downloaders prepend junk. Recover these files for reading, but
        // don't write through a guessed format unless we also locate a real ID3.
        head.append(stream->readBlock(recoverySize - head.size()));
        id3 = head.find("ID3");
    }

    // APE and FLAC can follow ID3. A literal "MAC " inside a FLAC title is
    // not an APE descriptor. Test at the audio start before probing MPEG.
    TagLib::offset_t start = 0;
    if (id3 >= 0) {
        const auto bytes = head.mid(id3, TagLib::ID3v2::Header::size());
        if (bytes.size() < TagLib::ID3v2::Header::size() || bytes[3] < 2 || bytes[3] > 4 ||
            static_cast<unsigned char>(bytes[4]) == 0xff ||
            ((bytes[6] | bytes[7] | bytes[8] | bytes[9]) & 0x80) != 0) {
            return nullptr;
        }
        const TagLib::ID3v2::Header header(bytes);
        start = id3 + header.completeTagSize();
        stream->seek(start);
        head = stream->readBlock(8);
        if (head.size() < 4) {
            return nullptr;
        }
    }
    // Padding after ID3 can hide a real container. Inspect the first nonzero
    // bytes before accepting an MPEG sync from inside compressed FLAC data.
    unsigned offset = 0;
    if (head[0] == 0) {
        if (head.size() < recoverySize) head.append(stream->readBlock(recoverySize - head.size()));
        while (offset < head.size() && head[offset] == 0) ++offset;
        if (offset + 4 > head.size()) return nullptr;
    }
    if (head.containsAt("OggS", offset)) {
        if (head.size() < headerSize) head.append(stream->readBlock(headerSize - head.size()));
        return openOgg(stream, head, offset, readAudioProperties);
    }
    if (head.containsAt("fLaC", offset)) {
        return parse<TagLib::FLAC::File>(stream, readAudioProperties);
    }
    if (head.containsAt("MAC ", offset)) {
        return openApe(stream, readAudioProperties, writable);
    }
    if (!direct && id3 < 0) {
        return writable ? nullptr : recoverUnlabelled(stream, head, readAudioProperties);
    }
    if (offset != 0) {
        return hasMpegFrames(head, offset) ? parse<TagLib::MPEG::File>(stream, readAudioProperties)
                                           : nullptr;
    }

    // TagLib's fast probe also accepts ADTS. It skips ID3 only at offset zero.
    if (id3 <= 0 && TagLib::MPEG::File::isSupported(stream)) {
        return parse<TagLib::MPEG::File>(stream, readAudioProperties);
    }
    // TagLib checks two sync bytes, so offset 1023 straddles its probe boundary.
    stream->seek(start);
    const auto data = stream->readBlock(recoverySize);
    return hasMpegFrames(data, id3 > 0 ? 0 : headerSize - 1)
        ? parse<TagLib::MPEG::File>(stream, readAudioProperties) : nullptr;
}

} // namespace lyrico
