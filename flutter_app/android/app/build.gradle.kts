import java.util.Properties

plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

android {
    namespace = "io.github.mazengomaa.attendance_host"
    compileSdk = flutter.compileSdkVersion
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "io.github.mazengomaa.attendance_host"
        // You can update the following values to match your application needs.
        // For more information, see: https://flutter.dev/to/review-gradle-config.
        minSdk = flutter.minSdkVersion
        targetSdk = flutter.targetSdkVersion
        // Uses the version code from pubspec.yaml. When using split APKs, 1000 * ABI_VERSION
        // is added automatically by Flutter. (https://developer.android.com/studio/build/configure-apk-splits#configure-APK-versions)
        // You can force using the value of versionCode by specifying the `-P force-version-code-ignoring-abi=true`
        // flag during build.
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    // One fixed release key for every build, so each new APK installs over the
    // previous one. The key is never in git: it comes from android/key.properties
    // (git-ignored; storeFile, storePassword, keyAlias, keyPassword) on a dev PC,
    // or from the ANDROID_KEYSTORE_* environment variables that CI fills from
    // repo secrets. Without either, builds fall back to the local debug key.
    val keyProps = Properties().apply {
        val f = rootProject.file("key.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun keyValue(prop: String, env: String): String? =
        keyProps.getProperty(prop) ?: System.getenv(env)
    val releaseStore = keyValue("storeFile", "ANDROID_KEYSTORE_PATH")

    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = keyValue("storePassword", "ANDROID_KEYSTORE_PASSWORD")
                keyAlias = keyValue("keyAlias", "ANDROID_KEY_ALIAS")
                keyPassword = keyValue("keyPassword", "ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        val signing = if (releaseStore != null) signingConfigs.getByName("release")
                      else signingConfigs.getByName("debug")
        debug {
            signingConfig = signing
        }
        release {
            signingConfig = signing
        }
    }

    // cloudflared ships as jniLibs/<abi>/libcloudflared.so. Legacy packaging
    // extracts it to nativeLibraryDir on install, the one location Android
    // allows an app to execute its own binary from.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}
