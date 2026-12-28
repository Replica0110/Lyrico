package com.lonx.lyrico.ui.components.crop

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetConfirmActions
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator

@Composable
internal fun ImageCropperSheetMiuix(
    show: Boolean,
    bitmap: Bitmap?,
    title: String,
    onCrop: (Bitmap) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val state = bitmap?.let { rememberImageCropperState(it) }
    MiuixBottomSheet(
        show = show,
        title = title,
        enableNestedScroll = false,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        footer = {
            SheetConfirmActions(
                cancelText = stringResource(R.string.cancel),
                confirmText = stringResource(R.string.confirm),
                onCancel = onDismissRequest,
                confirmEnabled = state != null,
                onConfirm = {
                    state?.crop()?.let(onCrop)
                    onDismissRequest()
                },
            )
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(LocalSheetHeaderPadding.current)) {
            if (state != null) {
                ImageCropper(state, Modifier.fillMaxWidth())
            } else {
                Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}
