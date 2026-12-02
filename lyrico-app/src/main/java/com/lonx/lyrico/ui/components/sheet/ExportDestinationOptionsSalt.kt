@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.data.export.ExportDestination
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.RoundedColumn

@Composable
internal fun ExportDestinationOptionsSalt(
    destination: ExportDestination,
    onSelect: (ExportDestination) -> Unit,
) {
    RoundedColumn {
        for (option in ExportDestination.entries) {
            ItemCheck(
                state = destination == option,
                onChange = { checked -> if (checked) onSelect(option) },
                text = stringResource(option.titleRes),
                sub = stringResource(option.summaryRes),
            )
        }
    }
}
