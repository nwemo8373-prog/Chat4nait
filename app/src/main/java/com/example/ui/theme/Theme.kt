package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class VnAccentStyle { CYAN, CRIMSON }

data class VnExtendedColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val glowTint: Color,
    val badgeBlue: Color,
    val onlineGreen: Color,
    val warningAmber: Color,
    val silverAccent: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val voidBg: Color,
    val isDark: Boolean,
)

val LocalVnColors = staticCompositionLocalOf {
    VnExtendedColors(
        glassSurface = Color(0xCC0D1628),
        glassBorder = HairlineDark,
        glowTint = ElectricCyanGlow,
        badgeBlue = VerifiedBlue,
        onlineGreen = EmeraldOnline,
        warningAmber = AmberWarn,
        silverAccent = SilverBright,
        accentPrimary = ElectricCyan,
        accentSecondary = ElectricCyanSoft,
        voidBg = DeepNavyVoid,
        isDark = true,
    )
}

private val VeraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun VeraNegmTheme(
    darkTheme: Boolean = true,
    accentStyle: VnAccentStyle = VnAccentStyle.CYAN,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val accent = if (accentStyle == VnAccentStyle.CYAN) ElectricCyan else CrimsonVn
    val accentSoft = if (accentStyle == VnAccentStyle.CYAN) ElectricCyanSoft else CrimsonVnSoft
    val accentDeep = if (accentStyle == VnAccentStyle.CYAN) ElectricCyanDeep else CrimsonVnDeep
    val onAccent = if (accentStyle == VnAccentStyle.CYAN) DeepNavyBase else PureWhite

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = DeepNavyElevated,
            onPrimaryContainer = accentSoft,
            secondary = SilverMuted,
            onSecondary = DeepNavyBase,
            secondaryContainer = DeepNavyElevated,
            onSecondaryContainer = PureWhite,
            tertiary = VerifiedBlue,
            onTertiary = PureWhite,
            background = DeepNavyBase,
            onBackground = PureWhite,
            surface = DeepNavySurface,
            onSurface = PureWhite,
            surfaceVariant = DeepNavyElevated,
            onSurfaceVariant = SilverMuted,
            outline = HairlineDark,
            outlineVariant = Color(0xFF1E2A4A),
            error = DangerRed,
            onError = DeepNavyBase,
        )
    } else {
        lightColorScheme(
            primary = if (accentStyle == VnAccentStyle.CYAN) ElectricCyanDeep else CrimsonVn,
            onPrimary = PureWhite,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = LightInk,
            secondary = LightInk,
            onSecondary = PureWhite,
            secondaryContainer = Color(0xFFEAF0F7),
            onSecondaryContainer = LightInk,
            tertiary = VerifiedBlue,
            onTertiary = PureWhite,
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = Color(0xFFEBF0F8),
            onSurfaceVariant = LightMuted,
            outline = HairlineLight,
            outlineVariant = Color(0xFFE2E8F0),
            error = DangerRed,
            onError = PureWhite,
        )
    }

    val extended = VnExtendedColors(
        glassSurface = if (darkTheme) Color(0xEB0D1530) else Color(0xF5FFFFFF),
        glassBorder = if (darkTheme) HairlineDark else HairlineLight,
        glowTint = accent.copy(alpha = if (darkTheme) 0.22f else 0.12f),
        badgeBlue = VerifiedBlue,
        onlineGreen = EmeraldOnline,
        warningAmber = AmberWarn,
        silverAccent = if (darkTheme) SilverMuted else LightMuted,
        accentPrimary = if (darkTheme) accent else if (accentStyle == VnAccentStyle.CYAN) ElectricCyanDeep else CrimsonVn,
        accentSecondary = accentSoft,
        voidBg = if (darkTheme) DeepNavyVoid else Color(0xFFE6ECF5),
        isDark = darkTheme,
    )

    CompositionLocalProvider(
        LocalVnColors provides extended,
        LocalContentColor provides colorScheme.onBackground,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildVeraTypography(fontScale.coerceIn(0.85f, 1.25f)),
            shapes = VeraShapes,
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
