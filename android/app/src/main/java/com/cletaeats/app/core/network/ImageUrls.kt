package com.cletaeats.app.core.network

import com.cletaeats.app.BuildConfig

/**
 * Las fotos vienen como ruta del mismo servidor ("/api/uploads/<uuid>.webp").
 * Se completan con el origen del backend (API_BASE_URL sin "/api/").
 */
private val backendOrigin: String = BuildConfig.API_BASE_URL.trimEnd('/').removeSuffix("/api")

fun imageUrl(path: String?): String? = when {
    path.isNullOrBlank() -> null
    path.startsWith("https://") || path.startsWith("http://") -> path
    path.startsWith("/") -> backendOrigin + path
    else -> null
}
