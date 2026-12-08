package com.example.myartapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.myartapp.R

// Set of Material typography styles to start with
val FacultyGlyphic = FontFamily(Font(R.font.faculty_glyphic_regular, FontWeight.Normal))

val AppTypography = Typography(
    headlineMedium = TextStyle(fontFamily = FacultyGlyphic, fontSize = 28.sp),
    headlineSmall = TextStyle(fontFamily = FacultyGlyphic, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = FacultyGlyphic, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FacultyGlyphic, fontSize = 18.sp),
    labelLarge = TextStyle(fontFamily = FacultyGlyphic, fontSize = 14.sp)  // buttons, nav labels
    // bodyLarge/bodyMedium stay as the default font for readability
)
