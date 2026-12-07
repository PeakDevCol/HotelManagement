import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// google-services.json is a secret kept out of the repo. Builds without it, like CI, still
// compile, and the app starts with Firebase disabled, as the desktop app does.
val firebaseConfigured = file("google-services.json").exists()
if (firebaseConfigured) {
    apply(plugin = libs.plugins.googleGmsGoogleServices.get().pluginId)
}

/*
 * Decision of 2026-11-17: the production APK is signed with a key a person creates, with its own
 * password, kept out of the repo. androidApp/keystore.properties (gitignored, see the .example)
 * says where it is. Without the file the release APK is built unsigned, as in CI.
 */
val keystoreProperties = file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

android {
    namespace = "com.peakdevcol.project.hotelmanagement.android"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        // Must match the Android app registered in Firebase, or google-services.json does not apply.
        applicationId = "com.peakdevcol.project.hotelmanagement"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = providers.gradleProperty("app.versionCode").get().toInt()
        versionName = providers.gradleProperty("app.versionName").get()
        buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseConfigured.toString())
    }
    buildFeatures {
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        keystoreProperties?.let { properties ->
            create("production") {
                fun required(name: String): String =
                    properties.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }
                        ?: throw GradleException("androidApp/keystore.properties: '$name' is missing")
                storeFile = file(required("storeFile"))
                storePassword = required("storePassword")
                keyAlias = required("keyAlias")
                keyPassword = required("keyPassword")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("production")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.uiToolingPreview)
}
