import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) load(f.inputStream())
}

fun prop(name: String, default: String = ""): String =
    (localProps.getProperty(name) ?: System.getenv(name) ?: default)

android {
    namespace = "com.catalyst.ai"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.catalyst.allinone"
        minSdk = 24
        targetSdk = 36
        versionCode = 40
        versionName = "3.9.14"

        // KEAMANAN: Jangan pernah memasukkan GEMINI_API_KEY / WEBHOOK_URL / WEBHOOK_SECRET ke BuildConfig
        // agar kredensial pribadi tidak pernah tertanam di dalam classes.dex APK yang dipublikasikan.


        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Kredensial signing dibaca dari local.properties / environment (jangan di-hardcode).
    // Lihat local.properties.example untuk daftar key-nya.
    val releaseStoreFile = prop("RELEASE_STORE_FILE", "release.keystore")
    val releaseStorePassword = prop("RELEASE_STORE_PASSWORD")
    val releaseKeyAlias = prop("RELEASE_KEY_ALIAS", "catatkeuangan")
    val releaseKeyPassword = prop("RELEASE_KEY_PASSWORD")
    val hasReleaseSigning = releaseStorePassword.isNotBlank() && releaseKeyPassword.isNotBlank()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file("${rootProject.projectDir}/$releaseStoreFile")
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Hanya pasang signing kalau kredensial tersedia. Tanpa itu, release tetap
            // bisa di-build (unsigned) — isi local.properties untuk menghasilkan APK ter-tandatangan.
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    applicationVariants.all {
        val variant = this
        variant.outputs.all {
            val output = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output.outputFileName = "Catalyst-${variant.buildType.name}.apk"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Lokasi ekspor skema Room (dipakai untuk menulis migration manual ke depan).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Compose
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // CameraX
    val cameraxVersion = "1.3.4"
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    // Room
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Networking
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Coil image
    implementation("io.coil-kt:coil-compose:2.6.0")

    // QR: generate (ZXing) + scan (ML Kit barcode)
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Unit testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
}


// Otomatis sync apps-script/Code.gs ke assets sebelum build
val syncAppsScript = tasks.register<Copy>("syncAppsScript") {
    from("${rootProject.projectDir}/../apps-script") {
        include("Code.gs")
        rename("Code.gs", "code.gs")
    }
    into("${projectDir}/src/main/assets")
}

tasks.named("preBuild") {
    dependsOn(syncAppsScript)
}
