package com.lonx.lyrico.ui.components.library

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.song.scan.LibraryScanProgress
import com.lonx.lyrico.data.song.scan.LibraryScanStage
import com.lonx.lyrico.ui.components.library.illustration.TagScanIllustration
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate

@Composable
internal fun LibraryScanStatus(
    progress: LibraryScanProgress,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = LocalLibraryBottomContentPadding.current)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        val scanning = progress.stage == LibraryScanStage.LISTING_FILES ||
            progress.stage == LibraryScanStage.READING_METADATA
        val compact = maxHeight < 240.dp
        val scrollable = Modifier.verticalScroll(rememberScrollState())
        if (compact && maxWidth >= 420.dp) {
            Row(
                modifier = scrollable,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TagScanIllustration(scanning = scanning, compact = true)
                ScanDetails(progress)
            }
        } else {
            Column(
                modifier = scrollable,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 24.dp),
            ) {
                TagScanIllustration(scanning = scanning, compact = compact)
                ScanDetails(progress)
            }
        }
    }
}

@Composable
private fun ScanDetails(progress: LibraryScanProgress) {
    val title = when (progress.stage) {
        LibraryScanStage.LISTING_FILES -> R.string.scan_progress_listing
        LibraryScanStage.READING_METADATA -> R.string.scan_progress_reading
        LibraryScanStage.WRITING_DATABASE -> R.string.scan_progress_writing
        LibraryScanStage.FINISHED -> R.string.scan_progress_finished
    }
    val reading = progress.stage == LibraryScanStage.READING_METADATA
    // 等待曲库查询返回时，扫描器已清空进度。沿用进入写库阶段时的最终读数。
    val counts = if (progress.stage == LibraryScanStage.WRITING_DATABASE) {
        remember { progress }
    } else {
        progress
    }
    val current = counts.current
    val total = counts.total
    Column(
        modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            LibraryItemText(
                text = stringResource(title),
                modifier = Modifier.padding(end = 12.dp),
                fontWeight = FontWeight.SemiBold,
            )
            if (total > 0) {
                val description = stringResource(R.string.scan_progress_read_complete, current, total)
                LibraryItemText(
                    text = stringResource(R.string.scan_progress_count, current, total),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                    color = libraryItemPalette().accent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        when {
            total > 0 && current == total -> AppLinearProgressIndicator(1f, Modifier.fillMaxWidth())
            reading && total > 0 -> ReadingProgress(current.toFloat() / total)
            else -> AppLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        ScanFileName(if (reading) progress.currentFile else null)
    }
}

@Composable
private fun ReadingProgress(fraction: Float) {
    val progress by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 100, easing = LinearEasing),
        label = "scanProgress",
    )
    AppLinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ScanFileName(file: String?) {
    // 文件名需要时间阅读。只合并文件名更新，计数和阶段始终跟随扫描器。
    val name = if (file != null) {
        val latest by rememberUpdatedState(file)
        var visible by remember { mutableStateOf(file) }
        LaunchedEffect(Unit) {
            snapshotFlow { latest }.conflate().collect {
                visible = it
                delay(400)
            }
        }
        visible
    } else {
        ""
    }
    LibraryItemText(
        text = name,
        // 为不同文字的字体留出相同行高，文件名切换时上方的进度条保持原位。
        modifier = Modifier.heightIn(min = with(LocalDensity.current) { 22.sp.toDp() }).wrapContentHeight(),
        color = libraryItemPalette().secondary,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.MiddleEllipsis,
    )
}
