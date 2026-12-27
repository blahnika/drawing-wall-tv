// Scanner, storage and web server. No Android imports, so it is tested on the Mac.
plugins {
    id("org.jetbrains.kotlin.jvm")
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    api("org.nanohttpd:nanohttpd:2.3.1")   // WallServer extends NanoHTTPD, so :app needs it too
    implementation("com.google.zxing:core:3.5.3")
    // Android supplies org.json, and :app supplies the Android build of OpenCV.
    // Both have the same Java API as these desktop versions.
    compileOnly("org.json:json:20240303")
    compileOnly("org.openpnp:opencv:4.9.0-0")
    testImplementation("org.json:json:20240303")
    testImplementation("org.openpnp:opencv:4.9.0-0")
    testImplementation("junit:junit:4.13.2")
}
tasks.test { testLogging { events("passed", "failed"); showStandardStreams = true } }

// Runs the same server on the Mac: ./gradlew :core:runDesktop
tasks.register<JavaExec>("runDesktop") {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.drawingwall.DesktopMainKt")
    args(rootProject.file("app/src/main/assets").path, layout.buildDirectory.dir("desktop-data").get().asFile.path)
}
