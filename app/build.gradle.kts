plugins {
 id("com.android.application") version "8.7.3"
 id("org.jetbrains.kotlin.android") version "2.0.21"
 id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}
android {
 namespace = "nl.apexacademy.app"
 compileSdk = 35
 defaultConfig { applicationId = "nl.apexacademy.app"; minSdk = 26; targetSdk = 35; versionCode = (System.getenv("APEX_VERSION_CODE") ?: "1").toInt(); versionName = System.getenv("APEX_VERSION_NAME") ?: "0.1.0" }
 signingConfigs {
  if (System.getenv("APEX_KEYSTORE") != null) {
   create("academy") {
    storeFile = file(System.getenv("APEX_KEYSTORE"))
    storePassword = System.getenv("APEX_STORE_PASSWORD")
    storeType = "PKCS12"
    keyAlias = "apex"
    keyPassword = System.getenv("APEX_STORE_PASSWORD")
   }
  }
 }
 buildTypes {
  release {
   if (System.getenv("APEX_KEYSTORE") != null) signingConfig = signingConfigs.getByName("academy")
  }
 }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.9.3")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.foundation:foundation")
}