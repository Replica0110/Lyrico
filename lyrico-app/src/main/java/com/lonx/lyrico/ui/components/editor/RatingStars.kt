package com.lonx.lyrico.ui.components.editor

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** 评分与清空规则共用，图标与点击反馈跟随当前主题。 */
@Composable
internal fun RatingStars(rating: Int?, onRatingChange: (Int) -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> RatingStarsSalt(rating, onRatingChange)
        UiEngine.MIUIX -> RatingStarsMiuix(rating, onRatingChange)
    }
}
