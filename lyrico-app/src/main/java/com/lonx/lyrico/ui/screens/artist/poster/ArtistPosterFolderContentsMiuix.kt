package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterFile
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.card.MiuixPageCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.image.ImageViewer
import com.lonx.lyrico.ui.components.image.ImageViewerItem
import com.lonx.lyrico.ui.components.image.ImageViewerMenuAction
import com.lonx.lyrico.ui.components.image.ImageViewerSource
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.ArtistPosterIllustration
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun ArtistPosterFolderContentsMiuix(
    folder: ArtistPosterFolder,
    revision: Long,
    isLoading: Boolean,
    enabled: Boolean,
    hasError: Boolean,
    onChangeFolder: () -> Unit,
    onRefresh: () -> Unit,
    onFileMenu: (ArtistPosterFile) -> Unit,
    onCrop: (ArtistPosterFile, android.graphics.Bitmap) -> Unit,
    onRename: (ArtistPosterFile) -> Unit,
    onArtistDetails: (ArtistPosterFile) -> Unit,
    onPreviewSelection: (String) -> Unit,
    previewUri: String?,
    onDismissPreview: () -> Unit,
    padding: PaddingValues,
    scrollBehavior: PageScrollBehavior
) {
    val files = folder.posters.orEmpty()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    BindMiuixTopBarScrollState(scrollBehavior) {
        if (files.isEmpty()) listState.canScrollBackward else gridState.canScrollBackward
    }
    val nestedScrollConnection = scrollBehavior.nestedScrollConnection
    val scrollModifier = (Modifier
        .scrollEndHaptic()
        .pageOverscrollMiuix(scrollBehavior)
        .nestedScroll(nestedScrollConnection))
        .fillMaxSize()
    if (files.isEmpty()) {
        // 空/加载态也必须是可滚动容器：纯 Column 在内容不足一屏时完全不能滚动，
        // 和列表页（空状态作为列表项）不一致。
        LazyColumn(
            state = listState,
            modifier = scrollModifier,
            contentPadding = padding,
            overscrollEffect = null,
        ) {
            item(key = "folder") {
                ArtistPosterDirectoryCardMiuix(folder, Modifier.padding(top = 12.dp))
            }
            item(key = "state") {
                // 撑满一屏，保证内容一定超过视口，短内容也能拖动。
                val blockModifier = Modifier.fillMaxWidth().fillParentMaxHeight()
                if (isLoading) {
                    Box(blockModifier, contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val unavailable = folder.posters == null
                    IllustratedEmptyState(
                        illustration = {
                            if (unavailable || hasError) LoadErrorIllustration(it) else ArtistPosterIllustration(it)
                        },
                        title = stringResource(if (unavailable) R.string.artist_poster_folder_unavailable else R.string.artist_poster_no_files),
                        summary = stringResource(if (hasError) R.string.artist_poster_folder_error else if (unavailable) R.string.artist_poster_folders_empty else R.string.artist_poster_empty_hint),
                        icon = if (unavailable) LucideIcons.Folder else LucideIcons.RefreshCw,
                        actionText = stringResource(if (unavailable) R.string.artist_poster_folder_change else R.string.action_refresh_folder),
                        onAction = if (unavailable) onChangeFolder else onRefresh,
                        modifier = blockModifier
                    )
                }
            }
        }
        return
    }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(140.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = padding,
        modifier = scrollModifier,
        overscrollEffect = null
    ) {
        item(key = "folder", span = { GridItemSpan(maxLineSpan) }) {
            ArtistPosterDirectoryCardMiuix(folder, Modifier.padding(top = 12.dp))
        }
        if (isLoading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(12.dp))
            }
        }
        if (hasError) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(R.string.artist_poster_folder_error),
                    color = MiuixTheme.colorScheme.error,
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
        items(files, key = { it.uri }) { file ->
                MiuixListCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = if (enabled && !isLoading) { { onFileMenu(file) } } else null,
                    showIndication = true
                ) {
                    PosterImage(file, revision, Modifier.fillMaxWidth().aspectRatio(4f / 5f), ContentScale.Crop)
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(
                            file.artistName ?: stringResource(R.string.label_artist_image_unmatched),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                            color = MiuixTheme.colorScheme.onSurfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            file.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

        }
    }
    val previewIndex = files.indexOfFirst { it.uri == previewUri }
    if (previewIndex >= 0) {
        PosterPreview(files, previewIndex, revision,
            onRename = onRename, onArtistDetails = onArtistDetails, onPreviewSelection = onPreviewSelection,
            onCrop = onCrop, enabled = enabled,
            onDismiss = onDismissPreview)
    }
}

/**
 * 文件夹信息：只展示名称与完整路径，不换行截断、也不放操作。
 * 切换文件夹的入口在顶栏菜单里，页面上不再重复一个。
 */
@Composable
private fun ArtistPosterDirectoryCardMiuix(
    folder: ArtistPosterFolder,
    modifier: Modifier = Modifier
) {
    MiuixPageCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = folder.name,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Text(
                text = folder.path,
                style = MiuixTheme.textStyles.body1,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun PosterImage(file: ArtistPosterFile, revision: Long, modifier: Modifier, scale: ContentScale) {
    val context = LocalContext.current
    val request = remember(file, revision, context) {
        ImageRequest.Builder(context)
            .data(if (file.name.endsWith(".mp4", true)) file else file.uri.toUri())
            .memoryCacheKey("poster:${file.uri}:${file.lastModified}:$revision")
            .diskCacheKey("poster:${file.uri}:${file.lastModified}:$revision")
            .build()
    }
    var failed by remember(file, revision) { mutableStateOf(false) }
    var loading by remember(file, revision) { mutableStateOf(true) }
    val background = MiuixTheme.colorScheme.surfaceVariant
    Box(modifier.background(background), contentAlignment = Alignment.Center) {
        AsyncImage(request, file.name, Modifier.fillMaxSize(), contentScale = scale,
            onSuccess = { loading = false; failed = false }, onError = { loading = false; failed = true })
        if (loading) {
            CircularProgressIndicator(size = 24.dp)
        }
        if (failed) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(LucideIcons.Image, null)
                Text(stringResource(R.string.artist_poster_preview_error), fontSize = MiuixTheme.textStyles.body2.fontSize)
        }
    }
}

@Composable
private fun PosterPreview(files: List<ArtistPosterFile>, initialPage: Int, revision: Long,
    onRename: (ArtistPosterFile) -> Unit, onArtistDetails: (ArtistPosterFile) -> Unit,
    onPreviewSelection: (String) -> Unit, onCrop: (ArtistPosterFile, android.graphics.Bitmap) -> Unit,
    enabled: Boolean, onDismiss: () -> Unit) {
    val renameLabel = stringResource(R.string.action_rename)
    val detailsLabel = stringResource(R.string.poster_artist_details)
    val unmatchedLabel = stringResource(R.string.poster_artist_unmatched)
    ImageViewer(
        items = remember(files, revision) { files.map { file ->
            ImageViewerItem(file.uri, file.name,
                ImageViewerSource.Location(file.uri),
                isVideo = file.name.endsWith(".mp4", true), revision = revision + file.lastModified)
        } }, initialPage = initialPage,
        actionsEnabled = enabled,
        cropTitle = stringResource(R.string.label_crop_artist_image),
        onCrop = { index, bitmap -> onCrop(files[index], bitmap) },
        menuActions = { index ->
            val file = files[index]
            listOf(
                ImageViewerMenuAction(
                    title = renameLabel, icon = LucideIcons.Pencil, tone = PreferenceIconTone.Appearance,
                    enabled = enabled, onClick = { onRename(file) }),
                ImageViewerMenuAction(
                    title = detailsLabel, icon = LucideIcons.Users, tone = PreferenceIconTone.Tools,
                    enabled = enabled && file.artistId != null,
                    summary = if (file.artistId == null) unmatchedLabel else null,
                    onClick = { onArtistDetails(file) }),
            )
        },
        onCurrentChanged = { onPreviewSelection(files[it].uri) }, onDismiss = onDismiss
    )
}
