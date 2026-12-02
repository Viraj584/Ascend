package com.ascend.workout.ui.theme

import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ascend.workout.domain.model.AppThemeMode

object AscendColors {
    val Background = Color(0xFF141218)
    val Surface = Color(0xFF1D1B20)
    val SurfaceElevated = Color(0xFF26232B)
    val SurfaceHighest = Color(0xFF2F2B35)
    val SurfaceBorder = Color(0xFF49454F)

    val LavenderPrimary = Color(0xFFD0BCFF)
    val OnLavender = Color(0xFF381E72)
    val PlumContainer = Color(0xFF4F378B)
    val OnPlumContainer = Color(0xFFEADDFF)

    val LilacSecondary = Color(0xFFCCC2DC)
    val SecondaryContainer = Color(0xFF4A4458)
    val DustyRoseTertiary = Color(0xFFEFB8C8)

    val TextPrimary = Color(0xFFE6E0E9)
    val TextSecondary = Color(0xFFCAC4D0)

    val Success = Color(0xFF81C784)
    val Warning = Color(0xFFEFB8C8)
    val Danger = Color(0xFFF2B8B5)
}

private val AscendDarkScheme = darkColorScheme(
    primary = AscendColors.LavenderPrimary,
    onPrimary = AscendColors.OnLavender,
    primaryContainer = AscendColors.PlumContainer,
    onPrimaryContainer = AscendColors.OnPlumContainer,
    secondary = AscendColors.LilacSecondary,
    onSecondary = Color(0xFF332D41),
    secondaryContainer = AscendColors.SecondaryContainer,
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = AscendColors.DustyRoseTertiary,
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = AscendColors.Background,
    onBackground = AscendColors.TextPrimary,
    surface = AscendColors.Surface,
    onSurface = AscendColors.TextPrimary,
    surfaceVariant = AscendColors.SurfaceElevated,
    onSurfaceVariant = AscendColors.TextSecondary,
    surfaceContainerLow = Color(0xFF18161C),
    surfaceContainer = AscendColors.Surface,
    surfaceContainerHigh = AscendColors.SurfaceElevated,
    surfaceContainerHighest = AscendColors.SurfaceHighest,
    outline = Color(0xFF79747E),
    outlineVariant = AscendColors.SurfaceBorder,
    error = AscendColors.Danger,
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

private val AscendLightScheme = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFEF7FF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private val AscendTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.25.sp
    )
)

private val MainHandler by lazy(LazyThreadSafetyMode.NONE) {
    Handler(Looper.getMainLooper())
}

@Composable
fun isAscendDarkTheme(themeMode: AppThemeMode): Boolean = when (themeMode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
}

@Composable
fun AscendTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    content: @Composable () -> Unit
) {
    val darkTheme = isAscendDarkTheme(themeMode)
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var paletteRevision by remember { mutableIntStateOf(0) }

    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DisposableEffect(context, lifecycleOwner) {
            val wallpaperManager = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
            var lastWallpaperColors = runCatching {
                wallpaperManager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()

            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START) {
                    val currentColors = runCatching {
                        wallpaperManager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    }.getOrNull()
                    if (currentColors != lastWallpaperColors) {
                        lastWallpaperColors = currentColors
                        paletteRevision++
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            val colorListener = WallpaperManager.OnColorsChangedListener { colors, _ ->
                lastWallpaperColors = colors
                paletteRevision++
            }
            runCatching { wallpaperManager?.addOnColorsChangedListener(colorListener, MainHandler) }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { wallpaperManager?.removeOnColorsChangedListener(colorListener) }
            }
        }
    }

    val colorScheme = remember(darkTheme, dynamicColor, configuration, paletteRevision) {
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (darkTheme) AscendDarkScheme else AscendLightScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AscendTypography,
        content = content
    )
}
