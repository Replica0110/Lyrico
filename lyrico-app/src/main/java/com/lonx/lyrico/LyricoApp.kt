package com.lonx.lyrico

import android.net.Uri
import androidx.compose.runtime.Composable
import com.lonx.lyrico.ui.navigation.AppNavigationHost
import com.lonx.lyrico.ui.navigation.AppScreen
import com.lonx.lyrico.ui.navigation.EditMetadataDestination
import com.lonx.lyrico.ui.navigation.LibraryHomeDestination

@Composable
fun LyricoApp(externalUri: Uri?, externalEditRequestId: Long = 0L) {
    val start = externalUri?.let { EditMetadataDestination(it.toString(), externalEditRequestId) }
        ?: LibraryHomeDestination
    AppNavigationHost(start) { destination, navigator -> AppScreen(destination, navigator) }
}
