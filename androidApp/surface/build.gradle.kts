plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.starto.android.surface"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // Strictly consumes domain/ + designsystem/ ONLY — NEVER imports infra/
    implementation(project(":shared:domain:identity"))
    implementation(project(":shared:domain:memory"))
    implementation(project(":shared:domain:signal"))
    implementation(project(":shared:domain:agent"))
    implementation(project(":shared:domain:community"))
    implementation(project(":androidApp:designsystem"))
}
