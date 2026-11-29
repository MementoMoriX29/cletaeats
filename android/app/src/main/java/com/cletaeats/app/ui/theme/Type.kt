@file:OptIn(ExperimentalTextApi::class)

package com.cletaeats.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.cletaeats.app.R

// La misma letra que la web: Archivo (variable en grosor y en ancho). Los títulos usan la versión
// ancha, como las clases font-wide (125 %) y font-semiwide (112.5 %) de la web.
// El archivo variable trae 600 como grosor por defecto: cada peso se pide de forma explícita.
private fun archivo(weight: Int, width: Float = 100f) = Font(
    R.font.archivo,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width))
)

val Archivo = FontFamily(archivo(400), archivo(500), archivo(600), archivo(700), archivo(800))
val ArchivoWide = FontFamily(archivo(700, 125f), archivo(800, 125f))
val ArchivoSemiWide = FontFamily(archivo(700, 112.5f), archivo(800, 112.5f))

// tracking-tight de la web
private val Tight = (-0.025).em

/** Cifras que se comparan (precios, totales): mismo ancho para cada dígito, como la clase .money de la web */
const val TABULAR_NUMBERS = "tnum"

// Tamaños de Tailwind: text-xs 12, text-sm 14, text-base 16, text-lg 18, text-xl 20, text-2xl 24, text-3xl 30
val CletaEatsTypography = Typography(
    // Títulos de página ("Mi cuenta", "Confirmá tu pedido"): font-wide text-3xl font-extrabold
    displaySmall = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = Tight),
    // Ingresar y registro: font-wide text-[28px]
    headlineLarge = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = Tight),
    // Encabezado del inicio: font-semiwide text-2xl
    headlineMedium = TextStyle(fontFamily = ArchivoSemiWide, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = Tight),
    headlineSmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
    // Secciones del menú: text-xl font-bold
    titleLarge = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
    // Títulos de sección y de ventanas: text-lg font-bold
    titleMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp),
    // Nombres (restaurantes, platos): font-semibold
    titleSmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    // Botones: font-semibold text-sm
    labelLarge = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)
