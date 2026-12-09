rootProject.name = "starto-app"

pluginManagement {
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        google()
        mavenCentral()
    }
}

// L0: Protocol Contracts (zero business/framework dependencies)
include(":shared:protocol")

// L1: Foundational Fact Domains (strictly independent of each other)
include(":shared:domain:identity")
include(":shared:domain:memory")
include(":shared:domain:signal")

// L2: Orchestration & Value Network Domains
include(":shared:domain:agent")
include(":shared:domain:community")

// Infra: Shared Data Adapters (demoFlavor offline mock)
include(":shared:infra:data-adapter-mock")

// Android Native UI
include(":androidApp:designsystem")
include(":androidApp:surface")
include(":androidApp:app")
