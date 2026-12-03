import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp") version "2.2.10-2.0.2"
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { localProperties.load(it) }
}
val mapsApiKey = localProperties.getProperty("MAPS_API_KEY") ?: ""

// URL del backend. Por defecto loopback + adb reverse.
// Variante LAN: gradlew assembleDebug -PbaseUrl=http://192.168.18.27:3000/
val baseUrl = (project.findProperty("baseUrl") as String?) ?: "https://crocanti-ml-eta-pbi-api-backend.onrender.com/"
// Solo se considera red local cuando la URL es HTTP y no es loopback.
// Render usa HTTPS público: no debe pedir ACCESS_LOCAL_NETWORK.
val usaRedLocal = baseUrl.startsWith("http://", ignoreCase = true) &&
    !baseUrl.contains("127.0.0.1") &&
    !baseUrl.contains("localhost")


android {
    namespace = "com.example.crocanti_chiken_s5"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.crocanti_chiken_s5.repartidor"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Google Maps: la clave se toma de local.properties (MAPS_API_KEY).
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
        buildConfigField("String", "BASE_URL", "\"$baseUrl\"")
        buildConfigField("boolean", "RED_LOCAL", usaRedLocal.toString())
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation("com.google.maps.android:maps-compose:4.3.0")
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("com.google.zxing:core:3.5.3")

    dependencies {
        // Compose BOM
        implementation(platform("androidx.compose:compose-bom:2024.02.00"))
        implementation("androidx.compose.ui:ui")
        implementation("androidx.compose.ui:ui-graphics")
        implementation("androidx.compose.ui:ui-tooling-preview")
        implementation("androidx.compose.material3:material3")
        implementation("androidx.compose.material:material-icons-extended")

        // Navigation Compose - ¡IMPORTANTE!
        implementation("androidx.navigation:navigation-compose:2.7.7")

        // ViewModel Compose - ¡IMPORTANTE!
        implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
        implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

        // Activity Compose
        implementation("androidx.activity:activity-compose:1.8.2")

        // Core
        implementation("androidx.core:core-ktx:1.12.0")
        implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

        // Testing
        testImplementation("junit:junit:4.13.2")
        androidTestImplementation("androidx.test.ext:junit:1.1.5")
        androidTestImplementation(platform("androidx.compose:compose-bom:2024.02.00"))
        androidTestImplementation("androidx.compose.ui:ui-test-junit4")
        debugImplementation("androidx.compose.ui:ui-tooling")
        debugImplementation("androidx.compose.ui:ui-test-manifest")

            // ... tus dependencias actuales ...
        implementation("androidx.room:room-runtime:2.7.0")
        implementation("androidx.room:room-ktx:2.7.0")
        ksp("androidx.room:room-compiler:2.7.0")

        implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")
        implementation("androidx.compose.material:material-icons-extended:1.7.0")

        // Retrofit & Gson
        implementation("com.squareup.retrofit2:retrofit:2.9.0")
        implementation("com.squareup.retrofit2:converter-gson:2.9.0")

        // WorkManager
        implementation("androidx.work:work-runtime-ktx:2.9.0")


    }
}