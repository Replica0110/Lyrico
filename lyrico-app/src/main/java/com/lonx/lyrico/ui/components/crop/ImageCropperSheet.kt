package com.lonx.lyrico.ui.components.crop

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** The crop workflow is shared; each engine keeps its own sheet chrome and confirm affordance. */
@Composable
fun ImageCropperSheet(
    show: Boolean,
    bitmap: Bitmap?,
    title: String,
    onCrop: (Bitmap) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ImageCropperSheetSalt(show, bitmap, title, onCrop, onDismissRequest, onDismissFinished)
        UiEngine.MIUIX -> ImageCropperSheetMiuix(show, bitmap, title, onCrop, onDismissRequest, onDismissFinished)
    }
}
