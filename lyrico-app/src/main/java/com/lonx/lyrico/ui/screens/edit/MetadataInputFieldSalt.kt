package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.editor.EditorFieldHeader
import com.lonx.lyrico.ui.components.editor.RatingStars
import com.moriafly.salt.ui.RoundedColumn


@Composable
internal fun RatingFieldSalt(rating: Int?, onRatingChange: (Int) -> Unit) {
    RoundedColumn {
        Column(Modifier.fillMaxWidth()) {
            EditorFieldHeader(label = stringResource(R.string.label_rating))
            Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)) {
                RatingStars(rating, onRatingChange)
            }
        }
    }
}
