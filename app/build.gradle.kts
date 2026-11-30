plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val releaseSigningReady = listOf(
    "TATA_SIGNING_STORE_FILE",
    "TATA_SIGNING_STORE_PASSWORD",
    "TATA_SIGNING_KEY_ALIAS",
    "TATA_SIGNING_KEY_PASSWORD"
).all { !System.getenv(it).isNullOrBlank() }

android {
    namespace = "com.harmanibike.voiceo3"
    compileSdk = 34
    ndkVersion = "27.2.12479018"

    defaultConfig {
        applicationId = "com.harmanibike.voiceo3"
        minSdk = 26
        targetSdk = 34
        versionCode = 8
        versionName = "2.4.2"
        ndk {
            abiFilters += "arm64-v8a"
        }
        externalNativeBuild {
            cmake {
                arguments += listOf("-DANDROID_STL=c++_static")
            }
        }
    }

    signingConfigs {
        create("release") {
            if (releaseSigningReady) {
                storeFile = file(System.getenv("TATA_SIGNING_STORE_FILE")!!)
                storePassword = System.getenv("TATA_SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("TATA_SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("TATA_SIGNING_KEY_PASSWORD")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            if (releaseSigningReady) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    // Full SQLite database encryption; native library supports arm64-v8a and Android API 23+.
    implementation("net.zetetic:sqlcipher-android:4.13.0@aar")
    implementation("androidx.sqlite:sqlite:2.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jsoup:jsoup:1.18.3")
    // Material Design 3 components for the existing lightweight Android Views UI.
    implementation("com.google.android.material:material:1.12.0")
    testImplementation("junit:junit:4.13.2")
    // Real org.json implementation for local JVM unit tests; Android runtime uses platform org.json.
    testImplementation("org.json:json:20240303")
}
