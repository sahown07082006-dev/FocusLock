package com.shawon.focuslock.core.designsystem

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.shawon.focuslock.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.shawon.focuslock.core.i18n.AppStrings
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.i18n.LocalAppStrings
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.domain.model.ThemeMode

@Immutable
data class FocusPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceStroke: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
)

private val DarkPalette = FocusPalette(
    isDark = true,
    background = Color(0xFF101714),
    surface = Color(0xFF18211B),
    surfaceElevated = Color(0xFF202B23),
    surfaceStroke = Color(0xFF2A362E),
    textPrimary = Color(0xFFF0F5F0),
    textSecondary = Color(0xFFA0AEA3),
    textMuted = Color(0xFF85968A),
    accent = Color(0xFFA5D6AE),
    accentSoft = Color(0x22A5D6AE),
    onAccent = Color(0xFF0E1D13),
    success = Color(0xFF6DD394),
    successSoft = Color(0x1F6DD394),
    warning = Color(0xFFE3BA68),
    warningSoft = Color(0x1FE3BA68),
    danger = Color(0xFFE57A7A),
    dangerSoft = Color(0x1FE57A7A),
)

private val LightPalette = FocusPalette(
    isDark = false,
    background = Color(0xFFF5F7F3),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEDF2EC),
    surfaceStroke = Color(0xFFE1E8DF),
    textPrimary = Color(0xFF19251D),
    textSecondary = Color(0xFF5D6C61),
    textMuted = Color(0xFF839287),
    accent = Color(0xFF315C40),
    accentSoft = Color(0x17315C40),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF237A4B),
    successSoft = Color(0x17237A4B),
    warning = Color(0xFFA57012),
    warningSoft = Color(0x17A57012),
    danger = Color(0xFFC04242),
    dangerSoft = Color(0x17C04242),
)

val LocalFocusPalette = staticCompositionLocalOf { DarkPalette }
val LocalAnimationsEnabled = staticCompositionLocalOf { true }

object FocusSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val section = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screenHorizontal = 20.dp
}

object FocusRadius {
    val sm = 10.dp
    val md = 12.dp
    val card = 16.dp
    val feature = 20.dp
    val modal = 24.dp
    val pill = 999.dp
}

val FocusFontFamily = FontFamily(
    Font(R.font.hind_siliguri_light, FontWeight.Light),
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold),
)

private val FocusTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 60.sp,
        lineHeight = 68.sp,
        letterSpacing = (-1.6).sp,
        fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.15).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 21.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FocusFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
    ),
)

private val FocusShapes = Shapes(
    small = RoundedCornerShape(FocusRadius.md),
    medium = RoundedCornerShape(FocusRadius.card),
    large = RoundedCornerShape(FocusRadius.feature),
    extraLarge = RoundedCornerShape(FocusRadius.modal),
)

object FocusTheme {
    val palette: FocusPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalFocusPalette.current

    val animationsEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalAnimationsEnabled.current

    val strings: AppStrings
        @Composable
        @ReadOnlyComposable
        get() = LocalAppStrings.current
}

@Composable
fun FocusLockTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    animationsEnabled: Boolean = true,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val isBn = AppStringsProvider.isBangla(appLanguage, configuration)
    val appStrings = remember(isBn) { AppStringsProvider.forBangla(isBn) }
    val context = LocalContext.current
    val view = LocalView.current
    val osMotionEnabled = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        } catch (_: Exception) {
            true
        }
    }
    val effectiveMotion = animationsEnabled && osMotionEnabled

    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val palette = if (useDark) DarkPalette else LightPalette
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.textSecondary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.surfaceStroke,
            error = palette.danger,
            onError = Color(0xFF1A0A0A),
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.textSecondary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.surfaceStroke,
            error = palette.danger,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(
        LocalFocusPalette provides palette,
        LocalAnimationsEnabled provides effectiveMotion,
        LocalAppStrings provides appStrings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FocusTypography,
            shapes = FocusShapes,
            content = content,
        )
    }
}
