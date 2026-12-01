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
    implementation(libs.jmdns)
    runtimeOnly(libs.h2)
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.playwright.java)
}

tasks.named<Test>("test") {
    useJUnitPlatform {
        excludeTags("browser-smoke")
    }
}

tasks.register<JavaExec>("installPlaywrightChromium") {
    group = "verification"
    description = "Install the Chromium browser used by browser smoke tests."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.microsoft.playwright.CLI")
    environment("PLAYWRIGHT_SKIP_BROWSER_GC", "1")
    args("install", "chromium")
}

tasks.register<Test>("smokeTest") {
    group = "verification"
    description = "Run browser smoke tests using Chromium."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("browser-smoke")
    }
    environment("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")
    dependsOn("installPlaywrightChromium")
    shouldRunAfter(tasks.named("test"))
}
