package com.rehan.iptvtv.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import com.rehan.iptvtv.R

/*
 * "Control room" palette: deep broadcast-monitor navy, with one amber tally light
 * that marks whatever the remote is pointing at. Red is reserved for LIVE.
 */
val Ink = Color(0xFF0E1522)          // app background
val Panel = Color(0xFF151E2E)        // resting cards / rows
val PanelRaised = Color(0xFF1F2A3F)  // focused rows, chips
val Hairline = Color(0xFF2A3650)     // separators, outlines
val Paper = Color(0xFFEEF1F6)        // primary text
val Muted = Color(0xFF8A96AD)        // secondary text
val Tally = Color(0xFFFFB23F)        // focus / selection – the one accent
val OnTally = Color(0xFF2A1A00)
val OnAir = Color(0xFFFF4D4F)        // LIVE badges only
val ErrorColor = Color(0xFFFF8A7A)

// Legacy names still used by the player.
val Accent = Tally
val Background = Ink
val SurfaceColor = Panel
val OnSurface = Paper

val Display = FontFamily(
    Font(R.font.barlowsemicondensed_medium, FontWeight.Medium),
    Font(R.font.barlowsemicondensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlowsemicondensed_bold, FontWeight.Bold),
)
val Body = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
)

private val TvTypography = Typography(
    displayLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 64.sp, lineHeight = 68.sp),
    displayMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 52.sp),
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 38.sp, lineHeight = 42.sp),
    headlineLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

@Composable
fun IptvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Tally,
            onPrimary = OnTally,
            secondary = Tally,
            background = Ink,
            onBackground = Paper,
            surface = Panel,
            onSurface = Paper,
            surfaceVariant = PanelRaised,
            onSurfaceVariant = Muted,
            border = Hairline,
            error = ErrorColor,
        ),
        typography = TvTypography,
    ) {
        CompositionLocalProvider(LocalContentColor provides Paper) {
            // A faint top-left light falloff so the screen doesn't read as a flat slab.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Ink)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1B2742), Ink),
                            center = androidx.compose.ui.geometry.Offset(0f, 0f),
                            radius = 1800f,
                        ),
                    ),
            ) {
                content()
            }
        }
    }
}
