#include "metadata_stream.h"

#include <apefooter.h>
#include <attachedpictureframe.h>
#include <flacmetadatablock.h>
#include <id3v2header.h>
#include <id3v2synchdata.h>
#include <algorithm>
#include <limits>

namespace lyrico {
namespace {

using TagLib::ByteVector;
using TagLib::IOStream;
using TagLib::offset_t;

// Bound speculative work on unusual or corrupt tags. TagLib handles all fallbacks.
constexpr offset_t probeSize = 4096;
constexpr unsigned maxPrefix = 256 * 1024;
constexpr unsigned minSavings = 8 * 1024;
// WAV and APE store text and artwork together. Walking every field in a
// smaller tag costs more than reading the block once, especially for lyrics.
constexpr unsigned minMixedTagSize = 128 * 1024;
constexpr unsigned maxBlocks = 512;

// TagLib revisits the same headers and frame boundaries. Keep one small
// window in addition to the prefix, and pass large reads straight through.
class MetadataReader {
public:
    MetadataReader(IOStream &source, offset_t length) : source(source), length(length) {}

    ByteVector read(offset_t start, size_t count) {
        if (start < 0 || start >= length || !count) return {};
        if (count > probeSize) {
            source.seek(start);
            return source.readBlock(count);
        }
        // offset_t is signed 32-bit on armeabi-v7a. An empty buffer must yield a negative lastStart.
        const auto lastStart = base + static_cast<offset_t>(buffer.size()) - static_cast<offset_t>(count);
        if (start < base || start > lastStart) {
            // ID3v1 and APE probes both fit in the final kilobyte.
            const offset_t window = start >= length - 1024 ? 1024 : probeSize;
            base = std::min(start, length - window);
            source.seek(base);
            buffer = source.readBlock(window);
        }
        return buffer.mid(static_cast<unsigned>(start - base), static_cast<unsigned>(count));
    }

    IOStream &source;
    const offset_t length;

private:
    ByteVector buffer;
    offset_t base = 0;
};

// Feed TagLib a smaller metadata prefix followed by the original audio and trailing
// tags. Moving the audio start and EOF by the same amount preserves stream length.
class CachedMetadataStream final : public MetadataStream {
public:
    CachedMetadataStream(const MetadataReader &reader, const ByteVector &prefix, offset_t audioStart)
        : MetadataStream(reader.length, audioStart - static_cast<offset_t>(prefix.size())),
          reader(reader), prefix(prefix) {}

    ByteVector readBlock(size_t count) override {
        if (position < 0 || position >= size || !count) return {};
        if (!skipped && count >= minSavings && count <= static_cast<size_t>(size - position)) {
            auto block = compactEmbeddedBlock(count);
            if (!block.isEmpty()) {
                if (block.size() < count) compacted = true;
                // The caller consumed the whole field, even if its image was elided.
                position += static_cast<offset_t>(count);
                return block;
            }
        }
        const auto available = position < prefix.size() ? prefix.size() - static_cast<unsigned>(position) : 0;
        if (!available || (!skipped && count > available)) {
            const auto data = reader.read(position + skipped, count);
            position += data.size();
            return data;
        }
        const auto part = static_cast<unsigned>(std::min<size_t>(count, available));
        auto data = prefix.mid(static_cast<unsigned>(position), part);
        count -= data.size();
        position += data.size();
        if (count) {
            const auto tail = reader.read(position + skipped, count);
            position += tail.size();
            data.append(tail);
        }
        return data;
    }

    void seek(offset_t offset, Position from) override {
        const auto origin = from == End ? size : from == Current ? position : 0;
        if (origin < 0 || offset < -origin || offset > std::numeric_limits<offset_t>::max() - origin) {
            position = -1;
            return;
        }
        position = origin + offset;
    }
    offset_t tell() const override { return position; }
    TagLib::FileName name() const override { return reader.source.name(); }
    bool isOpen() const override { return reader.source.isOpen(); }
    void clear() override { reader.source.clear(); }
    bool readOnly() const override { return true; }
    void writeBlock(const ByteVector &) override {}
    void insert(const ByteVector &, offset_t, size_t) override {}
    void removeBlock(offset_t, size_t) override {}
    void truncate(offset_t) override {}

private:
    ByteVector compactEmbeddedBlock(size_t count);

    MetadataReader reader;
    ByteVector prefix;
    offset_t position = 0;
};

offset_t compactFlac(MetadataReader &reader, ByteVector &prefix) {
    using Block = TagLib::FLAC::MetadataBlock;
    prefix = ByteVector("fLaC");
    offset_t pos = 4;
    for (unsigned i = 0; i < maxBlocks; ++i) {
        const auto header = reader.read(pos, 4);
        if (header.size() != 4) return 0;
        const auto type = header[0] & 0x7f;
        const auto size = header.toUInt(1U, 3U);
        const bool last = (header[0] & 0x80) != 0;
        pos += 4;
        if (i == 0 && (type != Block::StreamInfo || size != 34)) return 0;
        if (static_cast<offset_t>(size) > reader.length - pos) return 0;
        if (type == Block::Padding || (type == Block::Picture && size > 0)) {
            // An empty padding block keeps the last-block flag in its original place.
            prefix.append(ByteVector::fromUInt(last ? 0x81000000U : 0x01000000U));
        } else {
            if (prefix.size() + 4 + size > maxPrefix) return 0;
            const auto body = reader.read(pos, size);
            if (body.size() != size) return 0;
            prefix.append(header).append(body);
        }
        pos += size;
        if (last) return pos;
    }
    return 0;
}

offset_t compactId3(MetadataReader &reader, ByteVector &prefix, const ByteVector &head, offset_t base = 0) {
    namespace ID3 = TagLib::ID3v2;
    // Extended headers, unsynchronisation and compressed frames need TagLib's full parser.
    if ((head[3] != 3 && head[3] != 4) || head[4] || head[5] ||
        ((head[6] | head[7] | head[8] | head[9]) & 0x80)) return 0;
    ID3::Header tag(head.mid(0, 10));
    const auto end = tag.completeTagSize();
    if (end < minSavings || static_cast<offset_t>(end) > reader.length - base) return 0;
    unsigned pos = 10;
    for (unsigned i = 0; pos < end; ++i) {
        if (i >= maxBlocks || prefix.size() > maxPrefix) return 0;
        const auto frame = reader.read(base + pos, std::min(10U, end - pos));
        if (frame.isEmpty()) return 0;
        if (!frame[0]) {
            // Nonzero padding can hide an iTunes-style v2.4 frame with a v2.3 size.
            if (end - pos > maxPrefix) return 0;
            const auto pad = reader.read(base + pos, end - pos);
            if (pad.size() != end - pos ||
                std::any_of(pad.begin(), pad.end(), [](char c) { return c != 0; })) return 0;
            break;
        }
        if (frame.size() != 10 || frame[8] || frame[9]) return 0;
        for (unsigned k = 0; k < 4; ++k) {
            const auto c = frame[k];
            if (!(c >= 'A' && c <= 'Z') && !(c >= '0' && c <= '9')) return 0;
        }
        const auto size = head[3] == 4 ? ID3::SynchData::toUInt(frame.mid(4, 4)) : frame.toUInt(4U);
        pos += 10;
        if (!size || size > end - pos) return 0;
        if (frame.startsWith("APIC")) {
            // Keep an empty APIC: even an image-only ID3v2 tag takes precedence over ID3v1.
            ID3::AttachedPictureFrame empty;
            empty.setMimeType("image/jpeg");
            prefix.append(empty.render());
        } else {
            if (size > maxPrefix - prefix.size()) return 0;
            const auto body = reader.read(base + pos, size);
            if (body.size() != size) return 0;
            prefix.append(frame).append(body);
        }
        pos += size;
    }
    if (prefix.isEmpty()) return 0;
    tag.setTagSize(prefix.size());
    prefix = tag.render() + prefix;
    return end;
}

ByteVector compactMp4Cover(MetadataReader &reader, offset_t pos, size_t count) {
    if (pos < 8) return {};
    const auto box = reader.read(pos - 8, 24);
    if (box.size() != 24 || !box.containsAt("covr", 4) || box.toUInt() != count + 8 ||
        !box.containsAt("data", 12) || box.toUInt(8U) != count) return {};
    // Keep the type and locale of the single cover, with an empty data atom.
    return ByteVector::fromUInt(16) + box.mid(12, 12);
}

ByteVector compactWaveId3(MetadataReader &reader, offset_t pos, size_t count) {
    // TagLib has already consumed the 8-byte RIFF chunk header and 10-byte ID3 header.
    if (pos < 18) return {};
    const auto chunk = reader.read(pos - 18, 18);
    if (chunk.size() != 18 || !(chunk.startsWith("ID3 ") || chunk.startsWith("id3 ")) ||
        chunk.toUInt(4U, false) < count + 10 || !chunk.containsAt("ID3", 8)) return {};
    const auto header = chunk.mid(8);
    if (TagLib::ID3v2::Header(header).tagSize() != count) return {};
    ByteVector tag;
    const auto end = compactId3(reader, tag, header, pos - 10);
    if (!end || static_cast<offset_t>(tag.size()) > end) return {};
    return tag.mid(10);
}

ByteVector compactAsfPicture(MetadataReader &reader, offset_t pos, size_t count) {
    // ASF Metadata Library: name length, Bytes type, value length, UTF-16LE name.
    if (pos < 30) return {};
    const auto field = reader.read(pos - 30, 30);
    static const ByteVector name("W\0M\0/\0P\0i\0c\0t\0u\0r\0e\0\0\0", 22);
    if (field.size() != 30 || field.toUShort(0U, false) != name.size() ||
        field.toUShort(2U, false) != 1 || field.toUInt(4U, false) != count ||
        !field.containsAt(name, 8)) return {};
    // Empty WM/Picture, including both UTF-16 terminators.
    return ByteVector(9, 0);
}

ByteVector compactApeItems(MetadataReader &reader, offset_t pos, size_t count) {
    using TagLib::APE::Footer;
    const auto end = pos + static_cast<offset_t>(count);
    if (reader.length - end != Footer::size() && reader.length - end != Footer::size() + 128) return {};
    const auto data = reader.read(end, Footer::size());
    if (data.size() != Footer::size() || !data.startsWith(Footer::fileIdentifier())) return {};
    const Footer footer(data);
    if (footer.version() != 2000 || footer.isHeader() || footer.tagSize() != count + Footer::size() ||
        footer.itemCount() > maxBlocks) return {};

    ByteVector items;
    for (unsigned i = 0; i < footer.itemCount(); ++i) {
        // APEv2 item: value length, flags, NUL-terminated key (2..255 bytes), value.
        const auto head = reader.read(pos, std::min<offset_t>(end - pos, 8 + 255 + 1));
        const auto nul = head.find('\0', 8);
        if (nul < 10) return {};
        const auto valueSize = head.toUInt(false);
        const auto headerSize = static_cast<unsigned>(nul + 1);
        pos += headerSize;
        if (valueSize > end - pos || items.size() + headerSize > maxPrefix) return {};
        const auto key = TagLib::String(head.mid(8, nul - 8), TagLib::String::Latin1).upper();
        const bool binary = (head.toUInt(4U, false) & 6) == 2;
        if (binary && (key == "COVER ART (FRONT)" || key == "COVER ART (BACK)")) {
            items.append(ByteVector::fromUInt(0)).append(head.mid(4, headerSize - 4));
        } else {
            if (valueSize > maxPrefix - items.size() - headerSize) return {};
            const auto value = reader.read(pos, valueSize);
            if (value.size() != valueSize) return {};
            items.append(head.mid(0, headerSize)).append(value);
        }
        pos += valueSize;
    }
    if (pos != end) return {};
    return items;
}

// Only substitute complete metadata payloads requested by TagLib. Keep the
// original offsets and reuse validated text even when no image was found.
ByteVector CachedMetadataStream::compactEmbeddedBlock(size_t count) {
    if (prefix.containsAt("ftyp", 4)) return compactMp4Cover(reader, position, count);
    if (prefix.startsWith("\x30\x26\xb2\x75")) return compactAsfPicture(reader, position, count);
    if (count < minMixedTagSize) return {};
    if (prefix.startsWith("RIFF") && prefix.containsAt("WAVE", 8)) return compactWaveId3(reader, position, count);
    if (prefix.startsWith("MAC ")) return compactApeItems(reader, position, count);
    return {};
}

} // namespace

std::unique_ptr<MetadataStream> openMetadataStream(IOStream &source) {
    const auto length = source.length();
    if (length < probeSize) return nullptr;
    MetadataReader reader(source, length);
    const auto head = reader.read(0, probeSize);
    if (head.size() != probeSize) return nullptr;

    ByteVector prefix;
    offset_t start = 0;
    if (head.startsWith("fLaC")) {
        start = compactFlac(reader, prefix);
    } else if (head.startsWith("ID3")) {
        start = compactId3(reader, prefix, head);
    }
    // Reuse a large validated prefix even if it contained only text. Discarding
    // it here would make TagLib fetch the same lyrics again.
    const auto prefixSize = static_cast<offset_t>(prefix.size());
    if (start >= prefixSize && length - start >= probeSize &&
        (start - prefixSize >= minSavings || prefixSize >= minSavings)) {
        return std::make_unique<CachedMetadataStream>(reader, prefix, start);
    }
    // Keep the original bytes for unsupported layouts and small tags.
    return std::make_unique<CachedMetadataStream>(reader, head, head.size());
}

} // namespace lyrico
