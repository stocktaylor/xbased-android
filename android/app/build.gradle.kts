// The app packs the native libraries tools/android/build.sh puts in
// src/main/jniLibs, SDL's Java from the same checkout the library is built
// from (deps/SDL3), and the dashboard's files as assets.
plugins {
  id("com.android.application")
}

val repo = rootDir.parentFile
val resources = tasks.register<Sync>("xbasedAssets") {
  into(layout.buildDirectory.dir("generated/xbasedAssets"))
  from("$repo/native/app/ui/fonts") { into("res/fonts") }
  from("$repo/mods") { into("res/mods") }
  from("$repo/cheats") { into("res/cheats") }
  from("$repo/shaders") { into("res/shaders") }
}

android {
  namespace = "org.xbasedport.android"
  compileSdk = 36
  buildToolsVersion = "36.1.0"

  defaultConfig {
    applicationId = "org.xbasedport.android"
    minSdk = 30
    targetSdk = 36
    versionCode = 1
    versionName = "1.3.1-port"
    ndk { abiFilters += "arm64-v8a" }
  }

  sourceSets["main"].java.srcDir("$repo/../deps/SDL3/android-project/app/src/main/java")
  sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/xbasedAssets"))
}

tasks.named("preBuild") { dependsOn(resources) }
