package com.lonx.lyrico.ui.screens.settings

import android.content.res.Resources
import android.os.Build
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.App.Companion.TELEGRAM_GROUP_LINK
import com.lonx.lyrico.BuildConfig
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.editfield.toEditFieldBlocks
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.platform.storage.AllFilesAccess
import com.lonx.lyrico.ui.components.effect.supportsMiuixGlass
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.screens.settings.editing.settingsIcon
import com.lonx.lyrico.ui.screens.settings.editing.titleRes

internal class SettingsSearch(
    resources: Resources,
    engine: UiEngine,
    sdk: Int = Build.VERSION.SDK_INT,
    allFilesSupported: Boolean = AllFilesAccess.isSupported,
    proActivated: Boolean = false,
) {
    class Result(
        val setting: Setting,
        val title: String,
        ancestors: List<String>,
        val target: String? = null,
        val icon: () -> ImageVector = setting.icon,
        val tone: PreferenceIconTone = setting.tone,
    ) {
        val group = ancestors.firstOrNull().orEmpty()
        val path = ancestors.joinToString(" › ")
    }

    private class Entry(
        val result: Result,
        val options: List<String>,
        val summary: String? = null,
    ) {
        fun rank(query: String): Int = when {
            result.title.equals(query, ignoreCase = true) -> 0
            result.title.startsWith(query, ignoreCase = true) -> 1
            result.title.contains(query, ignoreCase = true) -> 2
            options.any { it.contains(query, ignoreCase = true) } -> 3
            summary?.contains(query, ignoreCase = true) == true -> 4
            result.path.contains(query, ignoreCase = true) -> 5
            else -> -1
        }
    }

    // Walk up from each section once. A page without a separate group label shares its title with the section.
    private val index = buildList {
        val paths = SettingsSection.entries.associateWith { section ->
            generateSequence(section) { it.page?.section }
                .flatMap { listOfNotNull(it.title, it.page?.title) }
                .distinct()
                .map(resources::getString)
                .toList()
        }
        fun path(section: SettingsSection, title: String) = paths.getValue(section)
            .filterNot { it == title }.take(3).asReversed()

        for (setting in Setting.entries) {
            // Report actions need an existing recording. Their labels lead to the diagnostics page.
            if (setting.section == SettingsSection.Report) continue
            if (setting == Setting.AllFiles && !allFilesSupported) continue
            if (setting == Setting.MiuixGlass && (engine != UiEngine.MIUIX || !supportsMiuixGlass(sdk))) continue
            if (!proActivated && (setting == Setting.Pro || setting.section.page == Setting.Pro)) continue
            val options = setting.options(resources, engine, sdk)
            if ((setting == Setting.TopEffect || setting == Setting.FloatingEffect) && options.size <= 1) continue
            val title = resources.getString(setting.title)
            val summary = when (setting) {
                Setting.AppVersion -> "${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})"
                Setting.Telegram -> TELEGRAM_GROUP_LINK
                else -> setting.summary?.let(resources::getString)
            }
            add(Entry(Result(setting, title, path(setting.section, title)), options, summary))
        }
        // Only built-in definitions belong in the index. The editor resolves the current order on arrival.
        EditFieldRegistry.fields.toEditFieldBlocks().forEachIndexed { index, block ->
            val title = resources.getString(block.titleRes)
            val result = Result(
                Setting.EditFields, title, path(SettingsSection.FieldEditor, title), block.key,
                icon = { if (block.isComposite) LucideIcons.Volume2 else block.fields.first().settingsIcon() },
                tone = PreferenceIconTone.at(index),
            )
            add(Entry(result, block.fields.map { resources.getString(it.titleRes) }))
        }
    }

    // Group after ranking so the best match determines card order and stays first in its card.
    fun findGrouped(query: String): Map<String, List<Result>> = find(query).groupBy(Result::group)

    fun find(query: String): List<Result> {
        if (query.isBlank()) return emptyList()
        val phrase = query.trim()
        val words = phrase.split(whitespace)
        return index.mapNotNull { entry ->
            val rank = entry.rank(phrase)
            if (rank >= 0) rank to entry.result
            else if (words.size > 1 && words.all { entry.rank(it) >= 0 }) 6 to entry.result
            else null
        }.sortedBy { it.first }.map { it.second }
    }
}

private val whitespace = Regex("\\s+")
