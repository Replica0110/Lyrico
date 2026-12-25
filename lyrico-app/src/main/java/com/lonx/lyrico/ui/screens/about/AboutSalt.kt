@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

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
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lonx.lyrico.R
import com.lonx.lyrico.data.contributor.ContributorInfo
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.ContributorsIllustration
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.TargetRow
import com.lonx.lyrico.ui.screens.settings.rememberListFocus
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemArrowType
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.screen.ScreenCard


@Composable
internal fun AboutPageSalt(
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
    val focus = rememberListFocus(topBarListState, Setting.About.child(target), 0)
    val outerMargin = SaltTheme.dimens.padding
    PageScaffold(
        title = stringResource(R.string.about_title),
        onBack = onBack,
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
                modifier = Modifier.fillMaxHeight(),
                contentPadding = pagePadding,
                overscrollEffect = rememberOverscrollEffect(),
            ) {
                item {
                    Column(focus?.sectionModifier ?: Modifier) {
                        ScreenCard(header = stringResource(SettingsSection.AppInfo.title)) {
                            focus.TargetRow(Setting.AppVersion) {
                                Item(
                                    text = stringResource(Setting.AppVersion.title),
                                    sub = version,
                                    iconPainter = rememberVectorPainter(Setting.AppVersion.icon()),
                                    iconColor = Setting.AppVersion.tone.color(),
                                    arrowType = ItemArrowType.None,
                                    onClick = onVersionClick,
                                )
                            }
                            AboutLinks(focus, proActivated, onPro, onProject, onTelegram, onLicences)
                        }
                    }
                }

                item {
                    ItemOuterTitle(stringResource(R.string.about_contributors))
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
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = SaltTheme.colors.highlight,
                                    trackColor = SaltTheme.colors.stroke
                                )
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
            .background(SaltTheme.colors.subBackground)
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
            style = SaltTheme.textStyles.main.copy(fontSize = 14.sp),
            color = SaltTheme.colors.text,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
