package com.bknoid.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bknoid.app.R

/** Orbitron Black is used for the BKNoid wordmark. */
val OrbitronFamily = FontFamily(
    Font(R.font.orbitron_black, FontWeight.Black),
)

val BKNoidTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = OrbitronFamily,
        fontWeight = FontWeight.Black,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = 2.sp,
    ),
)
