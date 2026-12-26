plugins {
    id("com.android.application")
}

android {
    namespace = "com.etherealnymph.courseflow"
    compileSdk = 34

    buildFeatures { buildConfig = true }

    defaultConfig {
        buildConfigField("boolean", "DEMO_MODE", "true")
        applicationId = "com.etherealnymph.courseflow.next"
        minSdk = 29
        targetSdk = 34
        versionCode = 9
        versionName = "1.3.3"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}
