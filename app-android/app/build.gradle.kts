plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// URL del backend (Vercel). Se cambia con -Ppasanaku.backend=https://... al compilar.
val backendUrl = (project.findProperty("pasanaku.backend") as String?) ?: "https://pasanaku-chi.vercel.app"
val backendHost = backendUrl.substringAfter("://").substringBefore("/")

android {
    namespace = "com.codealchemist.pasanaku"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.codealchemist.pasanaku"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BACKEND_URL", "\"$backendUrl\"")
        manifestPlaceholders["backendHost"] = backendHost
    }

    // Firma de release: la llave y las contraseñas llegan por variables de entorno y nunca entran al repo:
    // ORG_GRADLE_PROJECT_pasanakuKeystore, ..._pasanakuStorePassword, ..._pasanakuKeyPassword.
    val keystore = project.findProperty("pasanakuKeystore") as String?
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = project.findProperty("pasanakuStorePassword") as String?
                keyAlias = "pasanaku"
                keyPassword = project.findProperty("pasanakuKeyPassword") as String?
            }
        }
    }

    buildTypes {
        release {
            // Sin minificar: R8 puede quitar clases que la librería de la wallet usa por reflexión.
            isMinifyEnabled = false
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.multimult)
    implementation(libs.seeker.connect)
    implementation(libs.seeker.connect.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
