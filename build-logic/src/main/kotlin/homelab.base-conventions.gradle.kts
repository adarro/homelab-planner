plugins {
    base
    id("code-quality")
}

group = "io.truthencode"
version = "0.1.0"

repositories {
    mavenCentral()
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
