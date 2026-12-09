plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.starto.android.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.starto.android.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0-demo"
    }

    flavorDimensions += "env"
    productFlavors {
        create("demo") {
            dimension = "env"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
        }
        create("prod") {
            dimension = "env"
        }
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
    implementation(project(":shared:protocol"))
    implementation(project(":shared:domain:identity"))
    implementation(project(":shared:domain:memory"))
    implementation(project(":shared:domain:signal"))
    implementation(project(":shared:domain:agent"))
    implementation(project(":shared:domain:community"))
    implementation(project(":shared:infra:data-adapter-mock"))
    implementation(project(":androidApp:designsystem"))
    implementation(project(":androidApp:surface"))

    implementation(libs.androidx.activity.compose)
}
