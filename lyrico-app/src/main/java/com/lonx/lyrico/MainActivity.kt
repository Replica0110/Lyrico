package com.lonx.lyrico

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.lonx.lyrico.App.Companion.ACTION_EDIT_TAG
import com.lonx.lyrico.data.log.AppLog
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.ThemeColor
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.ui.components.effect.MiuixBackdropContent
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.TopMessageButton
import com.lonx.lyrico.ui.components.message.TopMessageHost
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.components.update.UpdateDialog
import com.lonx.lyrico.ui.screens.library.SongListViewModel
import com.lonx.lyrico.ui.screens.playback.MusicPreviewHost
import com.lonx.lyrico.ui.theme.LyricoTheme
import com.lonx.lyrico.ui.theme.color
import com.lonx.lyrico.ui.update.UpdatePromptCoordinator
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost


internal fun requiredStartupPermissions(
    sdkInt: Int,
    isPermissionGranted: (String) -> Boolean,
): List<String> = buildList {
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU &&
        !isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)
    ) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }

    val audioPermission = if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    if (!isPermissionGranted(audioPermission)) {
        add(audioPermission)
    }
}

open class MainActivity : AppCompatActivity(), ExternalAudioEditHost {
    private var externalUri by mutableStateOf<Uri?>(null)
    private var pendingExternalUri: Uri? = null
    private var externalEditRequestId by mutableStateOf(0L)
    private val messages = TopMessageState()
    private val startupPermissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val notifications = results[Manifest.permission.POST_NOTIFICATIONS] == false
            val audio = externalAudioReadPermission()?.let { results[it] == false } == true
            if (!audio && !notifications) return@registerForActivityResult
            val title = if (audio) R.string.audio_access_denied else R.string.notification_access_denied
            messages.show(TopMessage(
                text = getString(title),
                detail = if (audio && notifications) getString(R.string.notification_access_denied) else null,
                icon = LucideIcons.KeyRound,
                durationMillis = 9000L,
                showCloseButton = true,
            ) { handle ->
                TopMessageButton(stringResource(R.string.settings_title)) {
                    handle.dismiss()
                    openAppPermissions()
                }
            })
        }

    private fun openAppPermissions() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        } catch (_: ActivityNotFoundException) {
            messages.show(getString(R.string.app_settings_unavailable), MessageKind.Error)
        } catch (_: SecurityException) {
            messages.show(getString(R.string.app_settings_unavailable), MessageKind.Error)
        }
    }

    private val externalAudioPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            val uri = pendingExternalUri
            AppLog.record(AppLogType.APP, "ExternalEdit", "External read permission result",
                "uri=$uri\ngranted=$isGranted\nrequestId=$externalEditRequestId", uri?.toString(),
                if (isGranted) AppLogLevel.INFO else AppLogLevel.WARNING)
            pendingExternalUri = null

            if (uri != null) {
                externalUri = uri
            }

            if (!isGranted) {
                messages.hint(getString(R.string.external_audio_temporary_access), LucideIcons.KeyRound, durationMillis = 5000L)
            }
        }

    private val songListViewModel: SongListViewModel by viewModel()
    private val settingsRepository: SettingsRepository by inject()
    private val libraryIndexRepository: LibraryIndexRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState?.containsKey(STATE_EXTERNAL_REQUEST_ID) == true) {
            externalEditRequestId = savedInstanceState.getLong(STATE_EXTERNAL_REQUEST_ID)
            externalUri = savedInstanceState.getString(STATE_EXTERNAL_URI)?.toUri()
            pendingExternalUri = savedInstanceState.getString(STATE_PENDING_EXTERNAL_URI)?.toUri()
        } else {
            handleIntent(intent)
        }
        if (externalUri == null) {
            songListViewModel.checkForUpdate()
        }
        requestStartupPermissionsIfNeeded()
        lifecycleScope.launch {
            libraryIndexRepository.ensureIndexesCurrent()
        }

        setContent {
            val configuration = LocalConfiguration.current
            LaunchedEffect(configuration) {
                com.lonx.lyrico.plugin.i18n.PluginLocales.update(configuration)
            }
            val uiEngine by settingsRepository.uiEngine.collectAsStateWithLifecycle(
                initialValue = null
            )
            val resolvedUiEngine = uiEngine ?: return@setContent
            val themeMode by settingsRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.AUTO
            )
            val monetEnable by settingsRepository.monetEnable.collectAsStateWithLifecycle(
                initialValue = false
            )
            val keyColor by settingsRepository.keyColor.collectAsStateWithLifecycle(
                initialValue = ThemeColor.DEFAULT
            )
            val darkMode = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.AUTO -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
            }

            DisposableEffect(darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { darkMode },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { darkMode },
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced =
                        false // Xiaomi moment, this code must be here
                }

                onDispose {}
            }
            val updatePromptCoordinator: UpdatePromptCoordinator = koinInject()
            val updateState by updatePromptCoordinator.state.collectAsState()
            val context = this

            LyricoTheme(
                uiEngine = resolvedUiEngine,
                colorMode = themeMode,
                monetEnabled = monetEnable,
                keyColor = keyColor.color
            ) {
                LaunchedEffect(Unit) {
                    updatePromptCoordinator.effect.collect { effect ->
                        val message = context.getString(
                            effect.messageRes,
                            *effect.formatArgs.toTypedArray()
                        )
                        when (effect.messageRes) {
                            R.string.update_already_latest -> messages.show(message, MessageKind.Success)
                            R.string.update_network_error, R.string.update_timeout, R.string.update_direct_unavailable ->
                                messages.show(TopMessage(message, MessageKind.Error, durationMillis = 8000L) { handle ->
                                    TopMessageButton(stringResource(R.string.action_retry)) {
                                        handle.dismiss()
                                        updatePromptCoordinator.checkForUpdate()
                                    }
                                })
                            else -> messages.show(message, MessageKind.Error)
                        }
                    }
                }

                TopMessageHost(messages) {
                    Scaffold(
                        popupHost = { MiuixPopupHost() },
                        containerColor = MiuixTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        MiuixBackdropContent {
                            MusicPreviewHost(externalEditRequestId) {
                                LyricoApp(
                                    externalUri = externalUri,
                                    externalEditRequestId = externalEditRequestId,
                                )
                            }
                        }

                        updateState.releaseInfo?.let { releaseInfo ->
                            UpdateDialog(
                                show = updateState.showUpdateDialog,
                                versionName = releaseInfo.versionName,
                                onConfirm = {
                                    openBrowser(this@MainActivity, releaseInfo.url)
                                    updatePromptCoordinator.dismissUpdateDialog()
                                },
                                onDismissRequest = {
                                    updatePromptCoordinator.dismissUpdateDialog()
                                },
                                onDismissFinished = updatePromptCoordinator::resetUpdateState,
                                releaseNote = releaseInfo.releaseNotes,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong(STATE_EXTERNAL_REQUEST_ID, externalEditRequestId)
        outState.putString(STATE_EXTERNAL_URI, externalUri?.toString())
        outState.putString(STATE_PENDING_EXTERNAL_URI, pendingExternalUri?.toString())
        super.onSaveInstanceState(outState)
    }

    override fun finishExternalAudioEdit(requestId: Long, saved: Boolean) {
        // An old editor must not finish a newer request delivered through onNewIntent.
        if (requestId != externalEditRequestId) return
        val uri = externalUri ?: return
        AppLog.record(AppLogType.METADATA, "ExternalEdit", "External edit finished",
            "uri=$uri\nrequestId=$requestId\nsaved=$saved", uri.toString(), AppLogLevel.INFO)
        if (saved) {
            setResult(RESULT_OK, Intent().setData(uri))
        } else {
            setResult(RESULT_CANCELED)
        }
        finish()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        when (intent.action) {
            Intent.ACTION_VIEW -> {
                handleExternalUri(intent.data, intent.flags)
            }

            Intent.ACTION_SEND -> {
                handleExternalUri(
                    intent.getParcelableExtra(Intent.EXTRA_STREAM),
                    intent.flags
                )
            }

            ACTION_EDIT_TAG -> {
                handleExternalUri(intent.data, intent.flags)
            }
        }
    }

    private fun handleExternalUri(uri: Uri?, intentFlags: Int) {
        if (uri == null) return

        externalEditRequestId += 1
        setResult(Activity.RESULT_CANCELED)
        pendingExternalUri = null
        externalUri = null

        val requestReadPermission = needsExternalAudioReadPermission(uri, intentFlags)
        AppLog.record(AppLogType.METADATA, "ExternalEdit", "External edit opened",
            "uri=$uri\nrequestId=$externalEditRequestId\nflags=$intentFlags\n" +
                "temporaryRead=${intentFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0}\n" +
                "temporaryWrite=${intentFlags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0}\nrequestReadPermission=$requestReadPermission",
            uri.toString(), AppLogLevel.INFO)
        if (requestReadPermission) {
            pendingExternalUri = uri
            requestExternalAudioReadPermission()
        } else {
            externalUri = uri
        }
    }

    private fun needsExternalAudioReadPermission(uri: Uri, intentFlags: Int): Boolean {
        val permission = externalAudioReadPermission() ?: return false
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            return false
        }

        val readGrant = intentFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
        if (uri.scheme == "content" && uri.authority != "media") {
            return !readGrant
        }

        return !readGrant
    }

    private fun requestExternalAudioReadPermission() {
        val permission = externalAudioReadPermission()
        if (permission == null) {
            pendingExternalUri?.let { externalUri = it }
            pendingExternalUri = null
            return
        }

        externalAudioPermissionLauncher.launch(permission)
    }

    private fun externalAudioReadPermission(): String? {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> Manifest.permission.READ_MEDIA_AUDIO
            else -> Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun requestStartupPermissionsIfNeeded() {
        val permissions = requiredStartupPermissions(Build.VERSION.SDK_INT) { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
        if (permissions.isNotEmpty()) {
            startupPermissionsLauncher.launch(permissions.toTypedArray())
        }
    }

    private fun openBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private companion object {
        const val STATE_EXTERNAL_REQUEST_ID = "external_edit_request_id"
        const val STATE_EXTERNAL_URI = "external_edit_uri"
        const val STATE_PENDING_EXTERNAL_URI = "pending_external_edit_uri"
    }
}
