plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.customwidget"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.customwidget"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}