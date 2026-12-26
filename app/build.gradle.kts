plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "studio.aryansingh.balanceshare"
 compileSdk = 36
 defaultConfig {
  applicationId = "studio.aryansingh.balanceshare"
  minSdk = 29
  targetSdk = 36
  versionCode = 3
  versionName = "0.3.0-dev"
 }
 buildFeatures { compose = true }
 compileOptions {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
 }
}
kotlin { jvmToolchain(17) }
dependencies {
 implementation(platform("androidx.compose:compose-bom:2025.10.00"))
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-extended")
 implementation("androidx.activity:activity-compose:1.10.1")
 implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
 implementation("androidx.datastore:datastore-preferences:1.1.1")
 implementation("androidx.documentfile:documentfile:1.0.1")
 implementation(project(":core-transfer"))
 implementation(project(":core-security"))
 implementation(project(":core-network"))
 implementation(project(":core-storage"))
}
