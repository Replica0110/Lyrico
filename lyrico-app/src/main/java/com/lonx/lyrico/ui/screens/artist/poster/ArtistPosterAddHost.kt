package com.lonx.lyrico.ui.screens.artist.poster

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Parcelable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.settings.ArtistPosterSettings
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.poster.ArtistPosterDestinationPreferences
import com.lonx.lyrico.ui.screens.artist.ArtistDetailViewModel
import com.lonx.lyrico.ui.screens.artist.ArtistPosterEmbedUiState
import kotlinx.parcelize.Parcelize


/** Shared local image picker, destination, permission retry and write progress. */
@Composable
fun ArtistPosterAddHost(
    viewModel: ArtistDetailViewModel,
    artist: ArtistEntity?,
    show: Boolean,
    onDismissRequest: () -> Unit,
    enabled: Boolean = true
) {
    val messages = LocalTopMessages.current
    val posterSettings by viewModel.artistPosterSettings.collectAsStateWithLifecycle()
    val artistPosterState by viewModel.artistPosterEmbedState.collectAsStateWithLifecycle()

    val message = stringResource(R.string.permission_denied_cannot_save)
    val artistPosterPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.retryArtistPosterWrite()
        } else {
            viewModel.clearArtistPosterStatus()
            messages.hint(message, LucideIcons.KeyRound, durationMillis = 5000L)
        }
    }

    fun requestPermission() {
        val sender = artistPosterState.permissionIntentSender ?: return
        artistPosterPermissionLauncher.launch(IntentSenderRequest.Builder(sender).build())
        viewModel.consumeArtistPosterPermissionRequest()
    }
    LaunchedEffect(artistPosterState.permissionIntentSender) {
        requestPermission()
    }

    // 列表和详情已有艺术家统计，只有真正写入内嵌海报时才需要查询全部曲目。
    ArtistPosterPickerHost(
        show = show,
        artistName = artist?.name.orEmpty(),
        posterSettings = posterSettings,
        onDismissRequest = onDismissRequest,
        enabled = enabled && !artistPosterState.isRunning,
        canEmbed = artist != null && artist.songCount > 0,
        onSetPosterFolder = viewModel::setArtistPosterFolder,
        onImagePicked = viewModel::addArtistPoster,
    )
    ArtistPosterWriteFeedback(
        state = artistPosterState,
        onDismissRequest = viewModel::clearArtistPosterStatus,
        onCancel = viewModel::cancelArtistPosterWrite,
        onGrantPermission = ::requestPermission,
    )
}

@Composable
internal fun ArtistPosterWriteFeedback(
    state: ArtistPosterEmbedUiState,
    onDismissRequest: () -> Unit,
    onCancel: () -> Unit,
    onGrantPermission: () -> Unit,
) {
    val messages = LocalTopMessages.current
    // Preparation failures have no write task and belong to the message host.
    val hasWrite = state.total > 0
    LaunchedEffect(hasWrite, state.message) {
        if (!hasWrite && state.message != null) {
            messages.show(state.message, MessageKind.Error)
            onDismissRequest()
        }
    }
    ArtistPosterProgressSheet(
        state = state,
        show = hasWrite && state.hasContent,
        title = stringResource(R.string.label_set_artist_poster),
        onDismissRequest = onDismissRequest,
        onCancel = onCancel,
        onGrantPermission = onGrantPermission,
    )
}

internal enum class ArtistPosterTarget { EmbedIntoSongs, SaveToFolder }

@Parcelize
private data class ArtistPosterPickRequest(val artistName: String, val target: ArtistPosterTarget) : Parcelable

/** Destination choice, folder permission and image selection shared by artist and song editors. */
@Composable
internal fun ArtistPosterPickerHost(
    show: Boolean,
    artistName: String,
    posterSettings: ArtistPosterSettings?,
    onDismissRequest: () -> Unit,
    onSetPosterFolder: (Uri, () -> Unit) -> Unit,
    onImagePicked: (String, ArtistPosterTarget, Uri) -> Unit,
    enabled: Boolean = true,
    canEmbed: Boolean = true,
    embedSummary: String = stringResource(R.string.artist_poster_embed_summary),
) {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val permissionMessage = stringResource(R.string.permission_denied_cannot_save)
    var pendingRequest by rememberSaveable { mutableStateOf<ArtistPosterPickRequest?>(null) }
    val picked by rememberUpdatedState(onImagePicked)
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val request = pendingRequest
        pendingRequest = null
        if (uri != null && request != null) picked(request.artistName, request.target, uri)
    }
    fun launchImagePicker(request: ArtistPosterPickRequest) {
        pendingRequest = request
        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val request = pendingRequest
        pendingRequest = null
        if (uri != null && request != null) {
            val granted = runCatching {
                context.contentResolver.takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }.isSuccess
            if (granted) onSetPosterFolder(uri) { launchImagePicker(request) }
            else messages.hint(permissionMessage, LucideIcons.KeyRound, durationMillis = 5000L)
        }
    }
    com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet(
        show = show,
        label = stringResource(R.string.artist_poster_destination_title),
        enableNestedScroll = false,
        onDismissRequest = onDismissRequest,
    ) {
        val canPick = enabled && artistName.isNotBlank()
        ArtistPosterDestinationPreferences(
            hasPosterFolder = posterSettings?.folder != null,
            embedEnabled = canPick && canEmbed,
            saveToFolderEnabled = canPick && posterSettings != null,
            embedSummary = embedSummary,
            onEmbedToSongs = {
                val request = ArtistPosterPickRequest(artistName, ArtistPosterTarget.EmbedIntoSongs)
                onDismissRequest()
                launchImagePicker(request)
            },
            onSaveToFolder = {
                val request = ArtistPosterPickRequest(artistName, ArtistPosterTarget.SaveToFolder)
                onDismissRequest()
                if (posterSettings?.folder == null) {
                    pendingRequest = request
                    folderPicker.launch(null)
                } else launchImagePicker(request)
            },
        )
    }
}
