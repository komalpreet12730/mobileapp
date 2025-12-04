plugins {
    alias(libs.plugins.android.application)

    // Firebase Google Services
    id("com.google.gms.google-services")
}

val room_version = "2.6.1"

android {
    namespace = "com.example.projectapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.projectapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // Version catalog dependencies
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // For HTTP multipart upload
    implementation("com.squareup.okhttp3:okhttp:4.10.0")

    // For JSON parsing (simple)
    implementation("com.google.code.gson:gson:2.10.1")

    // Glide already present; used to load images
    implementation("com.github.bumptech.glide:glide:4.15.1")
    annotationProcessor("com.github.bumptech.glide:compiler:4.15.1")

    implementation(platform("com.google.firebase:firebase-bom:34.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")

    // -----------------------------
    // Glide (Java + XML-based UI)
    // -----------------------------
    implementation("com.github.bumptech.glide:glide:4.15.1")
    annotationProcessor("com.github.bumptech.glide:compiler:4.15.1")

    // ---------- Room (added) ----------
    implementation("androidx.room:room-runtime:$room_version")
    annotationProcessor("androidx.room:room-compiler:$room_version") // use kapt if using Kotlin
    implementation("androidx.room:room-ktx:$room_version")
    // ----------------------------------
}
