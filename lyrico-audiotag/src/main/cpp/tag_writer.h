#pragma once

#include <tfile.h>
#include <tpropertymap.h>
#include <tvariant.h>

namespace lyrico {

// -1 falls back to text tags. Zero is an explicitly unrated native field.
int readRating(TagLib::File &file);

TagLib::List<TagLib::VariantMap> readPictures(TagLib::File &file);

// An absent picture list leaves images untouched. An empty list clears them.
bool saveTags(TagLib::File &file, const TagLib::PropertyMap &updates, int rating,
              const TagLib::List<TagLib::VariantMap> *pictures);

} // namespace lyrico
