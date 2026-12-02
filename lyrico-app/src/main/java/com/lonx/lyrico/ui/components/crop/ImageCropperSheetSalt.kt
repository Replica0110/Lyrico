@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.crop

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun ImageCropperSheetSalt(
    show: Boolean,
    bitmap: Bitmap?,
    title: String,
    onCrop: (Bitmap) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val state = bitmap?.let { rememberImageCropperState(it) }
    SaltBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        // 裁剪画布不应放进 RoundedColumn 分组，也不自滚，直接铺满内容区。
        groupContent = false,
        title = title,
        header = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SaltIconButton(
                    LucideIcons.Check,
                    stringResource(R.string.confirm),
                    enabled = state != null,
                    onClick = {
                        state?.crop()?.let(onCrop)
                        onDismissRequest()
                    },
                )
            }
        },
    ) {
        if (state != null) {
            // 裁剪画布不再贴边：外壳左右和底部带安全区边距，画布铺满内容区时会被截掉四角，
            // 这里留一档与 RoundedColumn 相同的边距，保证裁剪画面和裁剪框的边角完整。
            ImageCropper(state, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
        } else {
            Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = SaltTheme.colors.highlight,
                    trackColor = SaltTheme.colors.stroke,
                )
            }
        }
    }
}
