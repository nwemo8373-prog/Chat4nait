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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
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
    val onAccent = if (accentStyle == VnAccentStyle.CYAN) DeepNavyVoid else PureWhite

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentDeep.copy(alpha = 0.25f),
            onPrimaryContainer = accentSoft,
            secondary = SilverBright,
            onSecondary = DeepNavyBase,
            secondaryContainer = DeepNavyElevated,
            onSecondaryContainer = PureWhite,
            tertiary = VerifiedBlue,
            onTertiary = PureWhite,
            background = DeepNavyBase,
            onBackground = PureWhite,
            surface = DeepNavySurface,
            onSurface = PureWhite,
            surfaceVariant = DeepNavyCard,
            onSurfaceVariant = SilverMuted,
            outline = HairlineDark,
            outlineVariant = Color(0x18FFFFFF),
            error = DangerRed,
            onError = PureWhite,
        )
    } else {
        lightColorScheme(
            primary = if (accentStyle == VnAccentStyle.CYAN) ElectricCyanDeep else CrimsonVn,
            onPrimary = PureWhite,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = LightInk,
            secondary = LightInk,
            onSecondary = PureWhite,
            secondaryContainer = LightCard,
            onSecondaryContainer = LightInk,
            tertiary = VerifiedBlue,
            onTertiary = PureWhite,
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = LightCard,
            onSurfaceVariant = LightMuted,
            outline = HairlineLight,
            outlineVariant = Color(0x140A1224),
            error = DangerRed,
            onError = PureWhite,
        )
    }

    val extended = VnExtendedColors(
        glassSurface = if (darkTheme) Color(0xC20D1628) else Color(0xE8FFFFFF),
        glassBorder = if (darkTheme) HairlineDark else HairlineLight,
        glowTint = accent.copy(alpha = if (darkTheme) 0.22f else 0.12f),
        badgeBlue = VerifiedBlue,
        onlineGreen = EmeraldOnline,
        warningAmber = AmberWarn,
        silverAccent = if (darkTheme) SilverBright else LightMuted,
        accentPrimary = if (darkTheme) accent else if (accentStyle == VnAccentStyle.CYAN) ElectricCyanDeep else CrimsonVn,
        accentSecondary = accentSoft,
        voidBg = if (darkTheme) DeepNavyVoid else Color(0xFFE7EDF6),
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
