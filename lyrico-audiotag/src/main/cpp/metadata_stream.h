#pragma once

#include <memory>
#include <tiostream.h>

namespace lyrico {

// Reads and seeks always use the compact layout, even when a codec needs the
// original length to compute audio properties.
class MetadataStream : public TagLib::IOStream {
public:
    bool isCompacted() const { return compacted; }
    TagLib::offset_t length() override { return reportedSize; }

    template<class Read>
    auto withOriginalLength(Read read) {
        struct Restore {
            TagLib::offset_t &value;
            TagLib::offset_t previous;
            ~Restore() { value = previous; }
        } restore{reportedSize, reportedSize};
        reportedSize = size + skipped;
        return read();
    }

protected:
    MetadataStream(TagLib::offset_t originalSize, TagLib::offset_t skipped)
        : size(originalSize - skipped), skipped(skipped), compacted(skipped != 0), reportedSize(size) {}
    const TagLib::offset_t size;
    const TagLib::offset_t skipped;
    bool compacted;

private:
    TagLib::offset_t reportedSize;
};

// Optional read-only view for metadata reads. The source outlives the view.
std::unique_ptr<MetadataStream> openMetadataStream(TagLib::IOStream &source);

}
