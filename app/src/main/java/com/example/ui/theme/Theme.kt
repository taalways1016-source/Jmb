package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.util.UrduDateSheetFontProvider

private val DarkColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = DarkNavyBackground,
    primaryContainer = RoyalBlue,
    onPrimaryContainer = PureWhite,
    secondary = BrightBlue,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceContainerHigh,
    onSecondaryContainer = PaleBlue,
    tertiary = Color(0xFF38BDF8),
    onTertiary = DarkNavyBackground,
    tertiaryContainer = Color(0xFF143C5E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = DarkNavyBackground,
    onBackground = DarkMainText,
    surface = DarkBlueCard,
    onSurface = DarkMainText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkBorder,
    outlineVariant = DarkDivider,
    error = DangerRedDark,
    onError = Color(0xFF470606),
    errorContainer = DangerRedBgDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = PureWhite,
    primaryContainer = PaleBlue,
    onPrimaryContainer = DeepNavyBlue,
    secondary = RoyalBlue,
    onSecondary = PureWhite,
    secondaryContainer = PaleBlue,
    onSecondaryContainer = RoyalBlue,
    tertiary = BrightBlue,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = DeepNavyBlue,
    background = LightBackground,
    onBackground = LightMainText,
    surface = LightCardBackground,
    onSurface = LightMainText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightBorder,
    outlineVariant = LightDivider,
    error = DangerRed,
    onError = PureWhite,
    errorContainer = DangerRedBgLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

@Immutable
data class InstituteSemanticColors(
    val present: Color,
    val presentBg: Color,
    val absent: Color,
    val absentBg: Color,
    val leave: Color,
    val leaveBg: Color,
    val unmarked: Color,
    val unmarkedBg: Color,
    val holiday: Color,
    val holidayBg: Color,
    val warning: Color,
    val warningBg: Color,
    val info: Color,
    val infoBg: Color,
    val navySidebar: Color,
    val navySidebarElevated: Color,
    val border: Color,
    val divider: Color,
    val mutedText: Color,
    val cyanAccent: Color,
    val cyanTint: Color,
    val cyanBorder: Color,
    val cyanOnTint: Color,
)

private val LightSemanticColors = InstituteSemanticColors(
    present = LightStatusPresent,
    presentBg = LightStatusPresentBg,
    absent = LightStatusAbsent,
    absentBg = LightStatusAbsentBg,
    leave = LightStatusLeave,
    leaveBg = LightStatusLeaveBg,
    unmarked = LightStatusUnmarked,
    unmarkedBg = LightStatusUnmarkedBg,
    holiday = LightStatusHoliday,
    holidayBg = LightStatusHolidayBg,
    warning = LightStatusWarning,
    warningBg = LightStatusWarningBg,
    info = InfoBlue,
    infoBg = InfoBlueBgLight,
    navySidebar = DeepNavyBlue,
    navySidebarElevated = RoyalBlue,
    border = LightBorder,
    divider = LightDivider,
    mutedText = LightMutedText,
    cyanAccent = BrandCyan,
    cyanTint = BrandCyanLightTint,
    cyanBorder = BrandCyanBorderLight,
    cyanOnTint = BrandCyanDeep,
)

private val DarkSemanticColors = InstituteSemanticColors(
    present = DarkStatusPresent,
    presentBg = DarkStatusPresentBg,
    absent = DarkStatusAbsent,
    absentBg = DarkStatusAbsentBg,
    leave = DarkStatusLeave,
    leaveBg = DarkStatusLeaveBg,
    unmarked = DarkStatusUnmarked,
    unmarkedBg = DarkStatusUnmarkedBg,
    holiday = DarkStatusHoliday,
    holidayBg = DarkStatusHolidayBg,
    warning = DarkStatusWarning,
    warningBg = DarkStatusWarningBg,
    info = InfoBlueDark,
    infoBg = InfoBlueBgDark,
    navySidebar = Color(0xFF081224),
    navySidebarElevated = DeepNavyBlue,
    border = DarkBorder,
    divider = DarkDivider,
    mutedText = DarkMutedText,
    cyanAccent = BrandCyanBright,
    cyanTint = BrandCyanDarkTint,
    cyanBorder = BrandCyanBorderDark,
    cyanOnTint = BrandCyanLightTint,
)

val LocalInstituteSemanticColors = staticCompositionLocalOf { LightSemanticColors }

val StatusPresent: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.present

val StatusPresentBg: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.presentBg

val StatusAbsent: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.absent

val StatusAbsentBg: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.absentBg

val StatusLeave: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.leave

val StatusLeaveBg: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.leaveBg

val StatusUnmarked: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.unmarked

val StatusUnmarkedBg: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.unmarkedBg

val StatusHoliday: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.holiday

val StatusHolidayBg: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.holidayBg

val StatusWarning: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.warning

val StatusWarningBg: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.warningBg

val StatusInfo: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.info

val StatusInfoBg: Color
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current.infoBg

val BlueSemantic: InstituteSemanticColors
    @Composable @ReadOnlyComposable get() = LocalInstituteSemanticColors.current

@Immutable
data class ThemeController(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val isDarkTheme: Boolean = false,
    val onToggleTheme: () -> Unit = {},
    val onSelectThemeMode: (AppThemeMode) -> Unit = {},
)

val LocalThemeController = staticCompositionLocalOf { ThemeController() }

val InstituteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

private tailrec fun Context.findActivityForWindow(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForWindow()
    else -> null
}

@Composable
fun JamiahTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeController: ThemeController = ThemeController(isDarkTheme = darkTheme),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    remember(context) {
        UrduDateSheetFontProvider.ensureInitialized(context)
        true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivityForWindow()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalInstituteSemanticColors provides semanticColors,
        LocalThemeController provides themeController
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = InstituteShapes,
            content = content
        )
    }
}
