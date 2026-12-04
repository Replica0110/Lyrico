package com.lonx.lyrico.data.cache

import androidx.annotation.StringRes
import com.lonx.lyrico.R


enum class CacheCategory(
    @field:StringRes val labelRes: Int
) {
    IMAGE(R.string.cache_category_image),
    NETWORK(R.string.cache_category_network),
    PLUGIN(R.string.cache_category_plugin),
    AUDIO(R.string.cache_category_audio),
    DOWNLOAD(R.string.cache_category_download),
    SHARE(R.string.cache_category_share),
    EXTERNAL(R.string.cache_category_external),
    OTHER(R.string.cache_category_other)
}
