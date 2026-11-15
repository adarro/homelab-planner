plugins {
    id("homelab.spring-boot-conventions")
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":application"))
    implementation(project(":persistence"))
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.jdbc)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.spring.boot.starter.actuator)
    runtimeOnly(libs.h2)
    testImplementation(libs.spring.boot.starter.test)
}
