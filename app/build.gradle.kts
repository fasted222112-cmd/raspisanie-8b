plugins { id("com.android.application") }

android {
    namespace = "ru.lesson8b.schedule"
    compileSdk = 36

    defaultConfig {
        applicationId = "ru.lesson8b.schedule"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
