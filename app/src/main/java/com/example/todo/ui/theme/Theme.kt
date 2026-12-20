package com.example.todo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F6DF6),
    secondary = Color(0xFF5B7CFA),
    tertiary = Color(0xFF00A896)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9BB5FF),
    secondary = Color(0xFFB7C7FF),
    tertiary = Color(0xFF6FE3D2)
)

@Composable
fun TodoTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
