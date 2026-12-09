plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared:protocol"))
            implementation(project(":shared:domain:identity"))
            implementation(project(":shared:domain:memory"))
            implementation(project(":shared:domain:signal"))
            implementation(project(":shared:domain:agent"))
            implementation(project(":shared:domain:community"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
