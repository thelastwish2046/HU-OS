import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    compileSdk = 35
    namespace = "com.andrerinas.openheadunit"

    buildFeatures {
        buildConfig = true
    }

    // Enable native CMake build automatically when NDK/CMake are present in the Android SDK;
    // falls back cleanly to standard Android USB + AudioTrack when NDK is absent.
    val sdkDirPath = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT") ?: ""
    val hasNdkAndCmake = sdkDirPath.isNotEmpty() &&
        file("$sdkDirPath/ndk").listFiles()?.any { it.isDirectory } == true &&
        file("$sdkDirPath/cmake").listFiles()?.any { it.isDirectory } == true

    if (hasNdkAndCmake) {
        externalNativeBuild {
            cmake {
                path("src/main/cpp/CMakeLists.txt")
            }
        }
    }

    defaultConfig {
        applicationId = "com.headunitlite.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        setProperty("archivesBaseName", "HU_OS_${versionName}")

        buildConfigField("String", "AVAILABLE_LOCALES", "\"en\"")
        buildConfigField("String", "GIT_SHA", "\"lite-1.0.0\"")
        buildConfigField("String", "FLAVOR", "\"lite\"")

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        if (hasNdkAndCmake) {
            externalNativeBuild {
                cmake {
                    cppFlags("")
                }
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-project.txt"
            )
        }
        getByName("debug") {
            isMinifyEnabled = false
        }
    }

    packaging {
        resources {
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/license.txt"
            excludes += "META-INF/NOTICE"
            excludes += "META-INF/NOTICE.txt"
            excludes += "META-INF/notice.txt"
            excludes += "META-INF/ASL2.0"
            excludes += "META-INF/*.kotlin_module"
        }
    }

    lint {
        abortOnError = false
        disable += "PackagedPrivateKey"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    applicationVariants.all {
        val variant = this
        variant.outputs
            .map { it as com.android.build.gradle.internal.api.BaseVariantOutputImpl }
            .forEach { output ->
                output.outputFileName = if (variant.buildType.name == "release") {
                    "HU_OS_${variant.versionName}.apk"
                } else {
                    "HU_OS_${variant.versionName}_debug.apk"
                }
            }
    }
}

dependencies {
    // TLS / Crypto for Android Auto & Native Apple CarPlay
    implementation("org.conscrypt:conscrypt-android:2.6.1")
    implementation("org.bouncycastle:bcprov-jdk18on:1.79")
    implementation("com.google.protobuf:protobuf-java:3.25.5")

    // Lean AndroidX core + Material (no Glide, no ZXing, no Shizuku, no libsu, no GMS Nearby, no Navigation, no MultiDex)
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation("androidx.fragment:fragment-ktx:1.6.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.6.2")
    implementation("androidx.media:media:1.6.0")
    implementation("androidx.localbroadcastmanager:localbroadcastmanager:1.1.0")
    implementation("com.google.android.material:material:1.10.0")

    // Runtime subclassing for Android 11+ Local-Only Hotspot (Wireless AA)
    implementation("com.linkedin.dexmaker:dexmaker:2.28.3")

    implementation(project(":contract"))

    testImplementation("junit:junit:4.13.2")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
    }
}
