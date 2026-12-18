plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.koda.daw"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.koda.daw"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++20"
                arguments += "-DANDROID_STL=c++_shared"
            }
        }
    }
    // A fixed debug key so every CI build has the same signature and installs as
    // an update over the previous one. This key is public (it is in the repo):
    // never use it for a release build.
    signingConfigs {
        getByName("debug") {
            storeFile = file("koda-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildFeatures {
        compose = true
        prefab = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}
dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:project"))
    implementation(project(":core:timeline"))
    implementation(project(":core:midi"))
    implementation(project(":audio:engine"))
    implementation(project(":importer:flp"))
    implementation(project(":importer:flm"))
    implementation(project(":importer:midi"))
    implementation(project(":storage"))
    implementation("com.google.oboe:oboe:1.9.3")
    implementation("androidx.activity:activity-compose:1.10.1")
    val composeBom = platform("androidx.compose:compose-bom:2025.08.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
