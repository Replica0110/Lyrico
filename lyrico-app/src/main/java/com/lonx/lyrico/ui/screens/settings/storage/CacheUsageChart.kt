package com.lonx.lyrico.ui.screens.settings.storage

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.lonx.lyrico.data.cache.CacheCategory
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.pie.PieChart
import com.patrykandpatrick.vico.compose.pie.PieChartHost
import com.patrykandpatrick.vico.compose.pie.PieSize
import com.patrykandpatrick.vico.compose.pie.data.PieChartModelProducer
import com.patrykandpatrick.vico.compose.pie.data.pieModel
import com.patrykandpatrick.vico.compose.pie.rememberPieChart

/** The adjacent category list provides names, amounts and percentages for every slice. */
@Composable
internal fun CacheUsageChart(sizes: Map<CacheCategory, Long>, modifier: Modifier = Modifier) {
    val colors = List(CacheCategory.entries.size) { index -> cacheCategoryTone(index).color() }
    val total = sizes.values.sum()
    val slices = remember(colors, total) {
        PieChart.SliceProvider.series(
            if (total == 0L) listOf(PieChart.Slice(fill = Fill(colors.first().copy(alpha = 0.15f))))
            else colors.map { PieChart.Slice(fill = Fill(it)) }
        )
    }
    val modelProducer = remember { PieChartModelProducer() }
    LaunchedEffect(sizes) {
        modelProducer.runTransaction {
            pieModel {
                if (total == 0L) series(1)
                else series(CacheCategory.entries.map { sizes[it] ?: 0L })
            }
        }
    }
    BoxWithConstraints(modifier.clearAndSetSemantics { }) {
        PieChartHost(
            chart = rememberPieChart(
                sliceProvider = slices,
                innerSize = PieSize.Inner.fixed(minOf(maxWidth, maxHeight) * 0.7f),
            ),
            modelProducer = modelProducer,
            animateIn = true,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
