import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        val text = keystorePropertiesFile.readText(Charsets.UTF_8).removePrefix("\uFEFF")
        load(text.reader())
    }
}

fun keystoreProp(name: String): String? =
    keystoreProperties.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }

val releaseStoreFile: File? = keystoreProp("storeFile")?.let { path ->
    val candidate = File(path)
    if (candidate.isAbsolute) candidate else rootProject.file(path)
}
val releaseStorePassword = keystoreProp("storePassword")
val releaseKeyAlias = keystoreProp("keyAlias")
val releaseKeyPassword = keystoreProp("keyPassword")
val hasValidReleaseSigning = keystorePropertiesFile.exists() &&
    releaseStoreFile != null &&
    releaseStoreFile.exists() &&
    releaseStorePassword != null &&
    releaseKeyAlias != null &&
    releaseKeyPassword != null

val releaseTaskRequested = gradle.startParameter.taskNames.any {
    val lower = it.lowercase()
    lower.contains("assemblerelease") || lower.contains("bundlerelease") || lower.contains("packagerelease")
}

if (hasValidReleaseSigning) {
    logger.lifecycle("Release signing configured from ${keystorePropertiesFile.name} (alias=$releaseKeyAlias, store=${releaseStoreFile!!.absolutePath})")
} else {
    val reason = when {
        !keystorePropertiesFile.exists() -> "missing ${keystorePropertiesFile.absolutePath}"
        releaseStoreFile == null -> "missing 'storeFile' in keystore.properties"
        !releaseStoreFile.exists() -> "keystore file not found at ${releaseStoreFile.absolutePath}"
        releaseStorePassword == null -> "missing 'storePassword' in keystore.properties"
        releaseKeyAlias == null -> "missing 'keyAlias' in keystore.properties"
        else -> "missing 'keyPassword' in keystore.properties"
    }
    if (releaseTaskRequested) {
        throw org.gradle.api.GradleException("Release signing is not configured ($reason). Refusing to build an unsigned release APK.")
    } else {
        logger.warn("Release signing disabled ($reason).")
    }
}

android {
    namespace = "com.example.app11"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.app11"
        minSdk = 26
        targetSdk = 37
        versionCode = 4
        versionName = "1.31"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (hasValidReleaseSigning) {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // Классический R8: новый блок optimization { enable = true; packageScope = ... }
            // в AGP 9.4.1 давал IllegalAccessError на kotlin.collections (release падал
            // при старте), поэтому используем проверенный isMinifyEnabled + shrinkResources.
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasValidReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-opt-in=androidx.compose.ui.text.ExperimentalTextApi")
    }
}

// Release не тащит нативные библиотеки под эмуляторные ABI x86/x86_64: libsqlcipher
// весит ~2 МБ на каждую ABI, а на реальных телефонах нужны только ARM (arm64-v8a и
// armeabi-v7a). Debug собирается со всеми ABI, иначе не запустится на эмуляторе.
androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.packaging.jniLibs.excludes.addAll("lib/x86/**", "lib/x86_64/**")
    }
}

// Старые схемы Room (app/schemas/*.json) оставлены как эталон для миграций:
// SQLDelight-схема и .sqm-миграции в :shared повторяют их 1:1 (см. MigrationFromRoomTest).

dependencies {
    implementation(project(":shared"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.koin.core)
    implementation(libs.koin.android)
    // shared-модели и GameClock используют kotlinx.datetime (java.time в commonMain нельзя)
    implementation(libs.kotlinx.datetime)

    implementation("net.zetetic:sqlcipher-android:4.22.0@aar")
    implementation("androidx.sqlite:sqlite:2.7.0")

    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation("androidx.work:work-runtime-ktx:2.9.1")
}