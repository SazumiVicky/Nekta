package com.sazumi.nekta.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sazumi.nekta.R

val sazumi_ink = Color(0xFF1A1210)
val sazumi_panel = Color(0xFF2B1F1B)
val sazumi_cream = Color(0xFFFFF3E4)
val sazumi_muted = Color(0xFFCDB9AB)
val sazumi_coral = Color(0xFFFF8A78)
val sazumi_sky = Color(0xFF7CC7FF)
val sazumi_sky_dark = Color(0xFF1F6FA8)
val sazumi_dead = Color(0xFF35261F)
val sazumi_track = Color(0xFF5B4840)

private val sazumi_display = FontFamily(Font(R.font.bricolage_bold, FontWeight.Bold))

private val sazumi_text = FontFamily(
    Font(R.font.instrument_regular, FontWeight.Normal),
    Font(R.font.instrument_medium, FontWeight.Medium),
    Font(R.font.instrument_semibold, FontWeight.SemiBold)
)

private val sazumi_line = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

fun titleStyle(sazumi_size: Int, sazumi_height: Float, sazumi_spacing: Float) = TextStyle(
    fontFamily = sazumi_display,
    fontWeight = FontWeight.Bold,
    fontSize = sazumi_size.sp,
    lineHeight = sazumi_height.em,
    letterSpacing = sazumi_spacing.em,
    lineHeightStyle = sazumi_line
)

fun bodyStyle(sazumi_size: Int, sazumi_weight: FontWeight = FontWeight.Normal, sazumi_height: Float = 1.4f) = TextStyle(
    fontFamily = sazumi_text,
    fontWeight = sazumi_weight,
    fontSize = sazumi_size.sp,
    lineHeight = sazumi_height.em,
    lineHeightStyle = sazumi_line
)

private val sazumi_colors = darkColorScheme(
    primary = sazumi_cream,
    onPrimary = sazumi_ink,
    secondary = sazumi_coral,
    onSecondary = sazumi_ink,
    tertiary = sazumi_sky,
    onTertiary = sazumi_ink,
    background = sazumi_ink,
    onBackground = sazumi_cream,
    surface = sazumi_ink,
    onSurface = sazumi_cream,
    surfaceVariant = sazumi_panel,
    onSurfaceVariant = sazumi_muted,
    outline = sazumi_track
)

@Composable
fun NektaTheme(sazumi_content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = sazumi_colors) {
        CompositionLocalProvider(LocalContentColor provides sazumi_cream, content = sazumi_content)
    }
}
