package com.jefz.browser.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.jefz.browser.AppTheme
import kotlinx.coroutines.delay
import kotlin.random.Random

@Stable
class JefzColors(
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val subtext: Color,
    val outline: Color,
    val onAccent: Color,
    val isDark: Boolean,
    private val accentState: State<Color>
) {
    val accent: Color get() = accentState.value
}

val LocalJefz = staticCompositionLocalOf<JefzColors> { error("JefzTheme belum dipasang") }

/** Warna acak yang selalu terang supaya teks/icon tetap jelas di atas latar hitam. */
private fun brightAccent(hue: Float): Color {
    var s = 0.42f + Random.nextFloat() * 0.30f
    val v = 0.92f + Random.nextFloat() * 0.08f
    var c = Color.hsv(hue, s, v)
    var n = 0
    while (c.luminance() < 0.40f && n < 14) {
        s = (s - 0.05f).coerceAtLeast(0.12f)
        c = Color.hsv(hue, s, v)
        n++
    }
    return c
}

@Composable
fun JefzTheme(theme: AppTheme, content: @Composable () -> Unit) {
    var target by remember { mutableStateOf(brightAccent(Random.nextFloat() * 360f)) }
    LaunchedEffect(theme) {
        if (theme == AppTheme.LIQUID) {
            while (true) { target = Liquid.accent(); delay(1500) }
        }
        if (theme == AppTheme.BLACK) {
            var hue = Random.nextFloat() * 360f
            while (true) {
                delay(9000)
                hue = (hue + 50f + Random.nextFloat() * 120f) % 360f
                target = brightAccent(hue)
            }
        }
    }
    val goal = when (theme) {
        AppTheme.DARK -> Color(0xFF8AB4F8)
        AppTheme.WHITE -> Color(0xFF1A73E8)
        AppTheme.BLACK, AppTheme.LIQUID -> target
    }
    val accentState = animateColorAsState(goal, tween(8000, easing = LinearEasing), label = "accent")

    val colors = remember(theme) {
        when (theme) {
            AppTheme.BLACK -> JefzColors(
                bg = Color(0xFF000000), surface = Color(0xFF0C0C0E), surfaceHigh = Color(0xFF1A1A1F),
                text = Color(0xFFF2F2F5), subtext = Color(0xFFA0A0AA), outline = Color(0xFF2C2C33),
                onAccent = Color.Black, isDark = true, accentState = accentState
            )
            AppTheme.LIQUID -> JefzColors(
                bg = Color.Transparent, surface = Color(0x6B000000), surfaceHigh = Color(0xEB15101C),
                text = Color(0xFFE6E4EA), subtext = Color(0xFF9D97A8), outline = Color(0x29FFFFFF),
                onAccent = Color.Black, isDark = true, accentState = accentState
            )
            AppTheme.DARK -> JefzColors(
                bg = Color(0xFF121317), surface = Color(0xFF1B1D23), surfaceHigh = Color(0xFF262932),
                text = Color(0xFFE8EAF0), subtext = Color(0xFF9AA0AE), outline = Color(0xFF383C47),
                onAccent = Color.Black, isDark = true, accentState = accentState
            )
            AppTheme.WHITE -> JefzColors(
                bg = Color(0xFFFFFFFF), surface = Color(0xFFF1F3F7), surfaceHigh = Color(0xFFE3E7EF),
                text = Color(0xFF1B1C20), subtext = Color(0xFF5F6472), outline = Color(0xFFD0D5DF),
                onAccent = Color.White, isDark = false, accentState = accentState
            )
        }
    }
    // Semua komponen Material (dialog, switch, radio, input, menu) ikut warna theme.
    // Pakai `goal` (bukan accent animasi) supaya tidak recompose tiap frame.
    val base = if (colors.isDark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = goal, onPrimary = colors.onAccent, secondary = goal, tertiary = goal,
        primaryContainer = colors.surfaceHigh, onPrimaryContainer = colors.text,
        secondaryContainer = colors.surfaceHigh, onSecondaryContainer = colors.text,
        background = colors.bg, onBackground = colors.text,
        surface = colors.surface, onSurface = colors.text,
        surfaceVariant = colors.surfaceHigh, onSurfaceVariant = colors.subtext,
        surfaceContainerLowest = colors.surface, surfaceContainerLow = colors.surfaceHigh,
        surfaceContainer = colors.surfaceHigh, surfaceContainerHigh = colors.surfaceHigh,
        surfaceContainerHighest = colors.surfaceHigh, surfaceTint = goal,
        outline = colors.outline, outlineVariant = colors.outline
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalJefz provides colors, LocalContentColor provides colors.text) {
            content()
        }
    }
}
