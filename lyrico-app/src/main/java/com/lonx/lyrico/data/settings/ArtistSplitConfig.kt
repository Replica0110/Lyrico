package com.lonx.lyrico.data.settings

import kotlinx.serialization.Serializable

@Serializable
data class ArtistSplitConfig(
    val enabled: Boolean = true,
    val separators: List<TextRule> = DEFAULT_SEPARATORS,
    val noSplitArtists: List<TextRule> = DEFAULT_NO_SPLIT_ARTISTS,
) {
    companion object {
        val DEFAULT_SEPARATORS = listOf(
            TextRule("/", id = "slash"),
            TextRule("／", id = "fullwidth_slash"),
            TextRule(";", id = "semicolon"),
            TextRule("；", id = "fullwidth_semicolon"),
            TextRule(",", id = "comma"),
            TextRule("，", id = "fullwidth_comma"),
            TextRule("、", id = "ideographic_comma"),
            TextRule("&", id = "ampersand"),
            TextRule(" feat. ", id = "feat_dot"),
            TextRule(" ft. ", id = "ft_dot"),
            TextRule(" featuring ", id = "featuring"),
        )

        val DEFAULT_NO_SPLIT_ARTISTS = listOf(
            TextRule("Simon & Garfunkel", id = "simon_and_garfunkel"),
            TextRule("Earth, Wind & Fire", id = "earth_wind_and_fire"),
            TextRule("BUMP OF CHICKEN", id = "bump_of_chicken"),
        )
    }
}
