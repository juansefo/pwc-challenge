plugins {
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
}

// Netty 4.1.x calls sun.misc.Unsafe memory APIs that Java 23+ warns about.
// Remove this once Spring Boot ships with Netty 4.2+ which no longer uses Unsafe.
val nettyJvmArg = "--sun-misc-unsafe-memory-access=allow"

tasks.named<org.springframework.boot.gradle.tasks.run.BootRun>("bootRun") {
    jvmArgs(nettyJvmArg)
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    manifest {
        attributes("JAVA_TOOL_OPTIONS" to nettyJvmArg)
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":application"))

    implementation(libs.bundles.spring.web)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.reactor.test)
}
