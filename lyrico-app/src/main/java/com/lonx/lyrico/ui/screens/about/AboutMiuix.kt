package com.lonx.lyrico.ui.screens.about

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lonx.lyrico.R
import com.lonx.lyrico.data.contributor.ContributorInfo
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixPageCard
import com.lonx.lyrico.ui.components.card.miuixListCardColor
import com.lonx.lyrico.ui.components.card.miuixListCardEdge
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.ContributorsIllustration
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.TargetRow
import com.lonx.lyrico.ui.screens.settings.rememberListFocus
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun AboutPageMiuix(
    target: String?,
    proActivated: Boolean,
    version: String,
    contributors: List<ContributorInfo>,
    loading: Boolean,
    errorText: String?,
    onBack: () -> Unit,
    onPro: () -> Unit,
    onVersionClick: () -> Unit,
    onProject: () -> Unit,
    onTelegram: () -> Unit,
    onLicences: () -> Unit,
    onContributor: (String) -> Unit,
    onRefreshContributors: () -> Unit,
) {
    val topBarListState = rememberLazyListState()
    val topAppBarScrollBehavior = rememberPageScrollBehavior { topBarListState.canScrollBackward }
    val focus = rememberListFocus(topBarListState, Setting.About.child(target), 0)
    val outerMargin = 12.dp
    PageScaffold(
        title = stringResource(R.string.about_title),
        onBack = onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                title = stringResource(R.string.about_title),
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(
                            LucideIcons.ArrowLeft,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                scrollBehavior = topAppBarScrollBehavior
            )
        }
    ) { paddingValues ->
        val pagePadding = scaffoldContentPadding(paddingValues = paddingValues, bottomExtra = 12.dp)
        val layoutDirection = LocalLayoutDirection.current
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val availableWidth = maxWidth - pagePadding.calculateLeftPadding(layoutDirection) -
                pagePadding.calculateRightPadding(layoutDirection) - outerMargin * 2
            val minCellWidth = 104.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val columnCount = ((availableWidth + 8.dp) / (minCellWidth + 8.dp)).toInt().coerceAtLeast(1)
            val contributorRows = remember(contributors, columnCount) { contributors.chunked(columnCount) }
            LazyColumn(
                state = topBarListState,
                modifier = Modifier
                    .pageScroll(topAppBarScrollBehavior)
                    .fillMaxHeight(),
                contentPadding = pagePadding,
                overscrollEffect = null,
            ) {
                item {
                    Column(focus?.sectionModifier ?: Modifier) {
                        SmallTitle(text = stringResource(SettingsSection.AppInfo.title))
                        MiuixPageCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                            focus.TargetRow(Setting.AppVersion) {
                                BasicComponent(
                                    startAction = { PreferenceIcon(Setting.AppVersion.icon(), Setting.AppVersion.tone) },
                                    title = stringResource(Setting.AppVersion.title),
                                    summary = version,
                                    onClick = onVersionClick,
                                )
                            }
                            AboutLinks(focus, proActivated, onPro, onProject, onTelegram, onLicences)
                        }
                    }
                }

                item {
                    SmallTitle(stringResource(R.string.about_contributors))
                }

                when {
                    loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(size = 32.dp)
                            }
                        }
                    }

                    errorText != null -> {
                        item {
                            IllustratedEmptyState(
                                illustration = { LoadErrorIllustration(it) },
                                title = errorText,
                                modifier = Modifier.fillMaxWidth(),
                                actionText = stringResource(R.string.refresh),
                                icon = LucideIcons.RefreshCw,
                                onAction = onRefreshContributors,
                            )
                        }
                    }

                    contributors.isEmpty() -> {
                        item {
                            IllustratedEmptyState(
                                illustration = { ContributorsIllustration(it) },
                                title = stringResource(R.string.about_no_contributors),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    else -> {
                        items(
                            items = contributorRows,
                            key = { row -> row.first().id }
                        ) { row ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = outerMargin, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { contributor ->
                                    ContributorGridItem(
                                        name = contributor.login,
                                        avatarUrl = contributor.avatarUrl,
                                        onClick = { onContributor(contributor.profileUrl) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columnCount - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContributorGridItem(
    name: String,
    avatarUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .miuixListCardEdge(12.dp)
            .background(miuixListCardColor())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = null,
            modifier = Modifier.size(48.dp).clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
        Text(
            text = name,
            modifier = Modifier.fillMaxWidth(),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
