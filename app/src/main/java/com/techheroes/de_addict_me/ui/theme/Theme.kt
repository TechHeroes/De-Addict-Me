package com.techheroes.de_addict_me.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    tertiary = AmberAccent,
    background = SurfaceDark,
    surface = SurfaceDark,
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    tertiary = AmberAccent,
    background = SurfaceLight,
    surface = SurfaceLight,
)

@Composable
fun DeAddictMeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic colour pulls the user's wallpaper-derived palette on Android 12+.
    // We default it OFF so DeAddictMe keeps its calm teal identity; users who
    // prefer the system look can flip this in Settings (Phase 2).
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
