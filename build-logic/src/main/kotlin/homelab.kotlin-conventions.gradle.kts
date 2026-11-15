plugins {
    id("homelab.base-conventions")
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.dokka")
}

kotlin {
    jvmToolchain(21)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

tasks.withType<org.jetbrains.dokka.gradle.AbstractDokkaLeafTask>().configureEach {
    dokkaSourceSets.register("main") {
        sourceRoots.from(file("src/main/kotlin"))
    }
}
