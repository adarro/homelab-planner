plugins {
    base
}

group = "dev.homelab"
version = "0.1.0"

repositories {
    mavenCentral()
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
