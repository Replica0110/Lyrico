package com.lonx.lyrico.ui.components.message

import android.content.ClipData
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun TopMessageButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier.clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, label, Modifier.size(18.dp))
        } else {
            Text(
                label,
                modifier = Modifier.padding(horizontal = 10.dp),
                color = messageAccent(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** Preserve the full diagnostic for copying, even if the visible summary wraps. */
internal fun diagnosticMessage(text: String, durationMillis: Long? = 9000L) = TopMessage(
    text = text,
    kind = MessageKind.Error,
    durationMillis = durationMillis,
    showCloseButton = true,
    maxLines = 4,
    action = { CopyMessageButton(text) },
)

/** Confirm the copy in place so that a persistent message remains available for inspection. */
@Composable
internal fun CopyMessageButton(text: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(android.R.string.copy)
    var copied by remember(text) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    TopMessageButton(
        label = if (copied) stringResource(R.string.msg_copied_to_clipboard) else label,
        icon = if (copied) LucideIcons.Check else LucideIcons.Copy,
    ) {
        scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text)))
            copied = true
        }
    }
}
