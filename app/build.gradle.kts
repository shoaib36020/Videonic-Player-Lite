plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
val uploadStoreFile = providers.gradleProperty("VIDEONIC_UPLOAD_STORE_FILE")
    .orElse(providers.environmentVariable("VIDEONIC_UPLOAD_STORE_FILE"))
val uploadStorePassword = providers.gradleProperty("VIDEONIC_UPLOAD_STORE_PASSWORD")
    .orElse(providers.environmentVariable("VIDEONIC_UPLOAD_STORE_PASSWORD"))
val uploadKeyAlias = providers.gradleProperty("VIDEONIC_UPLOAD_KEY_ALIAS")
    .orElse(providers.environmentVariable("VIDEONIC_UPLOAD_KEY_ALIAS"))
val uploadKeyPassword = providers.gradleProperty("VIDEONIC_UPLOAD_KEY_PASSWORD")
    .orElse(providers.environmentVariable("VIDEONIC_UPLOAD_KEY_PASSWORD"))
android {
    namespace = "com.videonic.lite"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.videonic.lite"
        minSdk = 26
        targetSdk = 36
        versionCode = 9
        versionName = "1.9.0"
    }
   
buildTypes {
    release {
        if (uploadStoreFile.orNull != null) signingConfig = signingConfigs.create("release") {
            storeFile = uploadStoreFile.orNull?.let { file(it) }
            storePassword = uploadStorePassword.orNull
            keyAlias = uploadKeyAlias.orNull
            keyPassword = uploadKeyPassword.orNull
        }
        isMinifyEnabled = true
        isShrinkResources = true

        ndk {
            debugSymbolLevel = "FULL"
        }

        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
}

    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {

    val composeBom = platform("androidx.compose:compose-bom:2025.04.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.media3:media3-exoplayer:1.6.1")
    implementation("androidx.media3:media3-ui:1.6.1")
    implementation("androidx.media3:media3-session:1.6.1")
    implementation("androidx.media3:media3-common:1.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.4")
    implementation("com.google.android.gms:play-services-ads:24.9.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
