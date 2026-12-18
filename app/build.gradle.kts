import java.util.Properties
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.timecard"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.example.timecard"
        minSdk = 24
        targetSdk = 36
        versionCode = 193
        versionName = "4.0.25"
    }

    val localProperties = Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { localProperties.load(it) }
    }

    signingConfigs {
        create("release") {
            storeFile = file("${rootProject.projectDir}/keystore.jks")
            storePassword = System.getenv("RELEASE_STORE_PASSWORD") ?: localProperties.getProperty("release.storePassword")
            keyAlias = System.getenv("RELEASE_KEY_ALIAS") ?: localProperties.getProperty("release.keyAlias")
            keyPassword = System.getenv("RELEASE_KEY_PASSWORD") ?: localProperties.getProperty("release.keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false  // R8 breaks Compose recomposition — do not re-enable
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            // Android SDK stub methods (Settings.Secure, Log, etc.) return default
            // values instead of throwing "not mocked" — needed to construct
            // AndroidViewModel subclasses in plain JVM unit tests without Robolectric.
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    // Include java.nio.file for atomic timecard replacement on API 24-25.
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-text-google-fonts")

    // KKC navbar mirror — same Haze version as KKCSheetTracker (keep in sync)
    implementation("dev.chrisbanes.haze:haze:2.3.0")
    implementation("dev.chrisbanes.haze:haze-blur:2.3.0")

    // Activity + Lifecycle
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    // Gson (backward compat with existing JSON format)
    implementation("com.google.code.gson:gson:2.15.0")

    // DocumentFile for SAF
    implementation("androidx.documentfile:documentfile:1.1.0")

    // Core KTX
    implementation("androidx.core:core-ktx:1.20.0")

    // WorkManager for background notifications
    implementation("androidx.work:work-runtime-ktx:2.12.0")

    // Media3 (ExoPlayer) for reliable transparent webm playback
    val media3Version = "1.11.1"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")

    constraints {
        // Media3 still requests 33.3.1-android, affected by CVE-2026-102554.
        implementation("com.google.guava:guava:33.8.0-android")
    }

    // Debug tooling
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
