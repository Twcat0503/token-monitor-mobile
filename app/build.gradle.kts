import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuiltArtifactsLoader
import groovy.json.JsonOutput
import java.security.MessageDigest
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

// The GitHub repository whose releases this key signs, `owner/name`. Only builds that have it can update themselves.
val updateRepository: String = releaseKey?.getProperty("repository").orEmpty().trim().also {
    if (it.isNotEmpty() && !Regex("[A-Za-z0-9-]+/[A-Za-z0-9._-]+").matches(it)) {
        throw GradleException("repository in keystore.properties is not of the form owner/name")
    }
}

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
        versionName = "0.1.0-rc.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "UPDATE_REPOSITORY", "\"\"")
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
            buildConfigField("String", "UPDATE_REPOSITORY", "\"$updateRepository\"")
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

/** Puts the files of a release (docs/RELEASING.md, "Publish") in one folder: APK, checksum and `update.json`. */
abstract class ReleaseFiles : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val apkFolder: DirectoryProperty

    @get:Internal
    abstract val apkLoader: Property<BuiltArtifactsLoader>

    @get:Input
    abstract val signed: Property<Boolean>

    @get:Input
    abstract val repository: Property<String>

    @get:Input
    abstract val minSdk: Property<Int>

    /** `<versionName>.en.txt` and `<versionName>.zh-TW.txt`, so notes of an earlier version cannot slip in. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val notesFolder: DirectoryProperty

    @get:OutputDirectory
    abstract val target: DirectoryProperty

    @TaskAction
    fun write() {
        if (!signed.get()) throw GradleException("A release needs the signing key: keystore.properties is missing")
        if (repository.get().isEmpty()) throw GradleException("keystore.properties has no repository to update from")
        val built = checkNotNull(apkLoader.get().load(apkFolder.get())) { "no APK was built" }.elements.single()
        val version = checkNotNull(built.versionName)
        val notes = listOf("en", "zh-TW").associateWith { language ->
            val file = notesFolder.file("$version.$language.txt").get().asFile
            if (!file.isFile) throw GradleException("Release notes are missing: ${file.name}")
            file.readText().trim()
        }
        val folder = target.get().asFile
        folder.listFiles()?.forEach { it.delete() }
        val apk = File(built.outputFile).copyTo(File(folder, "token-monitor-mobile-$version.apk"))
        val sha256 = MessageDigest.getInstance("SHA-256").digest(apk.readBytes()).joinToString("") { "%02x".format(it) }
        File(folder, "${apk.name}.sha256").writeText("$sha256  ${apk.name}\n")
        val update = mapOf(
            "format" to 1,
            "versionCode" to built.versionCode,
            "versionName" to version,
            "minSdk" to minSdk.get(),
            "apk" to mapOf("name" to apk.name, "bytes" to apk.length(), "sha256" to sha256),
            "notes" to notes,
        )
        File(folder, "update.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(update)) + "\n")
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        tasks.register<ReleaseFiles>("releaseFiles") {
            group = "build"
            description = "Builds the signed APK and writes it with its checksum and update.json to build/release."
            apkFolder = variant.artifacts.get(SingleArtifact.APK)
            apkLoader = variant.artifacts.getBuiltArtifactsLoader()
            signed = releaseKey != null
            repository = updateRepository
            minSdk = variant.minSdk.apiLevel
            notesFolder = rootProject.layout.projectDirectory.dir("docs/release-notes")
            target = layout.buildDirectory.dir("release")
        }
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
