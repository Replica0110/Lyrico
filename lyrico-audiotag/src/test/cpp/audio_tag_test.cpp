#include "audio_file.h"
#include "tag_writer.h"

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
}
} // namespace

int main() {
    try {
        testDetection();
        testRepeatedEdits();
        testSecondaryTagsAndTotals();
    } catch (const std::exception &error) {
        std::cerr << error.what() << '\n';
        return 1;
    }
}
