@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.song

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.db.entity.getUri
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.moriafly.salt.ui.ItemValue
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText
import com.moriafly.salt.ui.innerPadding

@Composable
internal fun SongDetailBottomSheetSalt(
    show: Boolean,
    song: SongEntity,
    title: String,
    artist: String,
    rows: List<Pair<String, String?>>,
    onDismissRequest: () -> Unit,
    onCopy: (String) -> Unit,
) {
    SaltBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        onDismissFinished = {},
        scrollContent = true,
    ) {
        RoundedColumn {
            Row(
                modifier = Modifier.fillMaxWidth().innerPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PreviewableImage(
                    model = CoverRequest(song.getUri, song.fileLastModified),
                    contentDescription = song.title ?: song.fileName,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.ic_album_24dp),
                    error = painterResource(R.drawable.ic_album_24dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SaltText(
                        text = title,
                        style = SaltTheme.textStyles.main,
                        fontWeight = FontWeight.Bold,
                    )
                    SaltText(
                        text = artist,
                        style = SaltTheme.textStyles.main,
                        color = SaltTheme.colors.highlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        RoundedColumn {
            rows.forEach { (label, value) ->
                SongDetailItemSalt(label = label, value = value, onCopy = onCopy)
            }
        }
    }
}

@Composable
private fun SongDetailItemSalt(
    label: String,
    value: String?,
    onCopy: ((String) -> Unit)? = null
) {
    if (value.isNullOrBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = SaltTheme.dimens.padding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            ItemValue(text = label, sub = value)
        }
        if (onCopy != null) {
            SaltIconButton(
                icon = LucideIcons.Copy,
                label = stringResource(R.string.msg_copied_to_clipboard),
                onClick = { onCopy(value) },
                size = 32.dp,
                iconSize = 16.dp
            )
        }
    }
}
