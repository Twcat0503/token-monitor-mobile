import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.detekt)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootDir.resolve("config/detekt/detekt.yml"))
}

// Where the release key is and how to open it (docs/RELEASING.md, "Signing key"); never in the repository.
val releaseKey: Properties? =
    providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties")).asText.orNull
        ?.let { text -> Properties().apply { load(text.reader()) } }

fun Properties.required(name: String): String =
    getProperty(name)?.takeIf { it.isNotBlank() } ?: throw GradleException("keystore.properties has no $name")

android {
    namespace = "tokenmonitor.mobile"
    // Compose UI 1.13 requires compiling against API 37.1 or later.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.twcat0503.tokenmonitor"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0-dev"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        releaseKey?.let { key ->
            create("release") {
                storeFile = rootProject.file(key.required("storeFile"))
                storePassword = key.required("storePassword")
                keyAlias = key.required("keyAlias")
                // A PKCS12 keystore, keytool's default, has one password for both.
                keyPassword = key.getProperty("keyPassword") ?: storePassword
                // Version 3 signatures allow changing the key later on Android 9 and newer.
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            // Without a key, as in CI, the build ends in an unsigned APK.
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        // AppLog gates debug logging on BuildConfig.DEBUG so release builds compile it out.
        buildConfig = true
    }

    // The list of dependencies AGP can embed is encrypted for Google Play; nobody else can read it.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // Lists en and zh-TW for Android 13+ per-app language settings (system settings and the in-app picker).
    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.work.runtime)
    debugImplementation(libs.androidx.compose.ui.tooling)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlin.test.junit)
    detektPlugins(libs.detekt.ktlint.wrapper)
}
