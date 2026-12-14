package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class YjExtendedColors(
    val mainBackground: Color,
    val mainBackgroundBottom: Color,
    val cardBackground: Color,
    val cardBevelEdge: Color,
    val cardBorder: Color,
    val primaryBlueText: Color,
    val deepBlueText: Color,
    val secondaryBlueText: Color,
    val onMainBgPrimary: Color,
    val onMainBgSecondary: Color,
    val lightBluePlate: Color,
    val emeraldHighlight: Color,
    val emeraldSoftTint: Color,
    val buttonOrange: Color,
    val buttonOrangeHover: Color,
    val buttonOrangePressed: Color,
    val buttonOrangeBevel: Color,
    val buttonWhiteText: Color,
    val deepTrack: Color,
    val navBarBackground: Color,
    val isVibrantGreenMode: Boolean
)

val LocalYjColors = staticCompositionLocalOf {
    YjExtendedColors(
        mainBackground = EmeraldMain,
        mainBackgroundBottom = EmeraldDeep,
        cardBackground = PureWhite,
        cardBevelEdge = CardBevelEdge,
        cardBorder = CardBorderSoft,
        primaryBlueText = InfoBlue,
        deepBlueText = InfoBlueDark,
        secondaryBlueText = SlateInfoText,
        onMainBgPrimary = PureWhite,
        onMainBgSecondary = EmeraldSoftTint,
        lightBluePlate = IceBluePlate,
        emeraldHighlight = EmeraldMain,
        emeraldSoftTint = EmeraldSoftTint,
        buttonOrange = ActionOrange,
        buttonOrangeHover = ActionOrangeLight,
        buttonOrangePressed = ActionOrangePressed,
        buttonOrangeBevel = ActionOrangeBevel,
        buttonWhiteText = PureWhite,
        deepTrack = DeepTrackLight,
        navBarBackground = PureWhite,
        isVibrantGreenMode = true
    )
}

private val VibrantGreenColorScheme = darkColorScheme(
    primary = ActionOrange,
    onPrimary = PureWhite,
    primaryContainer = IceBluePlate,
    onPrimaryContainer = InfoBlue,
    secondary = InfoBlue,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldSoftTint,
    onSecondaryContainer = EmeraldShadow,
    tertiary = EmeraldMain,
    onTertiary = PureWhite,
    background = EmeraldMain,
    onBackground = PureWhite,
    surface = PureWhite,
    onSurface = InfoBlue,
    surfaceVariant = IceBluePlate,
    onSurfaceVariant = SlateInfoText,
    outline = CardBorderSoft,
    outlineVariant = CardBevelEdge,
    error = AlertCoral,
    onError = PureWhite
)

private val DaylightCleanColorScheme = lightColorScheme(
    primary = ActionOrange,
    onPrimary = PureWhite,
    primaryContainer = IceBluePlate,
    onPrimaryContainer = InfoBlue,
    secondary = InfoBlue,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldSoftTint,
    onSecondaryContainer = EmeraldShadow,
    tertiary = EmeraldMain,
    onTertiary = PureWhite,
    background = DaylightBgTop,
    onBackground = InfoBlueDark,
    surface = PureWhite,
    onSurface = InfoBlue,
    surfaceVariant = IceBluePlate,
    onSurfaceVariant = SlateInfoText,
    outline = CardBorderSoft,
    outlineVariant = CardBevelEdge,
    error = AlertRed,
    onError = PureWhite
)

val YjShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun YjFitGameTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VibrantGreenColorScheme else DaylightCleanColorScheme
    val extendedColors = if (darkTheme) {
        YjExtendedColors(
            mainBackground = EmeraldMain,
            mainBackgroundBottom = EmeraldDeep,
            cardBackground = PureWhite,
            cardBevelEdge = CardBevelEdge,
            cardBorder = CardBorderSoft,
            primaryBlueText = InfoBlue,
            deepBlueText = InfoBlueDark,
            secondaryBlueText = SlateInfoText,
            onMainBgPrimary = PureWhite,
            onMainBgSecondary = EmeraldSoftTint,
            lightBluePlate = IceBluePlate,
            emeraldHighlight = EmeraldMain,
            emeraldSoftTint = EmeraldSoftTint,
            buttonOrange = ActionOrange,
            buttonOrangeHover = ActionOrangeLight,
            buttonOrangePressed = ActionOrangePressed,
            buttonOrangeBevel = ActionOrangeBevel,
            buttonWhiteText = PureWhite,
            deepTrack = DeepTrackLight,
            navBarBackground = PureWhite,
            isVibrantGreenMode = true
        )
    } else {
        YjExtendedColors(
            mainBackground = DaylightBgTop,
            mainBackgroundBottom = DaylightBgBottom,
            cardBackground = PureWhite,
            cardBevelEdge = CardBevelEdge,
            cardBorder = CardBorderSoft,
            primaryBlueText = InfoBlue,
            deepBlueText = InfoBlueDark,
            secondaryBlueText = SlateInfoText,
            onMainBgPrimary = InfoBlueDark,
            onMainBgSecondary = EmeraldDeep,
            lightBluePlate = IceBluePlate,
            emeraldHighlight = EmeraldMain,
            emeraldSoftTint = EmeraldSoftTint,
            buttonOrange = ActionOrange,
            buttonOrangeHover = ActionOrangeLight,
            buttonOrangePressed = ActionOrangePressed,
            buttonOrangeBevel = ActionOrangeBevel,
            buttonWhiteText = PureWhite,
            deepTrack = DeepTrackLight,
            navBarBackground = PureWhite,
            isVibrantGreenMode = false
        )
    }

    CompositionLocalProvider(LocalYjColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = YjShapes,
            content = content
        )
    }
}
