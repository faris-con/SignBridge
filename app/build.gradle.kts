import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

/** Reads supabase.properties in the project root, or a -P property; empty when neither exists. */
fun supabaseSetting(key: String, property: String): String {
    val file = rootProject.file("supabase.properties")
    val fromFile = if (file.exists()) {
        Properties().apply { file.inputStream().use { load(it) } }.getProperty(key)
    } else {
        null
    }
    val value = fromFile ?: (project.findProperty(property) as String?)
    return (value ?: "").trim()
}

android {
    namespace = "com.signbridge.app"
    compileSdk = 34

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.signbridge.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "1.1"

        // The Supabase project is not part of the source. It is read at build time from
        // supabase.properties in the project root (or -Psupabase.url / -Psupabase.anonKey)
        // and lands in BuildConfig. A build without it still runs, with accounts turned off.
        buildConfigField("String", "SUPABASE_URL", "\"" + supabaseSetting("SUPABASE_URL", "supabase.url") + "\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"" + supabaseSetting("SUPABASE_ANON_KEY", "supabase.anonKey") + "\"")
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging {
        resources.excludes += setOf("META-INF/*.kotlin_module", "META-INF/DEPENDENCIES")
        jniLibs.useLegacyPackaging = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.mediapipe:tasks-vision:0.10.14")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core:1.5.0")
}
