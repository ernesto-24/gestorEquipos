import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    // Firebase: lee app/google-services.json
    alias(libs.plugins.google.services)
}

// La API key de SQLite Cloud va en local.properties (no se sube a GitHub):
//   SQLITECLOUD_API_KEY=tu_key
val propiedadesLocales = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

// Datos de la llave de firma. Viven en keystore.properties (fuera de git), nunca en este archivo:
//   storeFile=C:/Claves/gestorequipos/upload-keystore.jks
//   storePassword=...
//   keyAlias=upload
//   keyPassword=...
val propiedadesFirma = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "com.example.gestorequipos"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.gestorequipos"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "SQLITECLOUD_API_KEY",
            "\"${propiedadesLocales.getProperty("SQLITECLOUD_API_KEY", "")}\""
        )
    }

    signingConfigs {
        create("release") {
            // Sin keystore.properties (por ejemplo en la PC de un compañero) no se firma, pero compila igual.
            if (propiedadesFirma.isNotEmpty()) {
                storeFile = rootProject.file(propiedadesFirma.getProperty("storeFile"))
                storePassword = propiedadesFirma.getProperty("storePassword")
                keyAlias = propiedadesFirma.getProperty("keyAlias")
                keyPassword = propiedadesFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (propiedadesFirma.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
            // R8 solo optimiza las bibliotecas (androidx, kotlin). El código de la app no se renombra,
            // así Gson sigue leyendo los DTO de SQLite Cloud por el nombre de sus campos.
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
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
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // Firebase Authentication. El BoM fija versiones compatibles entre sí (firebase-auth no lleva versión).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // .await() sobre las tareas (Task) de Firebase dentro de corrutinas
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}