package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.AccentPalette
import com.example.data.model.AppThemeMode
import com.example.data.prefs.UserSettings

val LocalUserSettings = staticCompositionLocalOf { UserSettings() }

@Composable
fun MadinahMushafTheme(
    settings: UserSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        AppThemeMode.AUTO -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
    }
    val isAmoled = settings.themeMode == AppThemeMode.AMOLED

    val primary = Color(settings.accentPalette.primaryHex)
    val accent = Color(settings.accentPalette.accentHex)

    val colorScheme = when {
        settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (useDark) {
                val base = dynamicDarkColorScheme(ctx)
                if (isAmoled) base.copy(background = AmoledBg, surface = AmoledSurface) else base
            } else {
                dynamicLightColorScheme(ctx)
            }
        }
        useDark -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF15120A),
            primaryContainer = primary,
            onPrimaryContainer = WarmIvory,
            secondary = EmeraldLight,
            onSecondary = WarmIvory,
            secondaryContainer = Color(0xFF193C31),
            onSecondaryContainer = SoftGold,
            tertiary = SoftGold,
            background = if (isAmoled) AmoledBg else NightBg,
            onBackground = TextLightPrimary,
            surface = if (isAmoled) AmoledSurface else NightSurface,
            onSurface = TextLightPrimary,
            surfaceVariant = if (isAmoled) AmoledCard else NightCard,
            onSurfaceVariant = TextLightSecondary,
            outline = accent.copy(alpha = 0.28f)
        )
        else -> lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE1EDE8),
            onPrimaryContainer = primary,
            secondary = accent,
            onSecondary = Color(0xFF1B1508),
            secondaryContainer = Color(0xFFF6ECDA),
            onSecondaryContainer = Color(0xFF5A4312),
            tertiary = EmeraldMid,
            background = WarmIvory,
            onBackground = TextDarkPrimary,
            surface = CreamSurface,
            onSurface = TextDarkPrimary,
            surfaceVariant = CreamCard,
            onSurfaceVariant = TextDarkSecondary,
            outline = accent.copy(alpha = 0.35f)
        )
    }

    val layoutDirection = if (settings.isEnglishPrimary) LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(
        LocalUserSettings provides settings,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMushafTypography(settings.arabicFont),
            content = content
        )
    }
}
