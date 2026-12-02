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
