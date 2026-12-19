#include "audio_file.h"
#include "tag_writer.h"

#include <apetag.h>
#include <commentsframe.h>
#include <flacfile.h>
#include <id3v2tag.h>
#include <mpegfile.h>
#include <opusfile.h>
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
