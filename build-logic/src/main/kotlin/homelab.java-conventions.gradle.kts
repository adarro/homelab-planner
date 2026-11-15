plugins {
    id("homelab.base-conventions")
    `java-library`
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
    api(platform(springBootBom))
}

tasks.withType<org.jetbrains.dokka.gradle.AbstractDokkaLeafTask>().configureEach {
    dokkaSourceSets.register("main") {
        sourceRoots.from(file("src/main/java"))
    }
}
