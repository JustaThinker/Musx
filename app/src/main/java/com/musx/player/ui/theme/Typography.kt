package com.musx.player.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.musx.player.R

private val opSansFontFamily = FontFamily(Font(R.font.op_sans_regular, FontWeight.Normal))

/**
 * The per-role families behind [MusxTypography].
 */
@Immutable
class MusxTypeFaces(
    val headline: FontFamily,
    val titleLarge: FontFamily,
    val titleMedium: FontFamily,
    val rowTitle: FontFamily,
    val bodyLarge: FontFamily,
    val bodyMedium: FontFamily,
    val bodySmall: FontFamily,
    val labelLarge: FontFamily,
    val labelMedium: FontFamily,
    val labelSmall: FontFamily,
) {
    companion object {
        fun single(family: FontFamily) = MusxTypeFaces(
            headline = family,
            titleLarge = family,
            titleMedium = family,
            rowTitle = family,
            bodyLarge = family,
            bodyMedium = family,
            bodySmall = family,
            labelLarge = family,
            labelMedium = family,
            labelSmall = family,
        )

        val Default: MusxTypeFaces = single(opSansFontFamily)
    }
}

@Immutable
data class MusxTypography(
    val faces: MusxTypeFaces = MusxTypeFaces.Default,
    val headline: TextStyle = TextStyle(
        fontFamily = faces.headline,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    val titleLarge: TextStyle = TextStyle(
        fontFamily = faces.titleLarge,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = faces.titleMedium,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    val rowTitle: TextStyle = TextStyle(
        fontFamily = faces.rowTitle,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    val bodyLarge: TextStyle = TextStyle(
        fontFamily = faces.bodyLarge,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = faces.bodyMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    val bodySmall: TextStyle = TextStyle(
        fontFamily = faces.bodySmall,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    val labelLarge: TextStyle = TextStyle(
        fontFamily = faces.labelLarge,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    val labelMedium: TextStyle = TextStyle(
        fontFamily = faces.labelMedium,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    val labelSmall: TextStyle = TextStyle(
        fontFamily = faces.labelSmall,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    ),
    val monoTime: TextStyle = TextStyle(
        fontFamily = faces.labelMedium,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)
