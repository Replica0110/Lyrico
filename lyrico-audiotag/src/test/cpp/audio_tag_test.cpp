#include "audio_file.h"
#include "metadata_stream.h"
#include "tag_writer.h"

#include <apetag.h>
#include <attachedpictureframe.h>
#include <commentsframe.h>
#include <flacfile.h>
#include <id3v2tag.h>
#include <mpegfile.h>
#include <opusfile.h>
#include <popularimeterframe.h>
#include <tbytevectorstream.h>
#include <textidentificationframe.h>
#include <tfilestream.h>
#include <vorbisfile.h>

#include <iostream>
#include <stdexcept>

namespace {
using namespace TagLib;

void check(bool ok, const char *message) {
    if (!ok) throw std::runtime_error(message);
}

ByteVector fixture(const char *name) {
    FileStream stream(name, true);
    check(stream.isOpen(), name);
    return stream.readBlock(stream.length());
}

void save(ByteVectorStream &stream, const PropertyMap &changes, int rating = -1) {
    auto file = lyrico::openAudioFile(&stream, false, true);
    check(file && lyrico::saveTags(*file, changes, rating, nullptr), "save failed");
}

template<class Format>
void expectFormat(const ByteVector &bytes, const char *message) {
    ByteVectorStream stream(bytes);
    auto file = lyrico::openAudioFile(&stream, true, false);
    check(dynamic_cast<Format *>(file.get()) != nullptr, message);
}

void testDetection() {
    const ByteVector id3("ID3\x04\0\0\0\0\0\0", 10);
    const auto mp3 = fixture("xing.mp3");
    for (unsigned gap : {1023, 1034, 2048, 4569}) {
        expectFormat<MPEG::File>(id3 + ByteVector(gap, 0) + mp3, "padded MP3");
    }
    const auto prefix = id3 + ByteVector(32, 0);
    expectFormat<Ogg::Vorbis::File>(id3 + prefix + fixture("test.ogg"), "two ID3 tags before Vorbis");
    expectFormat<FLAC::File>(prefix + fixture("mpeg-sync-flac.flac"), "false MPEG sync in FLAC");
    expectFormat<Ogg::Vorbis::File>(prefix + fixture("test.ogg"), "prefixed Vorbis");
    expectFormat<Ogg::Opus::File>(prefix + fixture("correctness_gain_silent_output.opus"), "prefixed Opus");
    for (const auto &bytes : {id3, id3 + ByteVector(65536, 0) + mp3, fixture("test.ogg").mid(0, 80),
                              fixture("correctness_gain_silent_output.opus").mid(0, 65)}) {
        ByteVectorStream stream(bytes);
        check(!lyrico::openAudioFile(&stream, true, false), "invalid input accepted for reading");
        check(!lyrico::openAudioFile(&stream, false, true), "invalid input accepted for writing");
    }
}

class CountingStream : public ByteVectorStream {
public:
    using ByteVectorStream::ByteVectorStream;
    size_t bytesRead = 0;
    size_t reads = 0;
    ByteVector readBlock(size_t length) override {
        ++reads;
        auto data = ByteVectorStream::readBlock(length);
        bytesRead += data.size();
        return data;
    }
};

enum class MetadataRead { Original, Compact, PrefixedOgg, EmbeddedCover };

void checkMetadataRead(const ByteVector &bytes, MetadataRead mode) {
    ByteVectorStream original(bytes);
    auto full = lyrico::openAudioFile(&original, true, false);
    check(full && full->audioProperties(), "invalid audio fixture");
    if (mode == MetadataRead::Compact || mode == MetadataRead::EmbeddedCover)
        check(!lyrico::readPictures(*full).isEmpty(), "missing source artwork");

    CountingStream source(bytes);
    auto view = lyrico::openMetadataStream(source);
    check(view && view->readOnly(), "expected a read-only stream");
    const auto viewSize = view->length();
    const bool shorter = mode == MetadataRead::Compact || mode == MetadataRead::PrefixedOgg;
    check((viewSize < source.length()) == shorter, "unexpected artwork handling");
    auto fast = lyrico::openAudioFile(view.get(), true, false);
    check(fast && fast->audioProperties(), "compact stream unreadable");
    check(view->length() == viewSize, "audio property read changed stream length");
    check(view->isCompacted() == (mode != MetadataRead::Original), "unexpected metadata fallback state");
    check(full->properties() == fast->properties(), "compact stream changed tags");
    check(lyrico::readRating(*full) == lyrico::readRating(*fast), "compact stream changed rating");
    const auto *a = full->audioProperties();
    const auto *b = fast->audioProperties();
    check(a->lengthInMilliseconds() == b->lengthInMilliseconds() && a->bitrate() == b->bitrate() &&
          a->channels() == b->channels() && a->sampleRate() == b->sampleRate(), "changed audio properties");
    if (mode != MetadataRead::Original) {
        check(source.bytesRead < 64 * 1024, "read large artwork during metadata scan");
        check(source.reads < 32, "too many reads during metadata scan");
    }
    check(*source.data() == bytes, "read changed original data");
}

void testMetadataRead() {
    for (const auto *name : {"xing.mp3", "sinewave.flac", "has-tags.m4a", "test.ogg", "silence-1.wma",
                             "correctness_gain_silent_output.opus", "mac-399-tagged.ape", "alaw.wav"}) {
        checkMetadataRead(fixture(name), MetadataRead::Original);
    }

    const ByteVector cover(1024 * 1024, 'x');
    ID3v2::Tag tag;
    auto *picture = new ID3v2::AttachedPictureFrame;
    picture->setMimeType("image/jpeg");
    picture->setPicture(cover);
    tag.addFrame(picture);
    const auto audio = fixture("xing.mp3");
    // A cover-only ID3v2 must not expose the title of a lower-priority tag.
    const auto legacy = ByteVector("TAGold") + ByteVector(122, 0);
    checkMetadataRead(tag.render() + audio + legacy, MetadataRead::Compact);
    tag.setTitle("after picture");
    tag.addFrame(new ID3v2::UserTextIdentificationFrame("CUSTOM", StringList("value")));
    auto *rating = new ID3v2::PopularimeterFrame;
    rating->setRating(196);
    tag.addFrame(rating);
    for (const auto version : {ID3v2::v3, ID3v2::v4}) {
        checkMetadataRead(tag.render(version) + audio, MetadataRead::Compact);
        checkMetadataRead(tag.render(version) + ByteVector(2048, 0) + audio + legacy, MetadataRead::Compact);
        for (const auto *name : {"test.ogg", "correctness_gain_silent_output.opus"}) {
            const auto ogg = fixture(name);
            checkMetadataRead(tag.render(version) + ogg, MetadataRead::PrefixedOgg);
            checkMetadataRead(tag.render(version) + ByteVector(32, 0) + ogg, MetadataRead::PrefixedOgg);
            checkMetadataRead(tag.render(version) + ByteVector("ID3\x04\0\0\0\0\0\0", 10) + ogg, MetadataRead::PrefixedOgg);
        }
    }

    ByteVectorStream flac(fixture("sinewave.flac"));
    {
        FLAC::File file(&flac, false);
        PropertyMap tags;
        tags["LYRICS"] = String(std::string(5000, 'a'));
        tags["ARTIST"] = StringList{"one", "two"};
        tags["CUSTOM"] = String("value");
        file.setProperties(tags);
        for (int i = 0; i < 2; ++i) {
            auto *image = new FLAC::Picture;
            image->setMimeType("image/jpeg");
            image->setData(cover);
            file.addPicture(image);
        }
        check(file.save(), "FLAC cover fixture");
    }
    checkMetadataRead(*flac.data(), MetadataRead::Compact);

    // An incomplete final page should defer to the original reader.
    CountingStream truncated(tag.render() + fixture("test.ogg") + ByteVector("OggS"));
    auto compact = lyrico::openMetadataStream(truncated);
    check(compact && compact->isCompacted() && !lyrico::openAudioFile(compact.get(), true, false),
          "incomplete Ogg page bypassed fallback");
    check(lyrico::openAudioFile(&truncated, true, false) != nullptr, "original Ogg fallback unavailable");

    auto flagged = tag.render();
    flagged[5] = 0x40;
    auto broken = tag.render();
    broken[14] = 0x7f;
    for (const auto &bytes : {flagged + audio, broken + audio, tag.render().mid(0, 10000),
                              flac.data()->mid(0, 10000), audio, fixture("has-tags.m4a")}) {
        ByteVectorStream source(bytes);
        auto view = lyrico::openMetadataStream(source);
        check(!view || (view->length() == source.length() && view->readBlock(bytes.size()) == bytes),
              "expected the full original stream");
    }
}

void testEmbeddedCoverRead() {
    for (const auto *name : {"no-tags.m4a", "empty_alac.m4a", "alaw.wav", "mac-399.ape", "silence-1.wma"}) {
        ByteVectorStream stream(fixture(name));
        const ByteVector artwork(1024 * 1024, 'x');
        VariantMap front;
        front["pictureType"] = String("Front Cover");
        front["mimeType"] = String("image/jpeg");
        front["data"] = artwork;
        const List<VariantMap> pictures{front};
        PropertyMap tags;
        tags["TITLE"] = String("track");
        tags["LYRICS"] = String(std::string(10240, 'L'));
        {
            auto file = lyrico::openAudioFile(&stream, false, true);
            check(file && lyrico::saveTags(*file, tags, -1, &pictures), "embedded cover fixture failed");
        }
        checkMetadataRead(*stream.data(), MetadataRead::EmbeddedCover);
        auto original = lyrico::openAudioFile(&stream, true, false);
        check(original != nullptr, "cannot reopen embedded cover");
        const auto full = lyrico::readPictures(*original);
        check(!full.isEmpty() && full.front().value("data").toByteVector() == artwork, "changed cover");
        check(original->properties().value("LYRICS").toString().size() == 10240, "lost long lyrics");
    }
}

void testLargeLyricsWithoutArtwork() {
    for (const auto *name : {"xing.mp3", "sinewave.flac", "mac-399.ape", "alaw.wav"}) {
        for (const unsigned length : {80 * 1024, 190 * 1024}) {
            ByteVectorStream stream(fixture(name));
            PropertyMap tags;
            tags["LYRICS"] = String(std::string(length, 'L'));
            save(stream, tags);
            CountingStream source(*stream.data());
            auto view = lyrico::openMetadataStream(source);
            auto file = lyrico::openAudioFile(view.get(), true, false);
            check(file && file->properties().value("LYRICS") == tags.value("LYRICS"), "lost lyrics without art");
            check(source.bytesRead < length + 32 * 1024, "read long lyrics twice without artwork");
        }
    }
}

void testWriteBoundaries() {
    auto asf = fixture("silence-1.wma");
    asf[17] += 1; // The declared header now runs 256 bytes into the Data object.
    for (const auto &bytes : {fixture("duplicate_id3v2.mp3"), fixture("infloop.wav"), asf}) {
        ByteVectorStream stream(bytes);
        check(lyrico::openAudioFile(&stream, true, false) != nullptr, "lost read access");
        check(!lyrico::openAudioFile(&stream, false, true), "unsafe tag boundary");
    }
    ByteVectorStream wma(fixture("silence-1.wma"));
    PropertyMap edits;
    edits["COMMENT"] = String(std::string(32766, 'x'));
    save(wma, edits);
    const auto before = *wma.data();
    auto file = lyrico::openAudioFile(&wma, false, true);
    edits["COMMENT"] = String(std::string(32767, 'x'));
    check(file && !lyrico::saveTags(*file, edits, -1, nullptr), "overflowing ASF comment");
    check(*wma.data() == before, "failed ASF save modified file");
}

void testMp4Edits() {
    ByteVectorStream stream(fixture("has-tags.m4a"));
    PropertyMap edits;
    edits["LYRICS"] = String("keep");
    save(stream, edits);
    const auto before = *stream.data();
    auto file = lyrico::openAudioFile(&stream, false, true);
    check(file && file->complexProperties("PICTURE").size() == 2, "text edit dropped MP4 artwork");
    auto covers = lyrico::readPictures(*file);
    check(covers.size() == 1, "MP4 exposed multiple covers");
    covers.append(covers.front());
    check(!lyrico::saveTags(*file, {}, -1, &covers), "MP4 accepted multiple covers");
    for (const auto *key : {"TRACKNUMBER", "DISCNUMBER"}) {
        for (const auto *number : {"A1", "32768", "2/65536", "2/0", "2/00"}) {
            file = lyrico::openAudioFile(&stream, false, true);
            PropertyMap invalid;
            invalid["LYRICS"] = String();
            invalid[key] = String(number);
            check(file && !lyrico::saveTags(*file, invalid, -1, nullptr), "invalid MP4 number accepted");
            check(*stream.data() == before, "rejected MP4 edit cleared lyrics");
        }
    }
    PropertyMap retry;
    retry["TRACKNUMBER"] = String("0/12");
    save(stream, retry);
    auto saved = lyrico::openAudioFile(&stream, true, false);
    check(saved && saved->properties().value("LYRICS").toString() == "keep", "retry lost lyrics");
    check(saved->properties().value("TRACKNUMBER").toString() == "0/12", "valid zero track rejected");
}

void testMixedCovers() {
    ByteVectorStream stream(fixture("xing.mp3"));
    VariantMap front, back;
    front["pictureType"] = String("Front Cover");
    front["data"] = ByteVector("front");
    back["pictureType"] = String("Back Cover");
    back["data"] = ByteVector("back");
    {
        MPEG::File file(&stream, false);
        file.ID3v2Tag(true)->setComplexProperties("PICTURE", {front});
        file.APETag(true)->setComplexProperties("PICTURE", {back});
        check(file.save(MPEG::File::ID3v2 | MPEG::File::APE), "mixed tag fixture");
    }
    const List<VariantMap> keepBack{back};
    for (int i = 0; i < 2; ++i) {
        auto file = lyrico::openAudioFile(&stream, false, true);
        check(file && lyrico::readPictures(*file).size() == 2U - i, "missing cover before removal");
        check(lyrico::saveTags(*file, {}, -1, &keepBack), "remove front cover");
        MPEG::File saved(&stream, false);
        const auto pictures = lyrico::readPictures(saved);
        check(pictures.size() == 1 && pictures.front().value("data").toByteVector() == "back",
              "removing front cover lost back cover");
        check(saved.APETag() && saved.APETag()->complexProperties("PICTURE").size() == 1,
              "APE back cover moved");
    }
}

void testRepeatedEdits() {
    ID3v2::Tag original;
    auto *comment = new ID3v2::CommentsFrame;
    comment->setText("first");
    original.addFrame(comment);
    original.addFrame(new ID3v2::UserTextIdentificationFrame("COMMENT", StringList("second")));
    ByteVectorStream stream(original.render() + ByteVector(4569, 'x') + fixture("xing.mp3"));
    for (int i = 1; i <= 3; ++i) {
        PropertyMap changes;
        changes["TITLE"] = String::number(i);
        save(stream, changes, i == 1 ? 4 : -1);
        auto file = lyrico::openAudioFile(&stream, true, false);
        check(file && file->properties().value("COMMENT").size() == 2, "duplicate COMMENT frames");
        check(lyrico::readRating(*file) == 4, "POPM lost");
    }
}

void testSecondaryTagsAndTotals() {
    ByteVectorStream mp3(fixture("id3v22-tda.mp3"));
    PropertyMap title;
    title["TITLE"] = String("new");
    save(mp3, title);
    auto dated = lyrico::openAudioFile(&mp3, true, false);
    check(dated && dated->properties().value("DATE").toString() == "2010-04-03", "lost ID3v2.2 date");

    ID3v2::Tag original;
    original.setTitle("old");
    ByteVectorStream flac(original.render() + fixture("sinewave.flac"));
    PropertyMap changes;
    changes["TITLE"] = String();
    save(flac, changes);
    auto cleared = lyrico::openAudioFile(&flac, true, false);
    check(cleared && !cleared->properties().contains("TITLE"), "stale secondary FLAC title");

    ByteVectorStream mp4(fixture("no-tags.m4a"));
    PropertyMap numbers;
    numbers["TRACKNUMBER"] = StringList("3/17");
    numbers["DISCNUMBER"] = StringList("2/4");
    save(mp4, numbers);
    numbers["TRACKNUMBER"] = StringList("5");
    numbers["DISCNUMBER"] = StringList("1");
    save(mp4, numbers);
    auto file = lyrico::openAudioFile(&mp4, true, false);
    check(file && file->properties().value("TRACKNUMBER").toString() == "5/17", "lost track total");
    check(file->properties().value("DISCNUMBER").toString() == "1/4", "lost disc total");

    ByteVectorStream aliases(fixture("no-tags.flac"));
    PropertyMap old;
    old["TRACK"] = String("02/12");
    old["DISC"] = String("01/04");
    save(aliases, old);
    numbers["TRACK"] = String();
    numbers["DISC"] = String();
    save(aliases, numbers);
    auto updated = lyrico::openAudioFile(&aliases, true, false);
    check(updated && updated->properties().value("TRACKNUMBER").toString() == "5/12", "lost TRACK total");
    check(updated->properties().value("DISCNUMBER").toString() == "1/04", "lost DISC total");
}
} // namespace

int main() {
    try {
        testDetection();
        testMetadataRead();
        testEmbeddedCoverRead();
        testLargeLyricsWithoutArtwork();
        testWriteBoundaries();
        testMp4Edits();
        testMixedCovers();
        testRepeatedEdits();
        testSecondaryTagsAndTotals();
    } catch (const std::exception &error) {
        std::cerr << error.what() << '\n';
        return 1;
    }
}
