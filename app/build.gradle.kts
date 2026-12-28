import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.drawingwall"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.drawingwall.tv"
        minSdk = 25
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
    }
    // The release key stays outside the repo. Without it, the release APK is built unsigned.
    val signing = File(System.getProperty("user.home"), ".drawing-wall-signing/signing.properties")
    if (signing.isFile) {
        val p = Properties().apply { signing.inputStream().use { load(it) } }
        signingConfigs.create("release") {
            storeFile = File(p.getProperty("storeFile"))
            storePassword = p.getProperty("storePassword")
            keyAlias = p.getProperty("keyAlias")
            keyPassword = p.getProperty("keyPassword")
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging { resources.excludes += "META-INF/*" }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    // 4.12 to 4.14 crash on the Apple silicon TV emulator. 4.11 supports 16 KB devices except for its
    // libc++_shared.so, so src/main/jniLibs replaces that file with the one from OpenCV 4.12.
    implementation("org.opencv:opencv:4.11.0")
}
