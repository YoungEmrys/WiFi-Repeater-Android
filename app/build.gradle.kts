plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.youngemrys.wifirepeater"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.youngemrys.wifirepeater"
        minSdk = 23
        targetSdk = 30
        versionCode = 2
        versionName = "0.2-local-hotspot-test"
    }
}
kotlin { jvmToolchain(17) }
