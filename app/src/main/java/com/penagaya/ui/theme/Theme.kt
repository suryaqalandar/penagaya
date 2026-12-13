package com.penagaya.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.penagaya.ui.NeonTouchIndication
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    error = DarkError,
    onError = DarkOnError
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    error = LightError,
    onError = LightOnError
)

@Composable
fun PenagayaTheme(
    darkTheme: Boolean,
    forceFontDark: Boolean = false,
    dynamicColor: Boolean = false,
    glassmorphism: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        glassmorphism -> {
            if (darkTheme) {
                DarkColorScheme.copy(
                    surface = Color.White.copy(alpha = 0.1f),
                    background = Color.Black.copy(alpha = 0.5f),
                    onSurface = Color.White,
                    onBackground = Color.White
                )
            } else {
                LightColorScheme.copy(
                    surface = Color.Black.copy(alpha = 0.1f),
                    background = Color.White.copy(alpha = 0.5f),
                    onSurface = Color.Black,
                    onBackground = Color.Black
                )
            }
        }
        forceFontDark -> {
            if (darkTheme) {
                DarkColorScheme.copy(
                    onSurface = Color.White,
                    onBackground = Color.White
                )
            } else {
                LightColorScheme.copy(
                    onSurface = Color.White,
                    onBackground = Color.White
                )
            }
        }
        !forceFontDark -> {
            if (darkTheme) {
                DarkColorScheme.copy(
                    onSurface = Color.White,
                    onBackground = Color.White
                )
            } else {
                LightColorScheme.copy(
                    onSurface = Color.Black,
                    onBackground = Color.Black
                )
            }
        }
        else -> if (darkTheme) DarkColorScheme else LightColorScheme
    }

    CompositionLocalProvider(
        LocalIndication provides NeonTouchIndication(colorScheme.primary)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}