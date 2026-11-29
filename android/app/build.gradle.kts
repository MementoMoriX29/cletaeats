import java.util.Properties

// Lee local.properties para inyectar configuración y secretos como BuildConfig fields
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) load(file.inputStream())
}

// Busca primero en -P de Gradle (CI) y después en local.properties
fun config(key: String, default: String): String =
    (project.findProperty(key) as String?) ?: localProperties.getProperty(key) ?: default

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // KSP procesa anotaciones de Room (@Entity, @Dao, @Database)
    // KAPT es incompatible con AGP 9.x built-in Kotlin — KSP 2.x es el reemplazo
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.cletaeats.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cletaeats.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Modo demostración (igual que VITE_DEMO en la web): pagos simulados, sin llamadas ni transferencias reales.
        // Para una instalación real: DEMO=false en local.properties o con -PDEMO=false.
        buildConfigField("boolean", "DEMO", config("DEMO", "true"))
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
            // 10.0.2.2 es el localhost de la computadora vista desde el emulador.
            // En un celular físico usá la IP de tu computadora en la red local (API_BASE_URL_DEBUG).
            buildConfigField("String", "API_BASE_URL", "\"${config("API_BASE_URL_DEBUG", "http://10.0.2.2:3000/api/")}\"")
        }
        release {
            // URL del backend desplegado (HTTPS). Definila en local.properties: API_BASE_URL=https://tu-dominio/api/
            buildConfigField("String", "API_BASE_URL", "\"${config("API_BASE_URL", "https://cletaeats.example.com/api/")}\"")
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true  // Requerido en AGP 9.x para acceder a BuildConfig
    }
}

// AGP 9.x built-in Kotlin: jvmToolchain reemplaza kotlinOptions { jvmTarget }
kotlin {
    jvmToolchain(11)
}

dependencies {
    // Compose BOM — garantiza compatibilidad entre todas las libs de Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    // Los íconos son los de Lucide, como en la web (ui/icons/Lucide.kt): no hace falta material-icons-extended

    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Navigation Compose — manejo de rutas entre pantallas
    implementation(libs.androidx.navigation.compose)

    // ViewModel + StateFlow (patrón Observer)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Retrofit 2.11.0 + Gson — consumo del backend Express.js
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    // Room: el carrito queda guardado en el celular aunque se cierre la app
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)    // KSP genera implementaciones de DAO

    // DataStore Preferences — sesión persistente (reemplaza SharedPreferences)
    implementation(libs.androidx.datastore.preferences)

    // Coroutines — async sin callbacks
    implementation(libs.kotlinx.coroutines.android)

    // Mapa con OpenStreetMap (osmdroid): sin llave de API, como en la web
    implementation(libs.osmdroid)
    // Ubicación del celular (Fused Location Provider) para "Mi ubicación"
    implementation(libs.play.services.location)

    // Coil — fotos de los restaurantes y de los platos
    implementation(libs.coil.compose)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
