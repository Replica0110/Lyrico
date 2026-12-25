package com.lonx.lyrico.ui.screens.pro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.pro.SponsorMethod
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.screens.settings.ScrollToSetting
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.theme.isDarkTheme
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun ProPageMiuix(
    target: String?,
    activated: Boolean,
    onBack: () -> Unit,
    onDisable: () -> Unit,
    onMethodSelected: (SponsorMethod) -> Unit,
) {
    val topBarListState = rememberLazyListState()
    val selected = Setting.Pro.child(target)?.takeIf { activated }
    ScrollToSetting(topBarListState, selected?.name, 2)
    val behavior = rememberPageScrollBehavior { topBarListState.canScrollBackward }
    val backdrop = rememberMiuixTopBarBackdrop()
    PageScaffold(
        title = stringResource(Setting.Pro.title),
        onBack = onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                title = stringResource(Setting.Pro.title),
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                    }
                },
                scrollBehavior = behavior,
            )
        },
    ) { padding ->
        LazyColumn(
            state = topBarListState,
            modifier = Modifier.fillMaxSize().miuixTopBarSource(backdrop).pageScroll(behavior),
            contentPadding = scaffoldContentPadding(padding, bottomExtra = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            overscrollEffect = null,
        ) {
            if (activated) {
                item(key = "pro_identity") {
                    Card(Modifier.padding(horizontal = 12.dp)) { ProIdentityContent() }
                }
                item(key = "support_code") {
                    val methods: @Composable ColumnScope.() -> Unit = {
                        SponsorMethod.entries.forEach { method ->
                            ArrowPreference(
                                title = stringResource(method.titleRes),
                                startAction = { PreferenceIcon(method.icon, method.iconTone) },
                                onClick = { onMethodSelected(method) },
                            )
                        }
                    }
                    Column {
                        SmallTitle(stringResource(R.string.sponsor_title))
                        Card(Modifier.padding(horizontal = 12.dp), content = methods)
                    }
                }
                item(key = "pro_settings") {
                    Column {
                        SmallTitle(stringResource(R.string.pro_settings))
                        Card(Modifier.padding(horizontal = 12.dp)) {
                            BasicComponent(
                                title = stringResource(R.string.pro_disable),
                                startAction = { PreferenceIcon(LucideIcons.Power, PreferenceIconTone.Danger) },
                                onClick = onDisable,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProIdentityContent() {
    val dark = isDarkTheme
    val goldText = if (dark) Color(0xFFF7E5B9) else Color(0xFF4D3917)
    val goldSecondary = if (dark) Color(0xFFD9C69E) else Color(0xFF705C38)
    val goldStops = if (dark) listOf(Color(0xFF493E2B), Color(0xFF302B23), Color(0xFF3D3528))
        else listOf(Color(0xFFE4C689), Color(0xFFF5E5BF), Color(0xFFEDD7A7))
    val titleStyle = MiuixTheme.textStyles.title3
    val bodyStyle = MiuixTheme.textStyles.body1
    Box(
        Modifier.fillMaxWidth().background(Brush.linearGradient(goldStops)),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * 1.06f, -size.height * 0.16f)
            repeat(3) { index ->
                drawCircle(
                    goldText.copy(alpha = if (dark) 0.08f else 0.055f),
                    radius = size.height * (0.80f + index * 0.27f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp).graphicsLayer(scaleX = 1.6f, scaleY = 1.6f),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Lyrico Pro", color = goldText, style = titleStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold))
                    Row(
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = if (dark) 0.07f else 0.28f))
                            .border(0.5.dp, Color.White.copy(alpha = if (dark) 0.15f else 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(LucideIcons.Check, null, tint = goldText, modifier = Modifier.size(12.dp))
                        Text(stringResource(R.string.pro_status_active), color = goldSecondary, style = bodyStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                    }
                }
            }
            Spacer(
                Modifier.fillMaxWidth(0.64f).height(1.dp)
                    .background(Brush.horizontalGradient(listOf(
                        Color.White.copy(alpha = if (dark) 0.45f else 0.85f),
                        Color.White.copy(alpha = if (dark) 0.06f else 0.12f),
                    ))),
            )
            Text(stringResource(R.string.pro_discovered), color = goldSecondary, style = bodyStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium))
        }
    }
}
