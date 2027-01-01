package com.lonx.lyrico.data.settings

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.lonx.lyrico.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
enum class AppLanguage(val languageTag: String, @param:StringRes val labelRes: Int) {
    @SerialName("system")
    SYSTEM("", R.string.language_system),
    @SerialName("en")
    ENGLISH("en", R.string.language_english),
    @SerialName("zh-CN")
    SIMPLIFIED_CHINESE("zh-CN", R.string.language_simplified_chinese),
    @SerialName("zh-TW")
    TRADITIONAL_CHINESE_TAIWAN("zh-TW", R.string.language_traditional_chinese_taiwan),
    @SerialName("zh-HK")
    TRADITIONAL_CHINESE_HONG_KONG("zh-HK", R.string.language_traditional_chinese_hong_kong);

    fun select() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
    }

    companion object {
        fun current(): AppLanguage {
            val tag = AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag().orEmpty()
            return entries.firstOrNull { it.languageTag == tag } ?: SYSTEM
        }
    }
}
