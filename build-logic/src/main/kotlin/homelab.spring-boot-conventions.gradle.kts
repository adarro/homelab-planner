plugins {
    id("homelab.base-conventions")
    java
    id("org.springframework.boot")
    id("org.jetbrains.dokka")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

val libs = the<VersionCatalogsExtension>().named("libs")
val springBootBom = libs.findLibrary("spring-boot-dependencies").get()

dependencies {
    implementation(platform(springBootBom))
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    archiveFileName.set("homelab-planner.jar")
}

tasks.withType<org.jetbrains.dokka.gradle.AbstractDokkaLeafTask>().configureEach {
    dokkaSourceSets.register("main") {
        sourceRoots.from(file("src/main/java"))
    }
}
