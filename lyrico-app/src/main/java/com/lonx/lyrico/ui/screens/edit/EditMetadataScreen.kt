package com.lonx.lyrico.ui.screens.edit

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioPictureSupport
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.artistPictureTypes
import com.lonx.audiotag.model.type
import com.lonx.lyrico.ExternalAudioEditHost
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterReader
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.editfield.EditFieldDefinition
import com.lonx.lyrico.data.editfield.toEditFieldBlocks
import com.lonx.lyrico.data.export.ExportDestination
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.file.AudioFileAccess
import com.lonx.lyrico.data.song.file.AudioFileInfo
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.domain.artist.ArtistNameSplitter
import com.lonx.lyrico.domain.poster.ArtistPosterGrouping
import com.lonx.lyrico.domain.poster.ArtistPosterPages
import com.lonx.lyrico.domain.poster.ResolvedArtistPoster
import com.lonx.lyrico.platform.audio.PlaybackGain
import com.lonx.lyrico.plugin.source.SearchSourceProvider
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.cover.rememberArtistPosterSource
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.editor.CustomTagInputDialog
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenu
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenuPosition
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenuStyle
import com.lonx.lyrico.ui.components.fab.FabIconColors
import com.lonx.lyrico.ui.components.fab.FabMenuItem
import com.lonx.lyrico.ui.components.fab.edgePadding
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.lyrics.LyricsProcessingSheet
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.TopMessageHandle
import com.lonx.lyrico.ui.components.message.diagnosticMessage
import com.lonx.lyrico.ui.components.poster.ArtistPosterMenu
import com.lonx.lyrico.ui.components.poster.rememberArtistPosterMenuState
import com.lonx.lyrico.ui.components.sheet.ExportDestinationBottomSheet
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.components.song.SongDetailBottomSheet
import com.lonx.lyrico.ui.lyrics.rememberAnnotationDraft
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.EditFieldSettingsDestination
import com.lonx.lyrico.ui.navigation.EditorResult
import com.lonx.lyrico.ui.navigation.SearchCoverDestination
import com.lonx.lyrico.ui.navigation.SearchLyricsDestination
import com.lonx.lyrico.ui.navigation.SearchResultsDestination
import com.lonx.lyrico.ui.playback.LocalPlayMusic
import com.lonx.lyrico.ui.playback.PreviewSong
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class
)
@Composable
internal fun EditMetadataScreen(
    navigator: AppNavigator,
    songFileUri: String,
    externalEditRequestId: Long? = null,
) {
    val viewModel: EditMetadataViewModel = koinViewModel()
    val pictureEditor = viewModel.pictures
    val pictureRequests = pictureEditor.pendingRequests
    val uiState by viewModel.uiState.collectAsState()
    var pendingDeleteCustomTag by remember { mutableStateOf<String?>(null) }
    val playMusic = LocalPlayMusic.current
    val originalTagData = uiState.originalTagData
    val editingTagData = uiState.editingTagData
    val fieldUndo = remember(songFileUri) { EditMetadataUndoState() }
    LaunchedEffect(uiState) { fieldUndo.discardChangedFields() }
    // 内嵌海报之外，还可以按「文件名 = 艺术家名」去外置艺术家海报文件夹里找
    val artistPosterSource = rememberArtistPosterSource()
    /**
     * 某位艺术家的**外置**海报请求：只按文件名去海报文件夹里找。
     *
     * 必须一位艺术家一个请求——外置海报是按文件名认人的，整段艺术家字段（`A/B/C`）匹配不到 `A.jpg`。
     * 也必须是 folder-only：内嵌海报的归属由 [ArtistPosterPages] / `ArtistPosterGrouping` 决定，
     * 若这里再让取图链路按自己的规则找一次内嵌图，两边对「描述为空」的旧图会给出不同答案，
     * 多艺术家时就会出现几位艺术家显示同一张图、各自的海报文件永远查不到。
     */
    fun artistPosterFileRequest(artistName: String): CoverRequest? {
        if (artistName.isBlank()) return null
        val folder = artistPosterSource?.folder ?: return null
        return CoverRequest(
            uri = songFileUri.toUri(),
            lastUpdate = 0L,
            pictureType = AudioPictureType.Artist,
            fallbackPictureTypes = listOf(AudioPictureType.LeadArtist, AudioPictureType.Band),
            // 外置海报只是内嵌艺术家海报缺失时的兜底，不要退化成普通封面
            fallbackToAny = false,
            skipEmbeddedPictures = true,
            artistName = artistName,
            artistPosterFolders = listOf(folder),
            artistPosterRevision = artistPosterSource.revision
        )
    }
    val messages = LocalTopMessages.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = context as Activity
    var showDiscardDialog by remember(songFileUri, externalEditRequestId) { mutableStateOf(false) }

    fun closeEditor(saved: Boolean) {
        if (externalEditRequestId != null) {
            (activity as? ExternalAudioEditHost)?.finishExternalAudioEdit(
                requestId = externalEditRequestId,
                saved = saved,
            )
        } else {
            navigator.back()
        }
    }

    fun requestExit() {
        scope.launch {
            // 等输入框的 snapshotFlow 将本帧输入或清空操作同步到草稿。
            withFrameNanos { }
            val state = viewModel.uiState.value
            if (state.isSaving || state.saveSuccess == true) return@launch
            if (state.hasUnsavedChanges()) {
                showDiscardDialog = true
            } else {
                closeEditor(saved = false)
            }
        }
    }

    // 艺术家字段按「艺术家拆分规则」拆成一个个艺术家；艺术家海报用图片描述记录归属
    val artistSplitConfig by viewModel.artistSplitConfig.collectAsState()
    val artistNames = remember(editingTagData?.artist, artistSplitConfig) {
        ArtistNameSplitter.splitArtists(editingTagData?.artist, artistSplitConfig)
    }
    // 标签里的所有艺术家图片，以及每张图片归属的艺术家
    val pictures = editingTagData?.pictures.orEmpty()
    val originalPictures = originalTagData?.pictures.orEmpty()
    val artistPictureEntries = remember(pictures, artistNames) {
        ArtistPosterGrouping.entries(pictures, artistNames)
    }
    val originalArtistPictures = remember(originalPictures) {
        originalPictures.filter { it.type in artistPictureTypes }
    }
    val artistPages = remember(pictures, originalPictures, artistNames) {
        ArtistPosterPages.build(pictures, originalPictures, artistNames)
    }
    fun previewSong() = PreviewSong(
        uri = songFileUri,
        title = editingTagData?.title?.takeIf { it.isNotBlank() } ?: uiState.fileName.orEmpty(),
        artist = editingTagData?.artist.orEmpty(),
        album = editingTagData?.album.orEmpty(),
        durationMs = originalTagData?.durationMilliseconds?.toLong() ?: 0L,
        cover = uiState.coverUri,
        gain = PlaybackGain(editingTagData),
    )

    fun searchLyrics() {
        navigator.navigate(
            SearchLyricsDestination(
                title = editingTagData?.title.orEmpty(),
                artist = editingTagData?.artist.orEmpty(),
                album = editingTagData?.album.orEmpty(),
                date = editingTagData?.date.orEmpty(),
                songLanguage = editingTagData?.language,
            ),
            searchSong = previewSong(),
        )
    }

    // BottomSheet 状态
    var fileInfo by remember(songFileUri) { mutableStateOf<AudioFileInfo?>(null) }
    var showCoverOptionsSheet by remember { mutableStateOf(false) }
    var showLyricsActionBottomSheet by remember { mutableStateOf(false) }
    var showLyricsExportDestinationSheet by remember { mutableStateOf(false) }
    var showCoverExportDestinationSheet by remember { mutableStateOf(false) }
    var showPlainLyricsSheet by remember { mutableStateOf(false) }
    var showCropSheet by remember { mutableStateOf(false) }
    var showAddCustomTagDialog by remember { mutableStateOf(false) }
    var lyricsOperation by remember { mutableStateOf(LyricsOperation.CONVERT) }
    var showLyricsProcessingSheet by remember { mutableStateOf(false) }
    var bitmapToCrop by remember { mutableStateOf<Bitmap?>(null) }
    var cropRequest by remember { mutableStateOf<CropRequest>(CropRequest.Cover) }
    var cropTicket by remember { mutableStateOf<PictureEditSession.Ticket?>(null) }
    var cropPreparation by remember { mutableStateOf<Any?>(null) }
    var isFabMenuExpanded by remember { mutableStateOf(false) }
    var isSearchFabMenuExpanded by remember { mutableStateOf(false) }
    // 艺术家海报的菜单与选择面板由组件自己管理
    val artistPosterMenu = rememberArtistPosterMenuState()
    var addPosterArtistName by remember { mutableStateOf<String?>(null) }

    val clipboardManager = LocalClipboard.current

    fun recordPictureUndo(artist: Boolean, restoreChange: () -> Unit) {
        val ticket = pictureEditor.songTicket()
        val afterChange = viewModel.uiState.value
        fun ownedPictures(state: EditMetadataUiState) = state.editingTagData?.pictures.orEmpty().filter {
            if (artist) it.type in artistPictureTypes
            else state.editingTagData?.pictureSupport == AudioPictureSupport.CoverOnly || it.type == AudioPictureType.FrontCover
        }
        val expected = ownedPictures(afterChange)
        fieldUndo.record(
            key = if (artist) "artist_pictures" else "picture",
            isCurrent = {
                val current = viewModel.uiState.value
                pictureEditor.isCurrent(ticket) && ownedPictures(current) == expected &&
                    (artist || current.coverUri == afterChange.coverUri)
            },
            restore = restoreChange,
        )
    }

    fun <T> revertField(
        fieldCode: String,
        currentValue: T,
        originalValue: T,
        valueOf: (AudioTagData?) -> T,
        applyValue: AudioTagData.(T) -> AudioTagData
    ) {
        viewModel.updateTag { applyValue(originalValue) }
        fieldUndo.record(
            key = fieldCode,
            isCurrent = { valueOf(viewModel.uiState.value.editingTagData) == originalValue },
            restore = { viewModel.updateTag { applyValue(currentValue) } },
        )
    }

    fun revertSimpleTextField(
        definition: EditFieldDefinition,
        field: SimpleTextField,
        original: AudioTagData?,
        edited: AudioTagData?,
    ) {
        revertField(
            fieldCode = definition.code,
            currentValue = edited?.let(field.valueOf),
            originalValue = original?.let(field.valueOf),
            valueOf = { it?.let(field.valueOf) },
        ) { value -> field.write(this, value) }
    }

    val imeVisible = WindowInsets.isImeVisible
    val isFloatingToolbarVisible = !imeVisible

    val pictureSlots = buildList {
        add(
            PicturePagerItem(
                label = stringResource(R.string.label_cover),
                editLabel = stringResource(R.string.edit_cover),
                source = uiState.coverUri,
                isModified = uiState.coverUri != uiState.originalCover,
                onCancelUndoClick = fieldUndo.restoreAction("picture"),
                onClick = { showCoverOptionsSheet = true },
                onRevertClick = {
                    val previousCoverUri = uiState.coverUri
                    val previousPicture = uiState.picture
                    val previousPictures = editingTagData?.pictures.orEmpty()
                    val previousPicUrl = editingTagData?.picUrl
                    pictureEditor.revertCover()
                    recordPictureUndo(artist = false) {
                        pictureEditor.restoreCoverSnapshot(
                            coverUri = previousCoverUri,
                            picture = previousPicture,
                            pictures = previousPictures,
                            picUrl = previousPicUrl
                        )
                    }
                }
            )
        )

        if (originalTagData?.supportsTypedPictures == true) {
            // 一位艺术家一个海报位：先放标签里的内嵌海报，没有的再去外置海报文件夹按文件名找
            artistPages.forEach { page ->
                val entry = page.entry
                add(
                    PicturePagerItem(
                        label = entry?.displayName(stringResource(R.string.artist_image_untagged))
                            ?: page.artistName.ifBlank { stringResource(R.string.label_artist) },
                        editLabel = stringResource(R.string.edit_artist_image),
                        source = when {
                            entry != null -> entry.picture.data
                            page.showExternalPoster -> artistPosterFileRequest(page.artistName)
                            else -> null
                        },
                        isModified = entry?.let {
                            isArtistPictureModified(it.picture, originalArtistPictures)
                        } ?: !page.showExternalPoster,
                        onCancelUndoClick = fieldUndo.restoreAction("artist_pictures"),
                        isUnmatched = entry?.isUnmatched == true,
                        sourceLabel = if (entry != null) {
                            stringResource(R.string.label_image_source_embedded)
                        } else if (page.showExternalPoster) {
                            stringResource(R.string.label_image_source_external)
                        } else {
                            null
                        },
                        onClick = { artistPosterMenu.open(entry, page.artistName) },
                        onRevertClick = {
                            val previousPictures = editingTagData?.pictures.orEmpty()
                            pictureEditor.revertArtistImages()
                            recordPictureUndo(artist = true) {
                                pictureEditor.restoreArtistImageSnapshot(previousPictures)
                            }
                        }
                    )
                )
            }
        }
    }
    // 封面区轮播：第 0 页是封面，其后每页对应一位艺术家的海报位
    val coverPagerState = rememberPagerState(pageCount = { pictureSlots.size })
    val currentArtistPage = artistPages.getOrNull(coverPagerState.currentPage - 1)
    val posterReader: ArtistPosterReader = org.koin.compose.koinInject()
    val picturePages = rememberPicturePages(
        pictureSlots,
        setOf(coverPagerState.currentPage, coverPagerState.settledPage, coverPagerState.targetPage),
    ) { request -> posterReader.resolve(request, strict = true) as? ResolvedArtistPoster.File }
    val externalPoster = picturePages.getOrNull(coverPagerState.currentPage)?.source as? ResolvedArtistPoster.File
    val posterFileEditor: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel = koinViewModel()
    val posterFileEditState by posterFileEditor.state.collectAsState()
    var pendingPosterFileDelete by remember { mutableStateOf<ResolvedArtistPoster.File?>(null) }

    // 各种 Launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val ticket = pictureRequests.coverPicker
        pictureRequests.coverPicker = null
        if (uri != null && ticket != null && pictureEditor.isCurrent(ticket)) pictureEditor.updateCover(context, uri)
    }

    fun showPosterMessage(message: UiMessage) {
        val text = message.asString(context) ?: return
        val saved = (message as? UiMessage.StringResource)?.resId == R.string.msg_artist_poster_saved_to_folder
        if (saved) messages.show(TopMessage(text, MessageKind.Success, durationMillis = 4500L))
        else messages.show(text, MessageKind.Error)
    }

    com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterPickerHost(
        show = addPosterArtistName != null,
        artistName = addPosterArtistName.orEmpty(),
        posterSettings = artistPosterSource,
        onDismissRequest = { addPosterArtistName = null },
        embedSummary = stringResource(R.string.artist_poster_embed_current_song_summary),
        enabled = !uiState.isSaving && !uiState.isSavingArtistPoster,
        onSetPosterFolder = { uri, onAdded ->
            if (pictureRequests.artistPicker?.let(pictureEditor::isCurrent) == true) {
                pictureEditor.setArtistPosterFolder(uri, onAdded, ::showPosterMessage)
            }
        },
        onImagePicked = { artistName, target, uri ->
            val ticket = pictureRequests.artistPicker
            pictureRequests.artistPicker = null
            if (ticket != null && pictureEditor.isCurrent(ticket)) {
                when (target) {
                    com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterTarget.EmbedIntoSongs ->
                        pictureEditor.setArtistImage(context, uri, artistName)
                    com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterTarget.SaveToFolder ->
                        pictureEditor.saveArtistImageToFolder(context, uri, artistName, ::showPosterMessage)
                }
            }
        },
    )

    fun preparePictureCrop(source: Any, request: CropRequest) {
        val preparation = Any()
        cropPreparation = preparation
        cropTicket = null
        showCropSheet = false
        val ticket = when (request) {
            CropRequest.Cover -> pictureEditor.beginCoverEdit()
            is CropRequest.ArtistImage -> pictureEditor.beginArtistEdit(
                artistPictureEntries.firstOrNull { it.picture === request.target }?.ownerName ?: request.target.description)
            is CropRequest.ExternalArtistImage -> pictureEditor.songTicket()
        }
        scope.launch {
            val bitmap = pictureEditor.readBitmap(context, source)
            if (cropPreparation !== preparation || !pictureEditor.isCurrent(ticket)) return@launch
            if (bitmap != null) {
                cropTicket = ticket
                cropRequest = request
                bitmapToCrop = bitmap
                showCropSheet = true
            } else {
                val error = if (request is CropRequest.Cover) R.string.msg_read_cover_failed else R.string.msg_read_artist_image_failed
                messages.show(context.getString(error), MessageKind.Error)
            }
        }
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onWritePermissionResult(result.resultCode == Activity.RESULT_OK)
        if (result.resultCode != Activity.RESULT_OK) {
            messages.show(context.getString(R.string.permission_denied_cannot_save), MessageKind.Error)
        }
    }

    // 导入歌词文件选择器
    val lyricsFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importLyrics(context, it) }
    }

    // 导出歌词文件选择器
    val exportLyricsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri -> uri?.let { viewModel.exportLyrics(context, it) } }

    // 导出封面文件选择器
    val exportCoverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val snapshot = pictureRequests.coverExport
        pictureRequests.coverExport = null
        if (uri != null && snapshot != null && pictureEditor.isCurrent(snapshot.ticket)) {
            pictureEditor.exportCover(context, uri, snapshot)
        }
    }

    ExportDestinationBottomSheet(
        show = showLyricsExportDestinationSheet,
        onDismissRequest = { showLyricsExportDestinationSheet = false },
        onConfirm = { destination ->
            showLyricsExportDestinationSheet = false
            when (destination) {
                ExportDestination.SELECTED_DIRECTORY -> {
                    viewModel.getLyricsFileName()?.let(exportLyricsLauncher::launch)
                }

                ExportDestination.AUDIO_DIRECTORY -> {
                    if (uiState.fileName == null) messages.show(context.getString(R.string.audio_name_unavailable), MessageKind.Error)
                    else viewModel.exportLyricsToAudioDirectory(context)
                }
            }
        }
    )

    ExportDestinationBottomSheet(
        show = showCoverExportDestinationSheet,
        onDismissRequest = { showCoverExportDestinationSheet = false },
        onConfirm = { destination ->
            showCoverExportDestinationSheet = false
            when (destination) {
                ExportDestination.SELECTED_DIRECTORY -> {
                    pictureEditor.captureExport()?.let { snapshot ->
                        pictureRequests.coverExport = snapshot
                        exportCoverLauncher.launch(snapshot.fileName)
                    }
                }

                ExportDestination.AUDIO_DIRECTORY -> {
                    if (uiState.fileName == null) messages.show(context.getString(R.string.audio_name_unavailable), MessageKind.Error)
                    else pictureEditor.exportCoverToAudioDirectory(context)
                }
            }
        }
    )

    // 事件监听
    val searchResult = navigator.editorResult
    LaunchedEffect(searchResult, uiState.songInfo?.uriString) {
        if (uiState.songInfo?.uriString != songFileUri) return@LaunchedEffect
        when (searchResult) {
            null -> return@LaunchedEffect
            is EditorResult.Metadata -> viewModel.updateMetadataFromSearchResult(searchResult.value)
            is EditorResult.Cover -> pictureEditor.applyCoverSearchResult(searchResult.url)
        }
        navigator.consumeEditorResult()
    }
    LaunchedEffect(uiState.permissionIntentSender) {
        uiState.permissionIntentSender?.let { intentSender ->
            intentSenderLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            viewModel.consumePermissionRequest()
        }
    }

    LaunchedEffect(songFileUri) { viewModel.readMetadata(songFileUri) }

    MetadataSaveEffect(songFileUri, externalEditRequestId, uiState.saveSuccess, uiState.saveFailureMessage) { success ->
        viewModel.clearSaveStatus()
        if (success) closeEditor(saved = true)
    }

    LaunchedEffect(uiState.exportLyricsResult) {
        uiState.exportLyricsResult?.let { success ->
            val msg =
                if (success) R.string.msg_export_lyrics_success else R.string.msg_export_lyrics_failed
            messages.show(context.getString(msg), if (success) MessageKind.Success else MessageKind.Error)
            viewModel.clearExportLyricsStatus()
        }
    }

    LaunchedEffect(uiState.exportCoverResult) {
        uiState.exportCoverResult?.let { success ->
            val message = context.getString(
                if (success) R.string.msg_picture_saved else R.string.msg_picture_save_failed,
                context.getString(R.string.label_cover)
            )
            messages.show(message, if (success) MessageKind.Success else MessageKind.Error)
            pictureEditor.clearExportCoverStatus()
        }
    }

    LaunchedEffect(uiState.exportArtistImageResult) {
        uiState.exportArtistImageResult?.let { success ->
            val message = context.getString(
                if (success) R.string.msg_picture_saved else R.string.msg_picture_save_failed,
                context.getString(R.string.label_artist_image)
            )
            messages.show(message, if (success) MessageKind.Success else MessageKind.Error)
            pictureEditor.clearExportArtistImageStatus()
        }
    }

    LaunchedEffect(uiState.annotationMessage) {
        uiState.annotationMessage?.let { id ->
            val kind = when (id) {
                R.string.annotation_generated -> MessageKind.Success
                R.string.annotation_failed -> MessageKind.Error
                else -> MessageKind.Info
            }
            messages.show(context.getString(id), kind)
            viewModel.clearAnnotationMessage()
        }
    }

    LaunchedEffect(uiState.importLyricsResult) {
        uiState.importLyricsResult?.let { success ->
            val msg =
                if (success) R.string.msg_import_lyrics_success else R.string.msg_import_lyrics_failed
            messages.show(context.getString(msg), if (success) MessageKind.Success else MessageKind.Error)
            viewModel.clearImportLyricsStatus()
        }
    }

    LaunchedEffect(uiState.replayGainScanMessage) {
        uiState.replayGainScanMessage?.let { message ->
            message.asString(context)?.let { text ->
                when ((message as? UiMessage.StringResource)?.resId) {
                    R.string.replay_gain_calculate_success -> messages.show(text, MessageKind.Success)
                    R.string.replay_gain_calculate_cancelled -> messages.show(text)
                    else -> messages.show(diagnosticMessage(text))
                }
            }
            viewModel.clearReplayGainScanMessage()
        }
    }

    LaunchedEffect(uiState.sameAlbumCoverMessage) {
        uiState.sameAlbumCoverMessage?.let { message ->
            message.asString(context)?.let { text ->
                when ((message as? UiMessage.StringResource)?.resId) {
                    R.string.msg_same_album_cover_applied -> messages.show(text, MessageKind.Success)
                    R.string.msg_no_same_album_cover_found -> messages.hint(text)
                    else -> messages.show(text, MessageKind.Error)
                }
            }
            pictureEditor.clearSameAlbumCoverMessage()
        }
    }

    // 首次修改后可能在下一帧重组前就收到返回，始终从最新草稿判断。
    BackHandler(onBack = ::requestExit)

    BackHandler(enabled = isFabMenuExpanded || isSearchFabMenuExpanded) {
        if (isSearchFabMenuExpanded) {
            isSearchFabMenuExpanded = false
        } else {
            isFabMenuExpanded = false
        }
    }

    if (uiState.editingTagData == null) {
        if (uiState.readFailed) {
            IllustratedEmptyState(
                illustration = { LoadErrorIllustration(it) },
                title = stringResource(R.string.load_failed),
                modifier = Modifier.fillMaxSize(),
                actionText = stringResource(R.string.refresh),
                icon = LucideIcons.RefreshCw,
                onAction = { viewModel.readMetadata(songFileUri) }
            )
        } else {
            EditMetadataPage(uiState = uiState)
        }
        return
    }

    val searchSourceProvider: SearchSourceProvider = koinInject()
    val searchTypes by remember(searchSourceProvider) {
        searchSourceProvider.observeAvailableTypes()
    }.collectAsState(initial = emptySet())
    val editorFields by viewModel.editorFields.collectAsState()
    val fieldBlocks = remember(editorFields.visible) { editorFields.visible.toEditFieldBlocks() }
    YesNoDialog(
        show = showDiscardDialog,
        title = stringResource(R.string.edit_unsaved_changes_title),
        cancelText = stringResource(R.string.edit_discard_changes),
        confirmText = stringResource(R.string.edit_keep_editing),
        onDismissRequest = { showDiscardDialog = false },
        onCancel = {
            showDiscardDialog = false
            closeEditor(saved = false)
        },
        onConfirm = {},
    )
    YesNoDialog(
        show = pendingDeleteCustomTag != null,
        title = stringResource(R.string.custom_tag_delete_title),
        summary = stringResource(R.string.custom_tag_delete_message, pendingDeleteCustomTag.orEmpty()),
        confirmText = stringResource(R.string.common_delete),
        onDismissRequest = { pendingDeleteCustomTag = null },
        onConfirm = { pendingDeleteCustomTag?.let(viewModel::removeCustomTag); pendingDeleteCustomTag = null },
    )

    val fieldsState = EditMetadataFieldsState(
        collapsedFields = editorFields.collapsed,
        uiState = uiState,
        editingTagData = editingTagData,
        originalTagData = originalTagData,
        fieldBlocks = fieldBlocks,
        picturePages = picturePages,
        coverPagerState = coverPagerState,
        fieldUndo = fieldUndo,
    )
    val fieldsActions = EditMetadataFieldsActions(
        onUpdateTag = viewModel::updateTag,
        onCustomValueChange = viewModel::updateCustomFieldValue,
        onFieldExpandedChange = viewModel::setFieldExpanded,
        onCustomRemove = { pendingDeleteCustomTag = it },
        onCustomRevert = { key, previousField, fieldCode ->
            viewModel.revertCustomField(key)
            val expected = viewModel.uiState.value.editingTagData?.customFields.orEmpty()
                .firstOrNull { it.key.equals(key, ignoreCase = true) }
            fieldUndo.record(
                key = fieldCode,
                isCurrent = {
                    viewModel.uiState.value.editingTagData?.customFields.orEmpty()
                        .firstOrNull { it.key.equals(key, ignoreCase = true) } == expected
                },
                restore = {
                    if (previousField != null) viewModel.updateCustomFieldValue(key, previousField.value)
                    else viewModel.removeCustomFieldValue(key)
                },
            )
        },
        onRatingChange = { value -> viewModel.updateTag { copy(rating = value) } },
        onLyricsRevert = {
            revertField(
                fieldCode = "lyrics",
                currentValue = editingTagData?.lyrics ?: "",
                originalValue = originalTagData?.lyrics ?: "",
                valueOf = { it?.lyrics ?: "" },
            ) { copy(lyrics = it) }
        },
        onTrackRevert = {
            revertField(
                fieldCode = "track_number",
                currentValue = editingTagData?.trackNumber ?: "",
                originalValue = originalTagData?.trackNumber ?: "",
                valueOf = { it?.trackNumber ?: "" },
            ) { copy(trackNumber = it) }
        },
        onDiscRevert = {
            revertField(
                fieldCode = "disc_number",
                currentValue = editingTagData?.discNumber,
                originalValue = originalTagData?.discNumber,
                valueOf = { it?.discNumber },
            ) { copy(discNumber = it) }
        },
        onSimpleRevert = { definition, field ->
            revertSimpleTextField(definition, field, originalTagData, editingTagData)
        },
        onShowLyricsOptions = { showLyricsActionBottomSheet = true },
    )
    val fields: LazyListScope.(@Composable () -> Unit) -> Unit = { replayGainHeader ->
        editMetadataFieldItems(fieldsState, fieldsActions, replayGainHeader)
    }
    val title = uiState.songInfo?.tagData?.title?.takeIf { it.isNotBlank() }
        ?: uiState.songInfo?.tagData?.fileName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.edit_metadata_default_title)
    val fabMenuItemCount = remember(editingTagData) {
        var count = 3 // 固定项：添加自定义标签、播放、字段显示设置
        if (editingTagData != null) count += 3 // 歌词操作、封面操作、艺术家图片操作
        count
    }

    val fabStyle = ExpandableFabMenuStyle.default()
    val actionsFabBottomOffset = 48.dp
    val searchFabBottomOffset = actionsFabBottomOffset + fabStyle.mainFabSize + 12.dp
    val searchMenuItemCount = searchTypes.size
    // Keep FAB clearance stable across IME changes so the list's scroll range does not jump.
    // System insets are added by each page scaffold.
    val highestFabOffset = if (searchMenuItemCount > 0) searchFabBottomOffset else actionsFabBottomOffset
    val fabBottomPadding = highestFabOffset +
        ExpandableFabMenuPosition.BottomEnd.edgePadding.calculateBottomPadding() + fabStyle.mainFabSize + 16.dp
    val searchFab: @Composable BoxScope.() -> Unit = {
    if (searchMenuItemCount > 0) {
        ExpandableFabMenu(
            modifier = Modifier.padding(bottom = searchFabBottomOffset),
            visible = isFloatingToolbarVisible,
            expanded = isSearchFabMenuExpanded,
            enabled = true,
            itemCount = searchMenuItemCount,
            style = fabStyle.copy(mainIcon = LucideIcons.Search),
            onExpandedChange = { expanded ->
                if (expanded) isFabMenuExpanded = false
                isSearchFabMenuExpanded = expanded
            }
        ) {
            if (PluginSourceType.METADATA in searchTypes) {
                FabMenuItem(
                    label = stringResource(R.string.action_main_search),
                    icon = LucideIcons.Search,
                    iconTint = FabIconColors.indigo,
                    onClick = {
                        isSearchFabMenuExpanded = false
                        val keyword = if (!editingTagData?.title.isNullOrEmpty()) {
                            if (editingTagData.artist.isNullOrEmpty()) editingTagData.title!!
                            else "${editingTagData.title} ${editingTagData.artist}"
                        } else {
                            uiState.songInfo?.tagData?.fileName?.substringBeforeLast(".") ?: ""
                        }
                        navigator.navigate(
                            SearchResultsDestination(keyword, songLanguage = editingTagData?.language),
                            searchSong = previewSong(),
                        )
                    }
                )
            }
            if (PluginSourceType.LYRICS in searchTypes) {
                FabMenuItem(
                    label = stringResource(R.string.action_search_lyrics),
                    icon = LucideIcons.Captions,
                    iconTint = FabIconColors.cyan,
                    onClick = {
                        isSearchFabMenuExpanded = false
                        searchLyrics()
                    }
                )
            }
            if (PluginSourceType.COVER in searchTypes) {
                FabMenuItem(
                    label = stringResource(R.string.action_search_cover),
                    icon = LucideIcons.ImageSearch,
                    iconTint = FabIconColors.emerald,
                    onClick = {
                        isSearchFabMenuExpanded = false
                        val keyword = if (!editingTagData?.title.isNullOrEmpty()) {
                            if (editingTagData.artist.isNullOrEmpty()) editingTagData.title!!
                            else "${editingTagData.title} ${editingTagData.artist}"
                        } else {
                            uiState.songInfo?.tagData?.fileName?.substringBeforeLast(".") ?: ""
                        }
                        pictureRequests.coverSearch = pictureEditor.beginCoverEdit()
                        navigator.navigate(SearchCoverDestination(keyword))
                    }
                )
            }
        }
    }
    }
    val fab: @Composable BoxScope.() -> Unit = {
    ExpandableFabMenu(
        modifier = Modifier
            .padding(bottom = actionsFabBottomOffset),
        style = fabStyle,
        visible = isFloatingToolbarVisible,
        expanded = isFabMenuExpanded,
        enabled = true,
        itemCount = fabMenuItemCount,
        onExpandedChange = { expanded ->
            if (expanded) isSearchFabMenuExpanded = false
            isFabMenuExpanded = expanded
        }
    ) {
        FabMenuItem(
            label = stringResource(R.string.action_add_custom_tag),
            icon = LucideIcons.Plus,
            iconTint = FabIconColors.blue,
            onClick = {
                isFabMenuExpanded = false
                showAddCustomTagDialog = true
            }
        )

        if (editingTagData != null) {
            FabMenuItem(
                label = stringResource(R.string.action_lyrics_options),
                icon = LucideIcons.Captions,
                iconTint = FabIconColors.violet,
                onClick = {
                    isFabMenuExpanded = false
                    showLyricsActionBottomSheet = true
                }
            )
        }

        if (editingTagData != null) {
            FabMenuItem(
                label = stringResource(R.string.label_cover_options),
                icon = LucideIcons.Image,
                iconTint = FabIconColors.emerald,
                onClick = {
                    isFabMenuExpanded = false
                    showCoverOptionsSheet = true
                }
            )
            FabMenuItem(
                label = stringResource(R.string.label_artist_image_options),
                icon = LucideIcons.Users,
                iconTint = FabIconColors.rose,
                onClick = {
                    isFabMenuExpanded = false
                    // 通用入口沿用当前海报位；在封面页时由用户选择目标。
                    artistPosterMenu.open()
                }
            )
        }

        FabMenuItem(
            label = stringResource(R.string.menu_play_music),
            icon = LucideIcons.Play,
            iconTint = FabIconColors.amber,
            onClick = {
                isFabMenuExpanded = false
                playMusic(previewSong().copy(
                    draftLyrics = editingTagData?.lyrics.orEmpty(),
                    audition = viewModel.lyricsAudition(fromSheet = false),
                ))
            }
        )

        FabMenuItem(
            label = stringResource(R.string.edit_field_settings_title),
            icon = LucideIcons.Settings,
            iconTint = FabIconColors.cyan,
            onClick = {
                isFabMenuExpanded = false
                navigator.navigate(EditFieldSettingsDestination())
            }
        )
    }
}
    EditMetadataPage(
        uiState = uiState,
        title = title,
        fabBottomPadding = fabBottomPadding,
        onBack = ::requestExit,
        onFileInfo = { fileInfo = viewModel.fileInfo() },
        onSave = viewModel::saveMetadata,
        fields = fields,
        onCalculateReplayGain = viewModel::calculateReplayGain,
        onCancelReplayGain = viewModel::cancelScan,
        searchFab = searchFab,
        fab = fab,
    )
    fileInfo?.let { info ->
        val fileAccess: AudioFileAccess = koinInject()
        LaunchedEffect(songFileUri) {
            val refreshed = fileAccess.readFileInfo(songFileUri, info)
            // 关闭后、下一帧取消查询前，旧结果仍可能返回。
            if (fileInfo === info) fileInfo = refreshed
        }
    }
    rememberSheetValue(fileInfo != null, fileInfo)?.let { info ->
        SongDetailBottomSheet(
            show = fileInfo != null,
            file = info,
            onDismissRequest = { fileInfo = null },
        )
    }
    // 歌词操作
    LyricsActionSheet(
        show = showLyricsActionBottomSheet,
        onDismissRequest = { showLyricsActionBottomSheet = false },
        hasLyricsSearchSources = PluginSourceType.LYRICS in searchTypes,
        onSearchLyrics = {
            showLyricsActionBottomSheet = false
            searchLyrics()
        },
        onImportLyrics = {
            showLyricsActionBottomSheet = false
            lyricsFileLauncher.launch(arrayOf("*/*"))
        },
        hasLyrics = editingTagData?.lyrics != null,
        onExportLyrics = {
            showLyricsActionBottomSheet = false
            showLyricsExportDestinationSheet = true
        },
        onConvertSimplifiedToTraditional = {
            showLyricsActionBottomSheet = false
            viewModel.convertLyrics(ConversionMode.SIMPLIFIED_TO_TRADITIONAL)
        },
        onConvertTraditionalToSimplified = {
            showLyricsActionBottomSheet = false
            viewModel.convertLyrics(ConversionMode.TRADITIONAL_TO_SIMPLIFIED)
        },
        onAdjustOffset = if (editorFields.canEditLyrics && uiState.canAdjustLyrics) ({
            showLyricsActionBottomSheet = false
            viewModel.offsetEditor = viewModel.lyricsAudition(fromSheet = true)
        }) else null,
        onConvertFormat = {
            showLyricsActionBottomSheet = false
            lyricsOperation = LyricsOperation.CONVERT
            showLyricsProcessingSheet = true
        },
        onOrganizeLyrics = { operation ->
            showLyricsActionBottomSheet = false
            lyricsOperation = operation
            showLyricsProcessingSheet = true
        },
        onViewPlainLyrics = {
            showLyricsActionBottomSheet = false
            showPlainLyricsSheet = true
        },
    )
    LyricsPreviewSheet(
        show = showPlainLyricsSheet,
        raw = editingTagData?.lyrics.orEmpty(),
        onDismissRequest = { showPlainLyricsSheet = false },
        onCopyLyrics = { text ->
            showPlainLyricsSheet = false
            scope.launch {
                clipboardManager.setClipEntry(ClipEntry(ClipData.newPlainText("copy plain lyrics", text)))
            }
        }
    )
    // 封面操作
    CoverOptionsSheet(
        show = showCoverOptionsSheet,
        onDismissRequest = { showCoverOptionsSheet = false },
        hasCoverSearchSources = PluginSourceType.COVER in searchTypes,
        onSearchCover = {
            val keyword = if (!editingTagData?.title.isNullOrEmpty()) {
                if (editingTagData.artist.isNullOrEmpty()) editingTagData.title!!
                else "${editingTagData.title} ${editingTagData.artist}"
            } else {
                uiState.songInfo?.tagData?.fileName?.substringBeforeLast(".") ?: ""
            }
            showCoverOptionsSheet = false
            pictureRequests.coverSearch = pictureEditor.beginCoverEdit()
            navigator.navigate(SearchCoverDestination(keyword))
        },
        onChangeCover = {
            showCoverOptionsSheet = false
            pictureRequests.coverPicker = pictureEditor.beginCoverEdit()
            photoPickerLauncher.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        },
        onSelectSameAlbumCover = {
            showCoverOptionsSheet = false
            pictureEditor.loadSameAlbumCovers()
        },
        onRemoveCover = {
            showCoverOptionsSheet = false
            pictureEditor.removeFrontCover()
        },
        canExportOrCropCover = uiState.coverUri != null || uiState.originalCover != null,
        onExportCover = {
            showCoverOptionsSheet = false
            showCoverExportDestinationSheet = true
        },
        onCropCover = {
            showCoverOptionsSheet = false
            val sourceData = uiState.coverUri ?: uiState.originalCover

            if (sourceData != null) preparePictureCrop(sourceData, CropRequest.Cover)
        }
    )

    /** 重新绑定：目标艺术家已有海报时，等用户选「交换归属」还是「直接替换」。 */
    var pendingRebind by remember { mutableStateOf<PendingRebind?>(null) }

    /** 改挂归属，给一次反悔机会。 */
    fun applyRebind(target: AudioPicture, artistName: String, swap: Boolean = false) {
        val previousPictures = editingTagData?.pictures.orEmpty()
        if (swap) {
            pictureEditor.swapArtistImages(target, artistName)
        } else {
            pictureEditor.reassignArtistImages(target, artistName)
        }
        recordPictureUndo(artist = true) {
            pictureEditor.restoreArtistImageSnapshot(previousPictures)
        }
    }

    // 艺术家海报的操作菜单与选择面板
    ArtistPosterMenu(
        state = artistPosterMenu,
        artists = artistNames,
        entries = artistPictureEntries,
        currentEntry = currentArtistPage?.entry,
        currentPageIsArtistSlot = currentArtistPage != null,
        currentArtistName = currentArtistPage?.artistName,
        onSetPoster = {
            pictureRequests.artistPicker = pictureEditor.beginArtistEdit(it)
            addPosterArtistName = it
        },
        onRemove = { pictureEditor.removeArtistImage(it) },
        onExport = { pictureEditor.exportArtistImage(context, it) },
        onCrop = { preparePictureCrop(it.data, CropRequest.ArtistImage(it)) },
        externalPoster = externalPoster,
        externalActionsEnabled = !posterFileEditState.isRunning && !uiState.isSavingArtistPoster,
        onCropExternal = { preparePictureCrop(it.bytes, CropRequest.ExternalArtistImage(it)) },
        onExportExternal = { pictureEditor.exportArtistImage(context, it.bytes) },
        onDeleteExternal = { pendingPosterFileDelete = it },
        onReassign = { target, artistName ->
            val ownerKey = ArtistPosterGrouping.ownerKeyOf(artistName)
            val occupied = artistPictureEntries.any {
                it.picture !== target && it.artist != null && it.ownerKey == ownerKey
            }
            if (occupied) {
                // 目标艺术家已有海报：让用户决定是交换归属还是直接替换掉它
                pendingRebind = PendingRebind(target, artistName)
            } else {
                applyRebind(target, artistName)
            }
        },
        onMissingArtist = {
            messages.hint(context.getString(R.string.msg_artist_field_empty_for_poster))
        },
    )
    YesNoDialog(
        show = pendingPosterFileDelete != null,
        title = stringResource(R.string.dialog_delete_file_title),
        summary = stringResource(R.string.dialog_delete_file_content, pendingPosterFileDelete?.name.orEmpty()),
        onDismissRequest = { pendingPosterFileDelete = null },
        onConfirm = { pendingPosterFileDelete?.let(posterFileEditor::deletePosterFile) },
    )
    com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterRemovalHost(
        viewModel = posterFileEditor,
        pendingIds = emptySet(),
        onDismissConfirmation = {},
    )
    // 裁剪界面
    com.lonx.lyrico.ui.components.crop.ImageCropperSheet(
        show = showCropSheet, bitmap = bitmapToCrop,
        title = stringResource(if (cropRequest is CropRequest.Cover) R.string.label_crop_cover else R.string.label_crop_artist_image),
        onCrop = { bitmap ->
            if (cropTicket?.let(pictureEditor::isCurrent) == true) {
                when (val request = cropRequest) {
                    CropRequest.Cover -> pictureEditor.updateCover(bitmap)
                    is CropRequest.ArtistImage -> pictureEditor.replaceArtistImage(bitmap, request.target)
                    is CropRequest.ExternalArtistImage -> posterFileEditor.cropPoster(request.target, bitmap)
                }
            }
        },
        onDismissRequest = { showCropSheet = false; cropPreparation = null; cropTicket = null },
        onDismissFinished = { if (!showCropSheet) { bitmapToCrop = null; cropTicket = null } }
    )
    // 偏移调整 BottomSheet
    LyricsOffsetSheet(
        editor = viewModel.offsetEditor,
        onDismiss = { viewModel.offsetEditor = null },
        onListen = { playMusic(previewSong().copy(audition = it)) },
    )
    // 目标艺术家已有海报：交换归属，还是把原来那张替换掉
    ArtistImageConflictDialog(
        pending = pendingRebind,
        onDismissRequest = { pendingRebind = null },
        onSwap = { target, artistName ->
            applyRebind(target, artistName, swap = true)
        },
        onReplace = { target, artistName ->
            applyRebind(target, artistName, swap = false)
        }
    )

    CustomTagInputDialog(
        show = showAddCustomTagDialog,
        onDismissRequest = { showAddCustomTagDialog = false },
        onConfirm = { key, value, name -> viewModel.addCustomFieldAndShow(key, value, name) },
    )
    LyricsProcessingSheet(
        show = showLyricsProcessingSheet,
        raw = editingTagData?.lyrics.orEmpty(),
        operation = lyricsOperation,
        annotation = rememberAnnotationDraft(
            active = showLyricsProcessingSheet && lyricsOperation == LyricsOperation.ANNOTATE,
            raw = editingTagData?.lyrics.orEmpty(),
            songLanguage = editingTagData?.language,
        ),
        onDismiss = { showLyricsProcessingSheet = false },
        onConfirm = { options ->
            viewModel.processLyrics(options)
            showLyricsProcessingSheet = false
        }
    )
}

@Composable
internal fun MetadataSaveEffect(
    songFileUri: String,
    externalEditRequestId: Long?,
    saveSuccess: Boolean?,
    failureMessage: UiMessage?,
    onResult: (Boolean) -> Unit,
) {
    val messages = LocalTopMessages.current
    val failure = remember(messages, songFileUri, externalEditRequestId) {
        mutableStateOf<TopMessageHandle?>(null)
    }
    DisposableEffect(failure) {
        onDispose { failure.value?.dismiss() }
    }
    val reason = if (saveSuccess == false) {
        stringResource(
            R.string.msg_save_failed_with_reason,
            failureMessage?.asString() ?: stringResource(R.string.unknown_error_simple),
        )
    } else null
    LaunchedEffect(failure, saveSuccess, reason) {
        if (saveSuccess == null) return@LaunchedEffect
        if (reason == null) {
            failure.value?.dismiss()
        } else {
            val message = diagnosticMessage(reason, durationMillis = null)
            if (failure.value?.update(message) != true) {
                failure.value = messages.show(message) { failure.value = null }
            }
        }
        onResult(saveSuccess)
    }
}

@Composable
private fun EditMetadataPage(
    uiState: EditMetadataUiState,
    title: String = "",
    fabBottomPadding: Dp = 0.dp,
    onBack: () -> Unit = {},
    onFileInfo: () -> Unit = {},
    onSave: () -> Unit = {},
    fields: LazyListScope.(@Composable () -> Unit) -> Unit = {},
    onCalculateReplayGain: () -> Unit = {},
    onCancelReplayGain: () -> Unit = {},
    searchFab: @Composable BoxScope.() -> Unit = {},
    fab: @Composable BoxScope.() -> Unit = {},
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> EditMetadataPageSalt(
            title, uiState, fabBottomPadding, onBack, onFileInfo, onSave, fields,
            onCalculateReplayGain, onCancelReplayGain, searchFab, fab,
        )
        UiEngine.MIUIX -> EditMetadataPageMiuix(
            title, uiState, fabBottomPadding, onBack, onFileInfo, onSave, fields,
            onCalculateReplayGain, onCancelReplayGain, searchFab, fab,
        )
    }
}
