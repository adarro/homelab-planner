pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "homelab-planner"

include("domain", "application", "persistence", "web")
