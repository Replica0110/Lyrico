package com.lonx.lyrico.ui.screens.settings

import android.app.Application
import android.content.res.Configuration
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.editfield.toEditFieldBlocks
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.navigation.AboutDestination
import com.lonx.lyrico.ui.navigation.AnnotationSettingsDestination
import com.lonx.lyrico.ui.navigation.ArtistSplitSettingsDestination
import com.lonx.lyrico.ui.navigation.EditFieldSettingsDestination
import com.lonx.lyrico.ui.navigation.OpenSourceLicenceDestination
import com.lonx.lyrico.ui.navigation.PluginManagerDestination
import com.lonx.lyrico.ui.navigation.SettingsStorageDestination
import com.lonx.lyrico.ui.screens.settings.editing.titleRes
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SettingsSearchTest {
    private fun resources(language: String) = RuntimeEnvironment.getApplication().run {
        createConfigurationContext(Configuration(resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
        }).resources
    }

    @Test
    fun annotationSettingsAndTheirOptionsOpenTheCorrectRows() {
        for (engine in UiEngine.entries) {
            val search = SettingsSearch(resources("zh-CN"), engine)
            assertEquals(Setting.Annotation, search.find("自动注音").first().setting)
            val reading = search.find("片假名").single().setting
            assertEquals(Setting.JapaneseReading, reading)
            assertEquals(Setting.ReadingPolicy, search.find("补全缺失注音").single().setting)
            assertEquals(AnnotationSettingsDestination(target = reading.name), reading.direction())
            assertEquals(reading, Setting.Annotation.resolveTarget(reading.name, null, engine)?.setting)
            assertTrue(search.find("词典").isEmpty())
        }
    }

    @Test
    fun matchesCurrentDisplayTextAndOptionsWithoutAliases() {
        val search = SettingsSearch(resources("zh-CN"), UiEngine.MIUIX)
        assertEquals(Setting.Proxy, search.find("代理").first().setting)
        val type = search.find("  网络   sOcKs5  ").single()
        assertEquals(Setting.ProxyType, type.setting)
        assertEquals("在线服务 › 网络 › 连接", type.path)
        assertEquals(Setting.Mode, search.find("深色").single().setting)
        assertEquals(Setting.Loudness, search.find("lufs").single().setting)
        assertEquals(Setting.ResetLibrary, search.find("保留音频文件").single().setting)
        assertEquals(
            listOf(Setting.MiuixGlass, Setting.TopEffect, Setting.FloatingEffect),
            search.find("玻璃").map { it.setting },
        )
        assertTrue(search.find("  ").isEmpty())
        assertTrue(search.find("夜间").isEmpty())
        assertTrue(search.find("代理 深色").isEmpty())
    }

    @Test
    fun allLocalizedTitlesAreReachable() {
        for (locale in listOf("en", "zh-CN", "zh-TW", "zh-HK")) {
            val resources = resources(locale)
            val miuix = SettingsSearch(resources, UiEngine.MIUIX, proActivated = true)
            val salt = SettingsSearch(resources, UiEngine.SALT, proActivated = true)
            for (setting in Setting.entries) {
                val title = resources.getString(setting.title)
                val destination = if (setting.section == SettingsSection.Report) Setting.Reproduction else setting
                assertTrue("$locale $setting", miuix.find(title).any { it.setting == destination })
                assertEquals("$locale $setting", setting != Setting.MiuixGlass, salt.find(title).any { it.setting == destination })
            }
        }
    }

    @Test
    fun filtersUnsupportedControlsAndUsesActiveEnginesEffects() {
        val resources = resources("zh-CN")
        val old = SettingsSearch(resources, UiEngine.MIUIX, sdk = 29, allFilesSupported = false)
        for (setting in listOf(Setting.MiuixGlass, Setting.TopEffect, Setting.FloatingEffect, Setting.AllFiles)) {
            assertFalse(old.find(resources.getString(setting.title)).any { it.setting == setting })
        }
        val salt = SettingsSearch(resources, UiEngine.SALT, sdk = 31)
        assertEquals(Setting.TopEffect, salt.find("遮罩模糊").single().setting)
        assertTrue(salt.find("原生玻璃").isEmpty())
        assertTrue(SettingsSearch(resources, UiEngine.SALT, sdk = 35).find("液态玻璃").isEmpty())
    }

    @Test
    fun directLinksAndActionsKeepTheirRespectiveDestinations() {
        assertEquals(PluginManagerDestination(), Setting.Plugins.direction())
        assertEquals(EditFieldSettingsDestination(), Setting.EditFields.direction())
        assertEquals(SettingsStorageDestination, Setting.Storage.direction())
        for (setting in listOf(Setting.Export, Setting.Import, Setting.ResetLibrary, Setting.RebuildIndexes)) {
            val page = requireNotNull(setting.section.page)
            assertEquals(page.direction(target = setting.name), setting.direction())
        }
    }

    @Test
    fun nearestThreeAncestorsComeFromTheActualHierarchy() {
        val search = SettingsSearch(resources("zh-CN"), UiEngine.MIUIX)
        val rebuild = search.find("重建艺术家索引").first()
        assertEquals(Setting.RebuildArtistIndex, rebuild.setting)
        assertEquals("艺术家管理 › 艺术家拆分规则 › 艺术家拆分", rebuild.path)
        assertEquals(ArtistSplitSettingsDestination(target = rebuild.setting.name), rebuild.setting.direction())
        assertEquals(Setting.RebuildArtistIndex, search.find("立即重建艺术家索引").first().setting)
        assertEquals(Setting.LogRetention, search.find("永久保留").first().setting)
        assertEquals(Setting.AddSubscription, search.find("插件订阅 添加").first().setting)
        assertEquals(Setting.AddRule, search.find("过滤规则 添加").first().setting)
        assertEquals("帮助", search.find("关于").first().path)
        assertEquals("帮助 › 关于 › 应用信息", search.find("开源许可").first().path)
    }

    @Test
    fun cardsUseFirstVisibleAncestorAndKeepRelevanceOrder() {
        val search = SettingsSearch(resources("zh-CN"), UiEngine.MIUIX)
        val groups = search.findGrouped("艺术家")
        val expected = search.find("艺术家").groupBy { it.path.substringBefore(" › ") }
        assertEquals(expected.keys.toList(), groups.keys.toList())
        assertEquals(expected, groups)
        val artistActions = groups.getValue("艺术家管理").map { it.setting }
        assertTrue(Setting.RebuildArtistIndex in artistActions)
        assertTrue(Setting.AddSeparator in artistActions)
        assertTrue(groups.getValue("音乐库与标签").any { it.setting == Setting.ArtistSplit })
        assertEquals(listOf("帮助"), search.findGrouped("关于").keys.toList())
        assertTrue(search.findGrouped("  ").isEmpty())
    }

    @Test
    fun homeSectionsAlsoGroupTheirSearchResults() {
        val resources = resources("zh-CN")
        val search = SettingsSearch(resources, UiEngine.MIUIX)
        val sections = SettingsSection.entries.filter { it.page == null }.associate { section ->
            resources.getString(section.title) to Setting.entries.filter { it.section == section }
        }
        assertEquals(
            linkedMapOf(
                "界面与语言" to listOf(Setting.Appearance),
                "音乐库与标签" to listOf(Setting.Library, Setting.Editing),
                "在线服务" to listOf(Setting.Search, Setting.Network),
                "数据与维护" to listOf(Setting.Data, Setting.BatchTasks, Setting.Diagnostics),
                "帮助" to listOf(Setting.Guide, Setting.About),
            ).toList(),
            sections.toList(),
        )
        for ((name, pages) in sections) {
            val matches = search.findGrouped(name).getValue(name)
            assertTrue(matches.map { it.setting }.containsAll(pages))
        }
    }

    @Test
    fun staticMenuLabelsAndDataDependentActionsLeadToTheirPage() {
        val search = SettingsSearch(resources("zh-CN"), UiEngine.MIUIX)
        assertEquals(Setting.Folders, search.find("音频文件夹 添加文件夹").single().setting)
        assertEquals(setOf(Setting.Folders, Setting.ArtistPosters), search.find("移除文件夹").map { it.setting }.toSet())
        assertEquals(Setting.BatchTasks, search.find("清空历史").first().setting)
        assertEquals(Setting.BatchTasks, search.find("任务历史 任务类型").first().setting)
        assertEquals(Setting.Logs, search.find("应用日志 导出").first().setting)
        val refresh = search.find("插件订阅 刷新").first()
        assertEquals(Setting.Subscriptions, refresh.setting)
        assertEquals(PluginManagerDestination(target = refresh.setting.name), refresh.setting.direction())
        assertEquals(Setting.Reproduction, search.find("查看报告").single().setting)
        assertEquals(Setting.Reproduction, search.find("导出复现记录").single().setting)
    }

    @Test
    fun aboutLinksRespectActivationAndKeepExternalActionsOnTheAboutPage() {
        val resources = resources("zh-CN")
        val search = SettingsSearch(resources, UiEngine.SALT)
        assertTrue(search.find("贡献者").isEmpty())
        for (setting in listOf(Setting.AppVersion, Setting.GitHub, Setting.Telegram)) {
            val result = search.find(resources.getString(setting.title)).first()
            assertEquals(setting, result.setting)
            assertEquals(AboutDestination(target = setting.name), setting.direction())
        }
        assertEquals(OpenSourceLicenceDestination, search.find("开源许可").first().setting.direction())
        assertTrue(search.find("Lyrico Pro").isEmpty())
        assertTrue(search.find("赞助").isEmpty())
        val active = SettingsSearch(resources, UiEngine.SALT, proActivated = true)
        assertEquals(Setting.Pro, active.find("Lyrico Pro").first().setting)
        assertEquals(Setting.Pro, active.find("赞助").single().setting)
        assertEquals(Setting.DisablePro, active.find("关闭 Pro").first().setting)
    }

    @Test
    fun cacheSearchOnlyOpensStorageWithoutAChartOrCategoryTarget() {
        for (engine in UiEngine.entries) {
            val search = SettingsSearch(resources("zh-CN"), engine)
            for (query in listOf("缓存", "清理缓存", "清理所选")) {
                val result = search.find(query).single()
                assertEquals(Setting.Storage, result.setting)
                assertNull(result.target)
                assertEquals(SettingsStorageDestination, result.setting.direction(result.target))
            }
            assertTrue(search.find("分享文件").isEmpty())
            assertTrue(search.find("缓存占用").isEmpty())
        }
    }

    @Test
    fun builtInFieldsUseStableKeys() {
        val resources = resources("zh-CN")
        val search = SettingsSearch(resources, UiEngine.MIUIX)
        for (block in EditFieldRegistry.fields.toEditFieldBlocks()) {
            val result = search.find(resources.getString(block.titleRes)).single {
                it.setting == Setting.EditFields && it.target == block.key
            }
            assertEquals(EditFieldSettingsDestination(target = block.key), result.setting.direction(result.target))
        }
    }

    @Test
    fun hiddenRowsLeadToTheirPrerequisiteAndVisibleRowsToThemselves() {
        val state = SettingsUiState()
        val hidden = state.copy(uiAppearance = state.uiAppearance.copy(miuixBottomBar = BottomBarStyle.STANDARD))
        val visible = state.copy(
            monetEnable = true,
            translationEnabled = true,
            networkSettings = state.networkSettings.copy(proxyMode = NetworkProxyMode.CUSTOM),
        )
        val parents = mapOf(
            Setting.KeyColor to Setting.Monet,
            Setting.FloatingEffect to Setting.BottomStyle,
            Setting.OnlyTranslation to Setting.Translation,
            Setting.ProxyAddress to Setting.Proxy,
            Setting.ProxyType to Setting.Proxy,
        )
        for ((row, parent) in parents) {
            val page = requireNotNull(row.section.page)
            val fallback = requireNotNull(page.resolveTarget(row.name, hidden, UiEngine.MIUIX))
            assertEquals(parent, fallback.setting)
            assertTrue(fallback.requiresChange)
            val target = requireNotNull(page.resolveTarget(row.name, visible, UiEngine.MIUIX))
            assertEquals(row, target.setting)
            assertFalse(target.requiresChange)
        }
        assertEquals(Setting.FloatingEffect, Setting.Appearance.resolveTarget(
            Setting.FloatingEffect.name, hidden, UiEngine.SALT,
        )?.setting)
        val standard = state.copy(uiAppearance = state.uiAppearance.copy(miuixGlass = false))
        for (setting in listOf(Setting.TopEffect, Setting.FloatingEffect)) {
            val focus = requireNotNull(Setting.Appearance.resolveTarget(setting.name, standard, UiEngine.MIUIX))
            assertEquals(Setting.MiuixGlass, focus.setting)
            assertTrue(focus.requiresChange)
            assertEquals(setting, Setting.Appearance.resolveTarget(setting.name, standard, UiEngine.SALT)?.setting)
        }
        assertNull(Setting.Library.resolveTarget(Setting.Monet.name, visible, UiEngine.MIUIX))
        assertNull(Setting.Library.resolveTarget("unknown", visible, UiEngine.SALT))
    }
}
