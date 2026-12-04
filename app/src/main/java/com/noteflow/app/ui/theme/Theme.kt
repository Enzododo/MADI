package com.noteflow.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val Light = lightColorScheme(primary = Color(0xFF3F5EFB), secondary = Color(0xFF5B6B9A))
private val Dark = darkColorScheme(primary = Color(0xFF9DB0FF), secondary = Color(0xFFB4C0EA))

@Composable
fun NoteFlowTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (darkTheme) Dark else Light
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        window.statusBarColor = colors.surface.toArgb()
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
    }
    MaterialTheme(colorScheme = colors, content = content)
}
