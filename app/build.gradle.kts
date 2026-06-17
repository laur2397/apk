plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.research.moneromobile"
    compileSdk = 34

    defaultConfig {
        // Pachet nou/distinct, ca sa evitam conflictul cu o instalare anterioara
        // ramasa inregistrata pe telefon (ex. alt profil de utilizator).
        applicationId = "com.research.monerominer"
        minSdk = 26          // Android 8.0 — necesar pentru foreground services moderne
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // Suportam ARM pe 64 si 32 de biti, ca APK-ul sa se instaleze pe (aproape) orice telefon.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        // Permite ca binarul XMRig (impachetat ca lib*.so) sa NU fie comprimat,
        // ca sa poata fi executat din nativeLibraryDir.
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    // Ofera androidx.lifecycle.compose.collectAsStateWithLifecycle (folosit in DashboardScreen).
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.activity:activity-compose:1.9.0")

    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Apeluri HTTP catre API-ul local al XMRig (citire hashrate in timp real).
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
