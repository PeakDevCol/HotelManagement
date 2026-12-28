import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleGmsGoogleServices)
}

/*
 * RNF-19: one flavor per Firebase project, each with its google-services.json in src/<flavor>/.
 * The files are secrets kept out of the repo. A build without its file, like CI, still compiles,
 * and the app starts with Firebase disabled, as the desktop app does.
 */
googleServices {
    missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN
}

fun firebaseConfigured(flavor: String): String = file("src/$flavor/google-services.json").exists().toString()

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
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt() }
    }

    defaultConfig {
        // Must match the Android app registered in Firebase, or google-services.json does not apply.
        applicationId = "com.peakdevcol.project.hotelmanagement"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = providers.gradleProperty("app.versionCode").get().toInt()
        versionName = providers.gradleProperty("app.versionName").get()
    }
    flavorDimensions += "environment"
    productFlavors {
        // Android Studio opens on dev, so a build from the IDE never writes on the hotel's data.
        create("dev") {
            dimension = "environment"
            isDefault = true
            // Must match the Android app registered in the dev project; installs next to the hotel's app.
            applicationIdSuffix = ".dev"
            buildConfigField("boolean", "DEVELOPMENT", "true")
            buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseConfigured("dev"))
        }
        create("prod") {
            dimension = "environment"
            buildConfigField("boolean", "DEVELOPMENT", "false")
            buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseConfigured("prod"))
        }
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
        // Decision 4A of 2026-12-09: the tests use this APK too. R8 shrinks and optimizes the code,
        // which Compose needs to run smoothly on a modest phone; a debug APK runs without it.
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
