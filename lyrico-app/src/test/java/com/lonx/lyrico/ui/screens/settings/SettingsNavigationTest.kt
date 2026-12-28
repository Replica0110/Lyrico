package com.lonx.lyrico.ui.screens.settings

import android.app.Application
import android.content.ContextWrapper
import android.text.format.Formatter
import androidx.compose.runtime.CompositionLocalProvider
import com.lonx.lyrico.R
import com.lonx.lyrico.data.cache.CacheCategory
import com.lonx.lyrico.data.cache.CacheDirectories
import com.lonx.lyrico.data.cache.CacheManager
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.update.UpdateRepository
import com.lonx.lyrico.di.appModule
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.navigation.AppNavigationHost
import com.lonx.lyrico.ui.navigation.AppScreen
import com.lonx.lyrico.ui.navigation.SettingsDataDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsNavigationTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun dataAndStorageOpenWithoutWaitingForPreferencesOrScanningCacheBeforeNavigation() {
        val context = RuntimeEnvironment.getApplication()
        for (engine in UiEngine.entries) {
            val root = temporaryFolder.newFolder()
            val cacheContext = object : ContextWrapper(context) {
                override fun getCacheDir(): File = root
                override fun getExternalCacheDirs(): Array<File> = emptyArray()
            }
            cacheContext.getSharedPreferences("cache_usage", Application.MODE_PRIVATE).edit().clear().commit()
            var cacheCreated = false
            val app = koinApplication {
                androidContext(context)
                modules(appModule, module {
                    single<SettingsRepository> {
                        stub { if (it == "getNetworkSettings") MutableStateFlow(null) else emptyFlow<Nothing>() }
                    }
                    single<AppLogRepository> { stub { error(it) } }
                    single<UpdateRepository> { stub { error(it) } }
                    single {
                        cacheCreated = true
                        CacheManager(cacheContext, networkCache = null)
                    }
                })
            }
            val messages = TopMessageState()
            try {
                withDialogs(engine, content = {
                    KoinIsolatedContext(app) {
                        CompositionLocalProvider(LocalTopMessages provides messages) {
                            AppNavigationHost(SettingsDataDestination()) { destination, navigator ->
                                AppScreen(destination, navigator)
                            }
                        }
                    }
                }) {
                    val export = activity.getString(R.string.export_config)
                    val storage = activity.getString(R.string.storage_cache_title)
                    assertTrue(export in texts())
                    assertFalse(cacheCreated)
                    click(storage)
                    frames()
                    assertTrue(cacheCreated)
                    assertTrue(storage in texts())

                    val cache = app.koin.get<CacheManager>()
                    fun refresh() {
                        runBlocking { cache.getCategorizedCacheSize() }
                        frames()
                    }
                    // 先收到全零统计，再刷新出新缓存。用户取消全选后，后续刷新不能覆盖选择。
                    refresh()
                    val plugin = CacheDirectories.directory(root, CacheCategory.PLUGIN).apply { mkdirs() }
                    File(plugin, "entry").writeText("cached")
                    refresh()
                    val zero = Formatter.formatShortFileSize(activity, 0L)
                    assertTrue(activity.getString(R.string.storage_cache_clear_selected) in texts())
                    assertFalse(zero in texts())
                    click(activity.getString(CacheCategory.PLUGIN.labelRes))
                    frames()
                    assertTrue(zero in texts())
                    File(root, "other").writeText("more")
                    refresh()
                    assertTrue(activity.getString(CacheCategory.OTHER.labelRes) in texts())
                    assertTrue(zero in texts())

                    pressBack()
                    frames()
                    assertTrue(export in texts())
                    assertFalse(activity.getString(R.string.storage_cache_clear_selected) in texts())
                }
            } finally {
                app.koin.get<CoroutineScope>().cancel()
                app.close()
            }
        }
    }

    private inline fun <reified T> stub(crossinline call: (String) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            call(method.name)
        } as T
}
