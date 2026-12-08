package com.cyberos.nexuslauncher.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** Wrap your whole launcher UI once (e.g. in MainActivity's setContent). */
@Composable
fun LauncherThemeProvider(
    manager: PremiumThemeManager,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalThemeAssets provides manager.activeAssets) {
        content()
    }
}
