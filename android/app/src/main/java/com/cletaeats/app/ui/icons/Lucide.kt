package com.cletaeats.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Íconos de Lucide (los mismos de la web, versión 0.468.0): trazo de 2 sobre una grilla de 24.
// Licencia ISC, ver assets/licenses/lucide.txt. Archivo generado a partir de lucide-static/icon-nodes.json.

/** Dibuja un ícono de Lucide con el grosor de trazo pedido (la web usa 2; las portadas, más fino). */
fun lucideIcon(name: String, paths: List<String>, strokeWidth: Float = 2f): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            paths.forEach { path ->
                addPath(
                    pathData = addPathNodes(path),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }
        .build()

/** Trazos de cada ícono, para dibujarlos con otro grosor (portadas y categorías). */
object LucidePaths {
    val ArrowLeft = listOf(
        "m12 19 -7 -7 7 -7",
        "M19 12 H5"
    )
    val Banknote = listOf(
        "M4 6 h16 a2 2 0 0 1 2 2 v8 a2 2 0 0 1 -2 2 h-16 a2 2 0 0 1 -2 -2 v-8 a2 2 0 0 1 2 -2 Z",
        "M10 12 a2 2 0 1 0 4 0 a2 2 0 1 0 -4 0",
        "M6 12 h0.01 M18 12 h0.01"
    )
    val Bike = listOf(
        "M15 17.5 a3.5 3.5 0 1 0 7 0 a3.5 3.5 0 1 0 -7 0",
        "M2 17.5 a3.5 3.5 0 1 0 7 0 a3.5 3.5 0 1 0 -7 0",
        "M14 5 a1 1 0 1 0 2 0 a1 1 0 1 0 -2 0",
        "M12 17.5 V14 l-3 -3 4 -3 2 3 h2"
    )
    val CalendarClock = listOf(
        "M21 7.5 V6 a2 2 0 0 0 -2 -2 H5 a2 2 0 0 0 -2 2 v14 a2 2 0 0 0 2 2 h3.5",
        "M16 2 v4",
        "M8 2 v4",
        "M3 10 h5",
        "M17.5 17.5 16 16.3 V14",
        "M10 16 a6 6 0 1 0 12 0 a6 6 0 1 0 -12 0"
    )
    val Check = listOf(
        "M20 6 9 17 l-5 -5"
    )
    val ChevronDown = listOf(
        "m6 9 6 6 6 -6"
    )
    val ChevronRight = listOf(
        "m9 18 6 -6 -6 -6"
    )
    val ClipboardList = listOf(
        "M9 2 h6 a1 1 0 0 1 1 1 v2 a1 1 0 0 1 -1 1 h-6 a1 1 0 0 1 -1 -1 v-2 a1 1 0 0 1 1 -1 Z",
        "M16 4 h2 a2 2 0 0 1 2 2 v14 a2 2 0 0 1 -2 2 H6 a2 2 0 0 1 -2 -2 V6 a2 2 0 0 1 2 -2 h2",
        "M12 11 h4",
        "M12 16 h4",
        "M8 11 h0.01",
        "M8 16 h0.01"
    )
    val Clock = listOf(
        "M2 12 a10 10 0 1 0 20 0 a10 10 0 1 0 -20 0",
        "M12 6 L12 12 L16 14"
    )
    val Coffee = listOf(
        "M10 2 v2",
        "M14 2 v2",
        "M16 8 a1 1 0 0 1 1 1 v8 a4 4 0 0 1 -4 4 H7 a4 4 0 0 1 -4 -4 V9 a1 1 0 0 1 1 -1 h14 a4 4 0 1 1 0 8 h-1",
        "M6 2 v2"
    )
    val CookingPot = listOf(
        "M2 12 h20",
        "M20 12 v8 a2 2 0 0 1 -2 2 H6 a2 2 0 0 1 -2 -2 v-8",
        "m4 8 16 -4",
        "m8.86 6.78 -0.45 -1.81 a2 2 0 0 1 1.45 -2.43 l1.94 -0.48 a2 2 0 0 1 2.43 1.46 l0.45 1.8"
    )
    val CreditCard = listOf(
        "M4 5 h16 a2 2 0 0 1 2 2 v10 a2 2 0 0 1 -2 2 h-16 a2 2 0 0 1 -2 -2 v-10 a2 2 0 0 1 2 -2 Z",
        "M2 10 L22 10"
    )
    val Croissant = listOf(
        "m4.6 13.11 5.79 -3.21 c1.89 -1.05 4.79 1.78 3.71 3.71 l-3.22 5.81 C8.8 23.16 0.79 15.23 4.6 13.11 Z",
        "m10.5 9.5 -1 -2.29 C9.2 6.48 8.8 6 8 6 H4.5 C2.79 6 2 6.5 2 8.5 a7.71 7.71 0 0 0 2 4.83",
        "M8 6 c0 -1.55 0.24 -4 -2 -4 -2 0 -2.5 2.17 -2.5 4",
        "m14.5 13.5 2.29 1 c0.73 0.3 1.21 0.7 1.21 1.5 v3.5 c0 1.71 -0.5 2.5 -2.5 2.5 a7.71 7.71 0 0 1 -4.83 -2",
        "M18 16 c1.55 0 4 -0.24 4 2 0 2 -2.17 2.5 -4 2.5"
    )
    val Drumstick = listOf(
        "M15.4 15.63 a7.875 6 135 1 1 6.23 -6.23 4.5 3.43 135 0 0 -6.23 6.23",
        "m8.29 12.71 -2.6 2.6 a2.5 2.5 0 1 0 -1.65 4.65 A2.5 2.5 0 1 0 8.7 18.3 l2.59 -2.59"
    )
    val Eye = listOf(
        "M2.062 12.348 a1 1 0 0 1 0 -0.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 0.696 10.75 10.75 0 0 1 -19.876 0",
        "M9 12 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0"
    )
    val EyeOff = listOf(
        "M10.733 5.076 a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 0.696 10.747 10.747 0 0 1 -1.444 2.49",
        "M14.084 14.158 a3 3 0 0 1 -4.242 -4.242",
        "M17.479 17.499 a10.75 10.75 0 0 1 -15.417 -5.151 1 1 0 0 1 0 -0.696 10.75 10.75 0 0 1 4.446 -5.143",
        "m2 2 20 20"
    )
    val Fish = listOf(
        "M6.5 12 c0.94 -3.46 4.94 -6 8.5 -6 3.56 0 6.06 2.54 7 6 -0.94 3.47 -3.44 6 -7 6 s-7.56 -2.53 -8.5 -6 Z",
        "M18 12 v0.5",
        "M16 17.93 a9.77 9.77 0 0 1 0 -11.86",
        "M7 10.67 C7 8 5.58 5.97 2.73 5.5 c-1 1.5 -1 5 0.23 6.5 -1.24 1.5 -1.24 5 -0.23 6.5 C5.58 18.03 7 16 7 13.33",
        "M10.46 7.26 C10.2 5.88 9.17 4.24 8 3 h5.8 a2 2 0 0 1 1.98 1.67 l0.23 1.4",
        "m16.01 17.93 -0.23 1.4 A2 2 0 0 1 13.8 21 H9.5 a5.96 5.96 0 0 0 1.49 -3.98"
    )
    val Flame = listOf(
        "M8.5 14.5 A2.5 2.5 0 0 0 11 12 c0 -1.38 -0.5 -2 -1 -3 -1.072 -2.143 -0.224 -4.054 2 -6 0.5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5 a7 7 0 1 1 -14 0 c0 -1.153 0.433 -2.294 1 -3 a2.5 2.5 0 0 0 2.5 2.5 z"
    )
    val HandCoins = listOf(
        "M11 15 h2 a2 2 0 1 0 0 -4 h-3 c-0.6 0 -1.1 0.2 -1.4 0.6 L3 17",
        "m7 21 1.6 -1.4 c0.3 -0.4 0.8 -0.6 1.4 -0.6 h4 c1.1 0 2.1 -0.4 2.8 -1.2 l4.6 -4.4 a2 2 0 0 0 -2.75 -2.91 l-4.2 3.9",
        "m2 16 6 6",
        "M13.1 9 a2.9 2.9 0 1 0 5.8 0 a2.9 2.9 0 1 0 -5.8 0",
        "M3 5 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0"
    )
    val House = listOf(
        "M15 21 v-8 a1 1 0 0 0 -1 -1 h-4 a1 1 0 0 0 -1 1 v8",
        "M3 10 a2 2 0 0 1 0.709 -1.528 l7 -5.999 a2 2 0 0 1 2.582 0 l7 5.999 A2 2 0 0 1 21 10 v9 a2 2 0 0 1 -2 2 H5 a2 2 0 0 1 -2 -2 z"
    )
    val LocateFixed = listOf(
        "M2 12 L5 12",
        "M19 12 L22 12",
        "M12 2 L12 5",
        "M12 19 L12 22",
        "M5 12 a7 7 0 1 0 14 0 a7 7 0 1 0 -14 0",
        "M9 12 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0"
    )
    val Lock = listOf(
        "M5 11 h14 a2 2 0 0 1 2 2 v7 a2 2 0 0 1 -2 2 h-14 a2 2 0 0 1 -2 -2 v-7 a2 2 0 0 1 2 -2 Z",
        "M7 11 V7 a5 5 0 0 1 10 0 v4"
    )
    val LogOut = listOf(
        "M9 21 H5 a2 2 0 0 1 -2 -2 V5 a2 2 0 0 1 2 -2 h4",
        "M16 17 L21 12 L16 7",
        "M21 12 L9 12"
    )
    val MapPin = listOf(
        "M20 10 c0 4.993 -5.539 10.193 -7.399 11.799 a1 1 0 0 1 -1.202 0 C9.539 20.193 4 14.993 4 10 a8 8 0 0 1 16 0",
        "M9 10 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0"
    )
    val MessageCircleWarning = listOf(
        "M7.9 20 A9 9 0 1 0 4 16.1 L2 22 Z",
        "M12 8 v4",
        "M12 16 h0.01"
    )
    val Minus = listOf(
        "M5 12 h14"
    )
    val Navigation = listOf(
        "M3 11 L22 2 L13 21 L11 13 L3 11 Z"
    )
    val Package = listOf(
        "M11 21.73 a2 2 0 0 0 2 0 l7 -4 A2 2 0 0 0 21 16 V8 a2 2 0 0 0 -1 -1.73 l-7 -4 a2 2 0 0 0 -2 0 l-7 4 A2 2 0 0 0 3 8 v8 a2 2 0 0 0 1 1.73 z",
        "M12 22 V12",
        "m3.3 7 7.703 4.734 a2 2 0 0 0 1.994 0 L20.7 7",
        "m7.5 4.27 9 5.15"
    )
    val Pencil = listOf(
        "M21.174 6.812 a1 1 0 0 0 -3.986 -3.987 L3.842 16.174 a2 2 0 0 0 -0.5 0.83 l-1.321 4.352 a0.5 0.5 0 0 0 0.623 0.622 l4.353 -1.32 a2 2 0 0 0 0.83 -0.497 z",
        "m15 5 4 4"
    )
    val Phone = listOf(
        "M22 16.92 v3 a2 2 0 0 1 -2.18 2 19.79 19.79 0 0 1 -8.63 -3.07 19.5 19.5 0 0 1 -6 -6 19.79 19.79 0 0 1 -3.07 -8.67 A2 2 0 0 1 4.11 2 h3 a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 0.7 2.81 2 2 0 0 1 -0.45 2.11 L8.09 9.91 a16 16 0 0 0 6 6 l1.27 -1.27 a2 2 0 0 1 2.11 -0.45 12.84 12.84 0 0 0 2.81 0.7 A2 2 0 0 1 22 16.92 z"
    )
    val Pizza = listOf(
        "m12 14 -1 1",
        "m13.75 18.25 -1.25 1.42",
        "M17.775 5.654 a15.68 15.68 0 0 0 -12.121 12.12",
        "M18.8 9.3 a1 1 0 0 0 2.1 7.7",
        "M21.964 20.732 a1 1 0 0 1 -1.232 1.232 l-18 -5 a1 1 0 0 1 -0.695 -1.232 A19.68 19.68 0 0 1 15.732 2.037 a1 1 0 0 1 1.232 0.695 z"
    )
    val Plus = listOf(
        "M5 12 h14",
        "M12 5 v14"
    )
    val Receipt = listOf(
        "M4 2 v20 l2 -1 2 1 2 -1 2 1 2 -1 2 1 2 -1 2 1 V2 l-2 1 -2 -1 -2 1 -2 -1 -2 1 -2 -1 -2 1 Z",
        "M16 8 h-6 a2 2 0 1 0 0 4 h4 a2 2 0 1 1 0 4 H8",
        "M12 17.5 v-11"
    )
    val RotateCcw = listOf(
        "M3 12 a9 9 0 1 0 9 -9 9.75 9.75 0 0 0 -6.74 2.74 L3 8",
        "M3 3 v5 h5"
    )
    val Salad = listOf(
        "M7 21 h10",
        "M12 21 a9 9 0 0 0 9 -9 H3 a9 9 0 0 0 9 9 Z",
        "M11.38 12 a2.4 2.4 0 0 1 -0.4 -4.77 2.4 2.4 0 0 1 3.2 -2.77 2.4 2.4 0 0 1 3.47 -0.63 2.4 2.4 0 0 1 3.37 3.37 2.4 2.4 0 0 1 -1.1 3.7 2.51 2.51 0 0 1 0.03 1.1",
        "m13 12 4 -4",
        "M10.9 7.25 A3.99 3.99 0 0 0 4 10 c0 0.73 0.2 1.41 0.54 2"
    )
    val Sandwich = listOf(
        "m2.37 11.223 8.372 -6.777 a2 2 0 0 1 2.516 0 l8.371 6.777",
        "M21 15 a1 1 0 0 1 1 1 v2 a1 1 0 0 1 -1 1 h-5.25",
        "M3 15 a1 1 0 0 0 -1 1 v2 a1 1 0 0 0 1 1 h9",
        "m6.67 15 6.13 4.6 a2 2 0 0 0 2.8 -0.4 l3.15 -4.2",
        "M3 11 h18 a1 1 0 0 1 1 1 v2 a1 1 0 0 1 -1 1 h-18 a1 1 0 0 1 -1 -1 v-2 a1 1 0 0 1 1 -1 Z"
    )
    val Search = listOf(
        "M3 11 a8 8 0 1 0 16 0 a8 8 0 1 0 -16 0",
        "m21 21 -4.3 -4.3"
    )
    val SearchX = listOf(
        "m13.5 8.5 -5 5",
        "m8.5 8.5 5 5",
        "M3 11 a8 8 0 1 0 16 0 a8 8 0 1 0 -16 0",
        "m21 21 -4.3 -4.3"
    )
    val ShoppingBag = listOf(
        "M6 2 3 6 v14 a2 2 0 0 0 2 2 h14 a2 2 0 0 0 2 -2 V6 l-3 -4 Z",
        "M3 6 h18",
        "M16 10 a4 4 0 0 1 -8 0"
    )
    val Smartphone = listOf(
        "M7 2 h10 a2 2 0 0 1 2 2 v16 a2 2 0 0 1 -2 2 h-10 a2 2 0 0 1 -2 -2 v-16 a2 2 0 0 1 2 -2 Z",
        "M12 18 h0.01"
    )
    val Soup = listOf(
        "M12 21 a9 9 0 0 0 9 -9 H3 a9 9 0 0 0 9 9 Z",
        "M7 21 h10",
        "M19.5 12 22 6",
        "M16.25 3 c0.27 0.1 0.8 0.53 0.75 1.36 -0.06 0.83 -0.93 1.2 -1 2.02 -0.05 0.78 0.34 1.24 0.73 1.62",
        "M11.25 3 c0.27 0.1 0.8 0.53 0.74 1.36 -0.05 0.83 -0.93 1.2 -0.98 2.02 -0.06 0.78 0.33 1.24 0.72 1.62",
        "M6.25 3 c0.27 0.1 0.8 0.53 0.75 1.36 -0.06 0.83 -0.93 1.2 -1 2.02 -0.05 0.78 0.34 1.24 0.74 1.62"
    )
    val Star = listOf(
        "M11.525 2.295 a0.53 0.53 0 0 1 0.95 0 l2.31 4.679 a2.123 2.123 0 0 0 1.595 1.16 l5.166 0.756 a0.53 0.53 0 0 1 0.294 0.904 l-3.736 3.638 a2.123 2.123 0 0 0 -0.611 1.878 l0.882 5.14 a0.53 0.53 0 0 1 -0.771 0.56 l-4.618 -2.428 a2.122 2.122 0 0 0 -1.973 0 L6.396 21.01 a0.53 0.53 0 0 1 -0.77 -0.56 l0.881 -5.139 a2.122 2.122 0 0 0 -0.611 -1.879 L2.16 9.795 a0.53 0.53 0 0 1 0.294 -0.906 l5.165 -0.755 a2.122 2.122 0 0 0 1.597 -1.16 z"
    )
    val Store = listOf(
        "m2 7 4.41 -4.41 A2 2 0 0 1 7.83 2 h8.34 a2 2 0 0 1 1.42 0.59 L22 7",
        "M4 12 v8 a2 2 0 0 0 2 2 h12 a2 2 0 0 0 2 -2 v-8",
        "M15 22 v-4 a2 2 0 0 0 -2 -2 h-2 a2 2 0 0 0 -2 2 v4",
        "M2 7 h20",
        "M22 7 v3 a2 2 0 0 1 -2 2 a2.7 2.7 0 0 1 -1.59 -0.63 0.7 0.7 0 0 0 -0.82 0 A2.7 2.7 0 0 1 16 12 a2.7 2.7 0 0 1 -1.59 -0.63 0.7 0.7 0 0 0 -0.82 0 A2.7 2.7 0 0 1 12 12 a2.7 2.7 0 0 1 -1.59 -0.63 0.7 0.7 0 0 0 -0.82 0 A2.7 2.7 0 0 1 8 12 a2.7 2.7 0 0 1 -1.59 -0.63 0.7 0.7 0 0 0 -0.82 0 A2.7 2.7 0 0 1 4 12 a2 2 0 0 1 -2 -2 V7"
    )
    val Trash2 = listOf(
        "M3 6 h18",
        "M19 6 v14 c0 1 -1 2 -2 2 H7 c-1 0 -2 -1 -2 -2 V6",
        "M8 6 V4 c0 -1 1 -2 2 -2 h4 c1 0 2 1 2 2 v2",
        "M10 11 L10 17",
        "M14 11 L14 17"
    )
    val UserRound = listOf(
        "M7 8 a5 5 0 1 0 10 0 a5 5 0 1 0 -10 0",
        "M20 21 a8 8 0 0 0 -16 0"
    )
    val Utensils = listOf(
        "M3 2 v7 c0 1.1 0.9 2 2 2 h4 a2 2 0 0 0 2 -2 V2",
        "M7 2 v20",
        "M21 15 V2 a5 5 0 0 0 -5 5 v6 c0 1.1 0.9 2 2 2 h3 Z m0 0 v7"
    )
    val UtensilsCrossed = listOf(
        "m16 2 -2.3 2.3 a3 3 0 0 0 0 4.2 l1.8 1.8 a3 3 0 0 0 4.2 0 L22 8",
        "M15 15 3.3 3.3 a4.2 4.2 0 0 0 0 6 l7.3 7.3 c0.7 0.7 2 0.7 2.8 0 L15 15 Z m0 0 7 7",
        "m2.1 21.8 6.4 -6.3",
        "m19 5 -7 7"
    )
    val Wallet = listOf(
        "M19 7 V4 a1 1 0 0 0 -1 -1 H5 a2 2 0 0 0 0 4 h15 a1 1 0 0 1 1 1 v4 h-3 a2 2 0 0 0 0 4 h3 a1 1 0 0 0 1 -1 v-2 a1 1 0 0 0 -1 -1",
        "M3 5 v14 a2 2 0 0 0 2 2 h15 a1 1 0 0 0 1 -1 v-4"
    )
    val WifiOff = listOf(
        "M12 20 h0.01",
        "M8.5 16.429 a5 5 0 0 1 7 0",
        "M5 12.859 a10 10 0 0 1 5.17 -2.69",
        "M19 12.859 a10 10 0 0 0 -2.007 -1.523",
        "M2 8.82 a15 15 0 0 1 4.177 -2.643",
        "M22 8.82 a15 15 0 0 0 -11.288 -3.764",
        "m2 2 20 20"
    )
    val X = listOf(
        "M18 6 6 18",
        "m6 6 12 12"
    )
}

object Lucide {
    val ArrowLeft: ImageVector by lazy { lucideIcon("ArrowLeft", LucidePaths.ArrowLeft) }
    val Banknote: ImageVector by lazy { lucideIcon("Banknote", LucidePaths.Banknote) }
    val Bike: ImageVector by lazy { lucideIcon("Bike", LucidePaths.Bike) }
    val CalendarClock: ImageVector by lazy { lucideIcon("CalendarClock", LucidePaths.CalendarClock) }
    val Check: ImageVector by lazy { lucideIcon("Check", LucidePaths.Check) }
    val ChevronDown: ImageVector by lazy { lucideIcon("ChevronDown", LucidePaths.ChevronDown) }
    val ChevronRight: ImageVector by lazy { lucideIcon("ChevronRight", LucidePaths.ChevronRight) }
    val ClipboardList: ImageVector by lazy { lucideIcon("ClipboardList", LucidePaths.ClipboardList) }
    val Clock: ImageVector by lazy { lucideIcon("Clock", LucidePaths.Clock) }
    val Coffee: ImageVector by lazy { lucideIcon("Coffee", LucidePaths.Coffee) }
    val CookingPot: ImageVector by lazy { lucideIcon("CookingPot", LucidePaths.CookingPot) }
    val CreditCard: ImageVector by lazy { lucideIcon("CreditCard", LucidePaths.CreditCard) }
    val Croissant: ImageVector by lazy { lucideIcon("Croissant", LucidePaths.Croissant) }
    val Drumstick: ImageVector by lazy { lucideIcon("Drumstick", LucidePaths.Drumstick) }
    val Eye: ImageVector by lazy { lucideIcon("Eye", LucidePaths.Eye) }
    val EyeOff: ImageVector by lazy { lucideIcon("EyeOff", LucidePaths.EyeOff) }
    val Fish: ImageVector by lazy { lucideIcon("Fish", LucidePaths.Fish) }
    val Flame: ImageVector by lazy { lucideIcon("Flame", LucidePaths.Flame) }
    val HandCoins: ImageVector by lazy { lucideIcon("HandCoins", LucidePaths.HandCoins) }
    val House: ImageVector by lazy { lucideIcon("House", LucidePaths.House) }
    val LocateFixed: ImageVector by lazy { lucideIcon("LocateFixed", LucidePaths.LocateFixed) }
    val Lock: ImageVector by lazy { lucideIcon("Lock", LucidePaths.Lock) }
    val LogOut: ImageVector by lazy { lucideIcon("LogOut", LucidePaths.LogOut) }
    val MapPin: ImageVector by lazy { lucideIcon("MapPin", LucidePaths.MapPin) }
    val MessageCircleWarning: ImageVector by lazy { lucideIcon("MessageCircleWarning", LucidePaths.MessageCircleWarning) }
    val Minus: ImageVector by lazy { lucideIcon("Minus", LucidePaths.Minus) }
    val Navigation: ImageVector by lazy { lucideIcon("Navigation", LucidePaths.Navigation) }
    val Package: ImageVector by lazy { lucideIcon("Package", LucidePaths.Package) }
    val Pencil: ImageVector by lazy { lucideIcon("Pencil", LucidePaths.Pencil) }
    val Phone: ImageVector by lazy { lucideIcon("Phone", LucidePaths.Phone) }
    val Pizza: ImageVector by lazy { lucideIcon("Pizza", LucidePaths.Pizza) }
    val Plus: ImageVector by lazy { lucideIcon("Plus", LucidePaths.Plus) }
    val Receipt: ImageVector by lazy { lucideIcon("Receipt", LucidePaths.Receipt) }
    val RotateCcw: ImageVector by lazy { lucideIcon("RotateCcw", LucidePaths.RotateCcw) }
    val Salad: ImageVector by lazy { lucideIcon("Salad", LucidePaths.Salad) }
    val Sandwich: ImageVector by lazy { lucideIcon("Sandwich", LucidePaths.Sandwich) }
    val Search: ImageVector by lazy { lucideIcon("Search", LucidePaths.Search) }
    val SearchX: ImageVector by lazy { lucideIcon("SearchX", LucidePaths.SearchX) }
    val ShoppingBag: ImageVector by lazy { lucideIcon("ShoppingBag", LucidePaths.ShoppingBag) }
    val Smartphone: ImageVector by lazy { lucideIcon("Smartphone", LucidePaths.Smartphone) }
    val Soup: ImageVector by lazy { lucideIcon("Soup", LucidePaths.Soup) }
    val Star: ImageVector by lazy { lucideIcon("Star", LucidePaths.Star) }
    val Store: ImageVector by lazy { lucideIcon("Store", LucidePaths.Store) }
    val Trash2: ImageVector by lazy { lucideIcon("Trash2", LucidePaths.Trash2) }
    val UserRound: ImageVector by lazy { lucideIcon("UserRound", LucidePaths.UserRound) }
    val Utensils: ImageVector by lazy { lucideIcon("Utensils", LucidePaths.Utensils) }
    val UtensilsCrossed: ImageVector by lazy { lucideIcon("UtensilsCrossed", LucidePaths.UtensilsCrossed) }
    val Wallet: ImageVector by lazy { lucideIcon("Wallet", LucidePaths.Wallet) }
    val WifiOff: ImageVector by lazy { lucideIcon("WifiOff", LucidePaths.WifiOff) }
    val X: ImageVector by lazy { lucideIcon("X", LucidePaths.X) }
}
