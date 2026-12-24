/*
 * Author: Lige Xiao
 * Student Number: 300339746
 * Course: SEG 3102 - Fall 2026
 * Group: 03
 */

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.3.21"
    // SEG3102 Project. Haojian Wang, 300411829
    // D3 backend: Spring Boot, with the Kotlin plugins that open Spring and JPA classes.
    id("org.springframework.boot") version "3.5.16"
    id("io.spring.dependency-management") version "1.1.7"
    kotlin("plugin.spring") version "2.3.21"
    kotlin("plugin.jpa") version "2.3.21"
}

group = "ca.uottawa.seg3102.group03"
version = "0.1.0"

repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part): the class that starts the backend.
springBoot {
    mainClass.set("adapters.CarHmsApplicationKt")
}

// SEG3102 Project. Haojian Wang, 300411829
// Persistence (D3): PostgreSQL through Spring Data JPA, with the schema managed by Flyway.
dependencies {
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-mail")
    runtimeOnly("org.postgresql:postgresql")

    // Persistence tests run against a throwaway PostgreSQL container (Docker required).
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
}

// SEG3102 Project. Mark Chen, 300354734
// Web adapters (D3): JSON request bodies bind to Kotlin data classes through the Jackson Kotlin module.
dependencies {
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
}

// JPA entities need a no-arg constructor and open classes; the Kotlin JPA plugin generates them.
allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

dependencies {
    // SEG3102 Project. Haojian Wang, 300411829
    // Test configuration: Cucumber contracts run on the JUnit Platform with `./gradlew test`.
    testImplementation(kotlin("test"))
    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation(platform("io.cucumber:cucumber-bom:7.20.1"))
    testImplementation("io.cucumber:cucumber-java")
    testImplementation("io.cucumber:cucumber-picocontainer")
    testImplementation("io.cucumber:cucumber-junit-platform-engine")
    testImplementation("org.junit.platform:junit-platform-suite")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // SEG3102 Project. Katie Liu, 300126321
    // Spring Security with opaque bearer tokens backed by domain sessions.
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
}

tasks.test {
    useJUnitPlatform()
    // Keep the scenario report readable in CI logs and in build/reports.
    systemProperty("cucumber.plugin", "pretty, summary, html:build/reports/cucumber/contracts.html")
    systemProperty("cucumber.publish.quiet", "true")
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
    }
}
