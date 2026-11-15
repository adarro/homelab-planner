plugins {
    id("homelab.java-conventions")
}

dependencies {
    implementation(project(":domain"))
    implementation(libs.spring.context)
    implementation(libs.spring.jdbc)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.h2)
}
