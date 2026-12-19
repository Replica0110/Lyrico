#include "tag_writer.h"

#include <apefile.h>
#include <apetag.h>
#include <asffile.h>
#include <asftag.h>
#include <flacfile.h>
#include <id3v1tag.h>
#include <id3v2tag.h>
#include <infotag.h>
#include <mp4file.h>
#include <mp4itemfactory.h>
#include <mpegfile.h>
#include <popularimeterframe.h>
#include <wavfile.h>
#include <xiphcomment.h>

#include <algorithm>
#include <cstdint>
#include <mutex>

namespace lyrico {
namespace {

using namespace TagLib;
using Pictures = List<VariantMap>;

constexpr int ratings[] = {0, 1, 64, 128, 196, 255};
constexpr auto ratingOwner = "no@email";
constexpr auto asfRating = "WM/SharedUserRating";
constexpr std::uint64_t maxFlacBlock = 0xffffff;

ID3v2::PopularimeterFrame *findRating(ID3v2::Tag &tag) {
    ID3v2::PopularimeterFrame *first = nullptr;
    for (auto *frame : tag.frameList("POPM")) {
        auto *popm = dynamic_cast<ID3v2::PopularimeterFrame *>(frame);
        if (!popm) continue;
        if (popm->email() == ratingOwner) return popm;
        if (!first) first = popm;
    }
    return first;
}

void updateRating(ID3v2::Tag &tag, int stars) {
    auto *frame = findRating(tag);
    if (!frame) {
        if (stars == 0) return;
        frame = new ID3v2::PopularimeterFrame;
        frame->setEmail(ratingOwner);
        tag.addFrame(frame);
    }
    // Keep the play count and never expose another user's rating after a clear.
    if (stars == 0 && frame->counter() == 0 && tag.frameList("POPM").size() == 1) {
        tag.removeFrame(frame);
    } else {
        frame->setRating(ratings[stars]);
    }
}

bool isNumber(const String &s) {
    return !s.isEmpty() && std::all_of(s.begin(), s.end(), [](wchar_t ch) {
        return ch >= L'0' && ch <= L'9';
    });
}

void applyChanges(PropertyMap &values, const PropertyMap &changes) {
    for (const auto &[key, items] : changes) {
        if (items.isEmpty() || (items.size() == 1 && items.front().isEmpty())) {
            values.erase(key);
            continue;
        }
        if ((key == "TRACKNUMBER" || key == "DISCNUMBER") &&
            items.size() == 1 && isNumber(items.front())) {
            const auto previous = values.value(key);
            if (previous.size() == 1) {
                const auto &old = previous.front();
                const int slash = old.find("/");
                if (slash > 0 && isNumber(old.substr(slash + 1))) {
                    values.replace(key, StringList(items.front() + old.substr(slash)));
                    continue;
                }
            }
        }
        values.replace(key, items);
    }
}

bool intersects(const PropertyMap &a, const PropertyMap &b) {
    return std::any_of(a.begin(), a.end(), [&](const auto &entry) {
        return b.contains(entry.first);
    });
}

// A full setProperties() merges distinct frames that share a key (e.g. TXXX:comment
// and COMM). Let TagLib map each frame in isolation and rebuild only affected ones.
bool patchFrames(File &file, ID3v2::Tag &tag, const PropertyMap &changes) {
    // TagUnion reads only the first non-empty tag. Carry visible text over when
    // adding ID3v2 to ID3v1, APE or RIFF INFO files, even on picture-only edits.
    auto values = tag.isEmpty() ? file.properties() : PropertyMap();
    if (changes.isEmpty() && values.isEmpty()) return true;
    ID3v2::Tag staging;
    for (auto left = tag.frameList().size(); left > 0; --left) {
        auto *frame = tag.frameList().front();
        tag.removeFrame(frame, false);
        staging.addFrame(frame);
        const auto fields = staging.properties();
        if (intersects(fields, changes)) {
            // A single frame such as TIPL may represent several distinct keys.
            values.merge(fields);
            staging.removeFrame(frame);
        } else {
            staging.removeFrame(frame, false);
            tag.addFrame(frame);
        }
    }
    applyChanges(values, changes);
    if (!staging.setProperties(values).isEmpty()) return false;
    while (!staging.frameList().isEmpty()) {
        auto *frame = staging.frameList().front();
        staging.removeFrame(frame, false);
        tag.addFrame(frame);
    }
    return true;
}

// Secondary tags can contain unrelated fields. Sync only existing copies of
// edited keys, without creating new ID3v1 or APE tags on an MP3.
PropertyMap propertiesForKeys(const PropertyMap &properties, const PropertyMap &keys) {
    PropertyMap matching;
    for (const auto &[key, items] : properties) {
        if (keys.contains(key)) matching.replace(key, items);
    }
    return matching;
}

bool syncExisting(Tag &tag, const PropertyMap &changes) {
    if (changes.isEmpty()) return false;
    auto values = tag.properties();
    const auto matching = propertiesForKeys(changes, values);
    if (matching.isEmpty()) return false;
    applyChanges(values, matching);
    tag.setProperties(values);
    return true;
}

// Free-form MP4 atoms are case sensitive, but their PropertyMap keys are
// uppercase. Avoid duplicating mixed-case atoms when writing unrelated text.
bool patchMp4(MP4::Tag &tag, const PropertyMap &changes) {
    auto *factory = MP4::ItemFactory::instance();
    auto values = propertiesForKeys(tag.properties(), changes);
    applyChanges(values, changes);
    StringList remove;
    for (const auto &[name, item] : tag.itemMap()) {
        const auto key = factory->propertyKeyForName(name.data(String::Latin1));
        if (!key.isEmpty() && changes.contains(key.upper())) remove.append(name);
    }
    for (const auto &name : remove) tag.removeItem(name);
    for (const auto &[key, items] : values) {
        auto [name, item] = factory->itemFromProperty(key, items);
        if (!item.isValid()) return false;
        tag.setItem(String(name, String::Latin1), item);
    }
    return true;
}

// ASF::Tag::setProperties converts DWORDs to strings, sometimes empty ones.
// Restore untouched attributes using TagLib's own key mapping.
bool patchAsf(ASF::Tag &tag, const PropertyMap &changes) {
    const auto original = tag.attributeListMap();
    auto values = tag.properties();
    applyChanges(values, changes);
    {
        // TagLib lazily populates a shared reverseKeyMap in ASF::Tag::setProperties.
        static std::mutex mappingMutex;
        const std::lock_guard<std::mutex> guard(mappingMutex);
        if (intersects(tag.setProperties(values), changes)) return false;
    }
    for (const auto &[name, attributes] : original) {
        ASF::Tag single;
        single.setAttribute(name, attributes);
        if (!intersects(single.properties(), changes)) tag.setAttribute(name, attributes);
    }
    return true;
}

bool containsEmptyImage(const Pictures &pictures) {
    return std::any_of(pictures.begin(), pictures.end(), [](const auto &p) {
        return p.value("data").toByteVector().isEmpty();
    });
}

bool preparePictures(File &file, Pictures &pictures) {
    const auto current = file.complexProperties("PICTURE");
    if (containsEmptyImage(current) || containsEmptyImage(pictures)) return false;
    int front = 0, back = 0;
    for (auto &picture : pictures) {
        const auto type = picture.value("pictureType").toString();
        if (dynamic_cast<APE::File *>(&file)) {
            if (type == "Front Cover") ++front;
            else if (type == "Back Cover") ++back;
            else return false;
            if (front > 1 || back > 1) return false;
        } else if (dynamic_cast<MP4::File *>(&file)) {
            if (!type.isEmpty() && type != "Front Cover" && type != "Other") return false;
            if (!picture.value("description").toString().isEmpty()) return false;
        } else if (dynamic_cast<FLAC::File *>(&file)) {
            // FLAC silently drops blocks larger than a 24-bit length on save.
            const std::uint64_t bytes = picture.value("data").toByteVector().size();
            const auto mime = picture.value("mimeType").toString().data(String::UTF8);
            const auto description = picture.value("description").toString().data(String::UTF8);
            if (bytes + 32 + mime.size() + description.size() > maxFlacBlock) return false;
        }
        // Kotlin does not carry the optional FLAC/Vorbis image dimensions.
        for (const auto &old : current) {
            if (old.contains("width") && old.value("data").toByteVector() == picture.value("data").toByteVector()) {
                for (const auto *key : {"width", "height", "colorDepth", "numColors"}) {
                    picture[key] = old.value(key);
                }
                break;
            }
        }
    }
    return true;
}

// TagUnion exposes only the first tag with images. The other tag may have
// a separate back cover that the editor never saw.
bool syncApeCovers(APE::Tag &ape, const Pictures &before, const Pictures &after, int &tags) {
    auto covers = ape.complexProperties("PICTURE");
    bool changed = false;
    for (auto it = covers.begin(); it != covers.end();) {
        const auto type = it->value("pictureType").toString();
        auto sameType = [&](const VariantMap &p) { return p.value("pictureType").toString() == type; };
        const auto old = std::find_if(before.begin(), before.end(), sameType);
        const auto next = std::find_if(after.begin(), after.end(), sameType);
        if (old == before.end() || (next != after.end() &&
            old->value("data").toByteVector() == next->value("data").toByteVector() &&
            old->value("description").toString() == next->value("description").toString())) {
            ++it;
            continue;
        }
        changed = true;
        if (next == after.end()) it = covers.erase(it);
        else *it++ = *next;
    }
    if (!changed) return true;
    tags |= MPEG::File::APE;
    return !containsEmptyImage(covers) && ape.setComplexProperties("PICTURE", covers);
}

bool saveMpeg(MPEG::File &file, const PropertyMap &changes, int rating, const Pictures *pictures) {
    const auto previous = pictures && file.APETag() ? file.complexProperties("PICTURE") : Pictures{};
    auto &id3 = *file.ID3v2Tag(true);
    if (!patchFrames(file, id3, changes)) return false;
    if (rating >= 0) updateRating(id3, rating);
    if (pictures && !id3.setComplexProperties("PICTURE", *pictures)) return false;

    int tags = MPEG::File::ID3v2;
    if (file.hasID3v1Tag() && syncExisting(*file.ID3v1Tag(), changes)) {
        tags |= MPEG::File::ID3v1;
    }
    if (auto *ape = file.APETag()) {
        if (syncExisting(*ape, changes)) tags |= MPEG::File::APE;
        if (pictures && !syncApeCovers(*ape, previous, *pictures, tags)) return false;
    }
    return file.save(tags, File::StripNone, ID3v2::v4, File::DoNotDuplicate);
}

} // namespace

int readRating(TagLib::File &file) {
    if (auto *asf = dynamic_cast<TagLib::ASF::File *>(&file)) {
        const auto attributes = asf->tag()->attribute(asfRating);
        if (attributes.isEmpty()) return -1;
        const auto &attribute = attributes.front();
        int value;
        if (attribute.type() == TagLib::ASF::Attribute::UnicodeType) {
            bool ok = false;
            value = attribute.toString().toInt(&ok);
            if (!ok) return -1;
        } else {
            value = static_cast<int>(attribute.toUInt());
        }
        if (value < 0 || value > 99) return -1;
        if (value == 0) return 0;
        // Windows System.Rating rounds the 1..99 scale to 1, 25, 50, 75 and 99.
        return value >= 88 ? 5 : value >= 63 ? 4 : value >= 38 ? 3 : value >= 13 ? 2 : 1;
    }
    auto *mpeg = dynamic_cast<TagLib::MPEG::File *>(&file);
    if (!mpeg || !mpeg->ID3v2Tag()) return -1;
    const auto *frame = findRating(*mpeg->ID3v2Tag());
    if (!frame) return -1;
    for (int stars = 5; stars > 0; --stars) {
        if (frame->rating() >= ratings[stars]) return stars;
    }
    return 0;
}

bool saveTags(TagLib::File &file, const TagLib::PropertyMap &updates, int rating,
              const TagLib::List<TagLib::VariantMap> *pictures) {
    if (rating < -1 || rating > 5) return false;
    if (updates.isEmpty() && rating < 0 && !pictures) return true;
    Pictures prepared;
    if (pictures) {
        prepared = *pictures;
        if (!preparePictures(file, prepared)) return false;
        pictures = &prepared;
    }
    auto *mpeg = dynamic_cast<TagLib::MPEG::File *>(&file);
    auto changes = updates;
    auto *asf = dynamic_cast<TagLib::ASF::File *>(&file);
    if (rating >= 0 && asf) {
        constexpr unsigned stars[] = {0, 1, 25, 50, 75, 99};
        if (rating == 0) asf->tag()->removeItem(asfRating);
        else asf->tag()->setAttribute(asfRating, TagLib::ASF::Attribute(stars[rating]));
    } else if (rating >= 0) {
        changes.replace("POPM", {});
        changes.replace("RATE", {});
        changes.replace("RATING", !mpeg && rating > 0
            ? TagLib::StringList(TagLib::String::number(rating * 20)) : TagLib::StringList());
    }
    if (mpeg) return saveMpeg(*mpeg, changes, rating, pictures);

    if (auto *wav = dynamic_cast<TagLib::RIFF::WAV::File *>(&file)) {
        if (!patchFrames(file, *wav->ID3v2Tag(), changes)) return false;
        if (wav->hasInfoTag()) syncExisting(*wav->InfoTag(), changes);
    } else if (auto *ape = dynamic_cast<TagLib::APE::File *>(&file)) {
        auto values = file.properties();
        applyChanges(values, changes);
        if (intersects(ape->APETag(true)->setProperties(values), changes)) return false;
        if (ape->hasID3v1Tag()) syncExisting(*ape->ID3v1Tag(), changes);
    } else if (auto *mp4 = dynamic_cast<TagLib::MP4::File *>(&file)) {
        if (!changes.isEmpty() && !patchMp4(*mp4->tag(), changes)) return false;
    } else if (asf) {
        if (!changes.isEmpty() && !patchAsf(*asf->tag(), changes)) return false;
    } else if (!changes.isEmpty()) {
        auto values = file.properties();
        applyChanges(values, changes);
        const auto rejected = file.setProperties(values);
        if (intersects(rejected, changes)) return false;
    }
    if (auto *flac = dynamic_cast<TagLib::FLAC::File *>(&file)) {
        if (!changes.isEmpty() && flac->hasID3v2Tag()) {
            auto &id3 = *flac->ID3v2Tag();
            const auto matching = propertiesForKeys(changes, id3.properties());
            if (!matching.isEmpty() && !patchFrames(file, id3, matching)) return false;
        }
        if (flac->hasID3v1Tag()) syncExisting(*flac->ID3v1Tag(), changes);
        if (flac->xiphComment() && flac->xiphComment()->render(false).size() > maxFlacBlock)
            return false;
    }
    if (pictures && !file.setComplexProperties("PICTURE", *pictures)) return false;
    return file.save();
}

} // namespace lyrico
