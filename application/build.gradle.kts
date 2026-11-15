plugins {
    id("homelab.kotlin-conventions")
}

dependencies {
    implementation(project(":domain"))
    testImplementation(kotlin("test"))
}
