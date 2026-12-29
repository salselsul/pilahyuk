plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.pilahyuk"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.pilahyuk"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // Konfigurasi optimasi R8 dinonaktifkan sementara
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11

        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {

    // Android Libraries
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    // Play Services Location
    implementation("com.google.android.gms:play-services-location:21.3.0")

    implementation("io.github.jan-tennert.supabase:postgrest-kt")

    // TensorFlow Lite
    implementation("org.tensorflow:tensorflow-lite:2.16.1")

    // CameraX
    val cameraVersion = "1.3.4"
    implementation("androidx.camera:camera-core:$cameraVersion")
    implementation("androidx.camera:camera-camera2:$cameraVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraVersion")
    implementation("androidx.camera:camera-view:$cameraVersion")

    // Supabase SDK
    implementation(
        platform("io.github.jan-tennert.supabase:bom:3.5.0")
    )

    // Supabase Authentication
    implementation("io.github.jan-tennert.supabase:auth-kt")

    // Ktor HTTP Client
    implementation("io.ktor:ktor-client-android:3.0.3")

    // Image Cropper untuk foto profil
    implementation("com.vanniktech:android-image-cropper:4.7.0")

    implementation("com.github.yalantis:ucrop:2.2.8")

    // Core Library Desugaring
    coreLibraryDesugaring(
        "com.android.tools:desugar_jdk_libs:2.1.5"
    )

    // Unit Testing
    testImplementation(libs.junit)

    // Instrumentation Testing
    androidTestImplementation(
        libs.androidx.espresso.core
    )

    androidTestImplementation(
        libs.androidx.junit
    )
}
