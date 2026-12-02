import java.util.UUID

plugins {
    alias(libs.plugins.quarkus)
}

dependencies {
    implementation(enforcedPlatform(libs.quarkus.bom))
    implementation(project(":domain"))
    implementation(project(":application"))
    implementation(project(":persistence"))
    implementation(libs.quarkus.rest)
    implementation(libs.quarkus.rest.jackson)
    implementation(libs.quarkus.kotlin)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.quarkus.jdbc.h2)
    implementation(libs.quarkus.agroal)
    implementation(libs.quarkus.narayana.jta)
    implementation(libs.quarkus.security)
    implementation(libs.jmdns)
    testImplementation(libs.quarkus.junit5)
    testImplementation(libs.quarkus.test.security)
    testImplementation(libs.rest.assured)
    testImplementation(libs.playwright.java)
}

tasks.named<Test>("test") {
    val testAdminPassword = UUID.randomUUID().toString()
    environment("SHUTDOWN_ADMIN_USERNAME", "admin")
    environment("SHUTDOWN_ADMIN_PASSWORD", testAdminPassword)
    systemProperty("shutdown.test.admin-password", testAdminPassword)
    useJUnitPlatform {
        excludeTags("browser-smoke")
    }
}

tasks.processResources {
    from("src/main/resources/static") {
        into("META-INF/resources")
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
