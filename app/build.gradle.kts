plugins { id("com.android.application") }

dependencies { implementation("androidx.core:core:1.15.0") }

val appVersionCode = providers.gradleProperty("versionCode").orElse("1").get().toInt()
val appVersionName = providers.gradleProperty("versionName").orElse("1.0.$appVersionCode").get()

android {
    namespace = "ru.lesson8b.schedule"
    compileSdk = 36

    defaultConfig {
        applicationId = "ru.lesson8b.schedule"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("ANDROID_KEYSTORE_PATH") ?: "release-key.jks")
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
