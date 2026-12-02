plugins {
    id("homelab.base-conventions")
    `java-library`
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.quarkus.bom))
    implementation("tools.jackson.core:jackson-databind")
}
