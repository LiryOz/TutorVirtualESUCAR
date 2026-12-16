import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // KSP genera el codigo de Room (DAO y base de datos) en tiempo de compilacion
    alias(libs.plugins.ksp)
}

// Datos de la firma del APK (3.3.1). Ver keystore.properties en la raiz del proyecto.
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

// Direccion del backend (tutor.api.url en gradle.properties).
// En esta version la app usa siempre el servidor de Render y no se puede cambiar desde la app.
val urlBackend = (project.findProperty("tutor.api.url") as String?) ?: "http://10.0.2.2:8080/"

android {
    namespace = "cl.duoc.tutorvirtual"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.tutorvirtual"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "API_BASE_URL", "\"$urlBackend\"")
    }

    signingConfigs {
        create("release") {
            storeFile = propiedadesFirma.getProperty("storeFile")?.let { rootProject.file(it) }
            storePassword = propiedadesFirma.getProperty("storePassword")
            keyAlias = propiedadesFirma.getProperty("keyAlias")
            keyPassword = propiedadesFirma.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            // Cobertura de pruebas unitarias: ./gradlew createDebugUnitTestCoverageReport
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            // Sin ofuscar/reducir el codigo: mas simple para un prototipo (MVP).
            // (El bloque "optimization { packageScope }" de la plantilla requiere AGP 9.4+)
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)   // 2.2.1 Window Size Classes
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)     // 2.3.x ViewModel + StateFlow
    implementation(libs.androidx.navigation.compose)              // 2.2.3 NavHost / NavController
    implementation(libs.androidx.room.runtime)                    // 2.5.1 Room (SQLite)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)           // 2.4.1 DataStore
    implementation(libs.retrofit)                                 // 3.1.2 API REST
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.coil.compose)                             // Coil: carga de imagenes (foto de perfil)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
