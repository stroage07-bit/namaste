package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

enum class MilkThemeStyle(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean
) {
    STARRY_NIGHT("STARRY_NIGHT", "Dark Starry Night", "Midnight Indigo & Cyan Glass", true),
    ICE_MATCHA("ICE_MATCHA", "Ice Matcha", "Ceremonial Green & Steamed Cream", true),
    THAI_TEA("THAI_TEA", "Thai Iced Tea", "Roasted Espresso & Spiced Amber", true),
    MORNING_FARM("MORNING_FARM", "Light Morning Farm", "Fresh Oat & Barn Cobalt", false);

    companion object {
        fun fromId(raw: String?): MilkThemeStyle =
            entries.firstOrNull { it.id == raw } ?: STARRY_NIGHT
    }
}

private val StarryNightScheme: ColorScheme = darkColorScheme(
    primary = StarryPrimary,
    onPrimary = StarryOnPrimary,
    secondary = StarrySecondary,
    onSecondary = StarryOnSecondary,
    tertiary = StarryTertiary,
    background = StarryBackground,
    onBackground = StarryOnBackground,
    surface = StarrySurface,
    onSurface = StarryOnSurface,
    surfaceVariant = StarrySurfaceVariant,
    onSurfaceVariant = StarryOnSurface,
    outline = StarryOutline,
    error = DangerCoral
)

private val IceMatchaScheme: ColorScheme = darkColorScheme(
    primary = MatchaPrimary,
    onPrimary = MatchaOnPrimary,
    secondary = MatchaSecondary,
    onSecondary = MatchaOnSecondary,
    tertiary = MatchaTertiary,
    background = MatchaBackground,
    onBackground = MatchaOnBackground,
    surface = MatchaSurface,
    onSurface = MatchaOnSurface,
    surfaceVariant = MatchaSurfaceVariant,
    onSurfaceVariant = MatchaOnSurface,
    outline = MatchaOutline,
    error = DangerCoral
)

private val ThaiTeaScheme: ColorScheme = darkColorScheme(
    primary = ThaiTeaPrimary,
    onPrimary = ThaiTeaOnPrimary,
    secondary = ThaiTeaSecondary,
    onSecondary = ThaiTeaOnSecondary,
    tertiary = ThaiTeaTertiary,
    background = ThaiTeaBackground,
    onBackground = ThaiTeaOnBackground,
    surface = ThaiTeaSurface,
    onSurface = ThaiTeaOnSurface,
    surfaceVariant = ThaiTeaSurfaceVariant,
    onSurfaceVariant = ThaiTeaOnSurface,
    outline = ThaiTeaOutline,
    error = DangerCoral
)

private val MorningFarmScheme: ColorScheme = lightColorScheme(
    primary = FarmPrimary,
    onPrimary = FarmOnPrimary,
    secondary = FarmSecondary,
    onSecondary = FarmOnSecondary,
    tertiary = FarmTertiary,
    background = FarmBackground,
    onBackground = FarmOnBackground,
    surface = FarmSurface,
    onSurface = FarmOnSurface,
    surfaceVariant = FarmSurfaceVariant,
    onSurfaceVariant = FarmOnSurface,
    outline = FarmOutline,
    error = DangerCoral
)

@Composable
fun MilkCodeTheme(
    themeStyle: MilkThemeStyle = MilkThemeStyle.STARRY_NIGHT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeStyle) {
        MilkThemeStyle.STARRY_NIGHT -> StarryNightScheme
        MilkThemeStyle.ICE_MATCHA -> IceMatchaScheme
        MilkThemeStyle.THAI_TEA -> ThaiTeaScheme
        MilkThemeStyle.MORNING_FARM -> MorningFarmScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
