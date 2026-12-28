package com.lonx.lyrico.ui.components.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.ui.components.bar.LocalGlassTopBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddFolder
import top.yukonga.miuix.kmp.icon.symbol.Audio
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.symbol.toImageVector

internal object TopBarIcons {
    val ArrowLeft: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.ChevronBackward else LucideIcons.ArrowLeft
    val Close: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Close1 else LucideIcons.Close
    val Check: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Ok else LucideIcons.Check
    val Search: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Search else LucideIcons.Search
    val Settings: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Settings else LucideIcons.Settings
    val Sort: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Sort1 else LucideIcons.Sort
    val EllipsisVertical: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.More else LucideIcons.EllipsisVertical
    val Plus: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Add else LucideIcons.Plus
    val FolderPlus: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.AddFolder else LucideIcons.FolderPlus
    val LayoutGrid: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.GridView else LucideIcons.LayoutGrid
    val List: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.ListView else LucideIcons.List
    val ListChecks: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.SelectAll else LucideIcons.ListChecks
    val RotateCcw: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Reset else LucideIcons.RotateCcw
    val FileMusic: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Audio else LucideIcons.FileMusic
    val Trash: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Delete else LucideIcons.Trash
    val Share2: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Share else LucideIcons.Share2
    val Copy: ImageVector
        @Composable get() = if (LocalGlassTopBar.current) GlassIcons.Copy else LucideIcons.Copy
}

internal object GlassIcons {
    val Add by lazy { MiuixIcons.Symbol.Add.toImageVector() }
    val AddFolder by lazy { MiuixIcons.Symbol.AddFolder.toImageVector() }
    val Audio by lazy { MiuixIcons.Symbol.Audio.toImageVector() }
    val ChevronBackward by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector() }
    val Close1 by lazy { MiuixIcons.Symbol.Close1.toImageVector() }
    val Copy by lazy { MiuixIcons.Symbol.Copy.toImageVector() }
    val Delete by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
    val GridView by lazy { MiuixIcons.Symbol.GridView.toImageVector() }
    val ListView by lazy { MiuixIcons.Symbol.ListView.toImageVector() }
    val More by lazy { MiuixIcons.Symbol.More.toImageVector() }
    val Ok by lazy { MiuixIcons.Symbol.Ok.toImageVector() }
    val Reset by lazy { MiuixIcons.Symbol.Reset.toImageVector() }
    val Search by lazy { MiuixIcons.Symbol.Search.toImageVector() }
    val SelectAll by lazy { MiuixIcons.Symbol.SelectAll.toImageVector() }
    val Settings by lazy { MiuixIcons.Symbol.Settings.toImageVector() }
    val Share by lazy { MiuixIcons.Symbol.Share.toImageVector() }
    val Sort1 by lazy { MiuixIcons.Symbol.Sort1.toImageVector() }
}
