// Copyright (c) 2026 Zar
//
// This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
//
// Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
// plus this project's additional terms. Both are included in full in the
// LICENSE file at the root of this repository.

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("com.gradleup.shadow") version "9.6.1"
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":api"))
    implementation("at.favre.lib:bcrypt:0.10.2")
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    compileOnly("com.google.code.gson:gson:2.11.0")
    compileOnly("org.apache.logging.log4j:log4j-core:2.26.0")
    compileOnly("org.geysermc.floodgate:api:2.2.5-SNAPSHOT")
    compileOnly("org.geysermc.cumulus:cumulus:1.1.2")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.papermc.paper:paper-api:26.3.build.+")
    testImplementation("com.google.code.gson:gson:2.11.0")
    testImplementation("org.apache.logging.log4j:log4j-core:2.26.0")
    testImplementation("org.geysermc.cumulus:cumulus:1.1.2")
}

base {
    archivesName.set("ZellysNexus")
}

java {
    withSourcesJar()
    withJavadocJar()
}

tasks {
    named<AbstractArchiveTask>("jar") {
        isEnabled = false
    }
    named<ShadowJar>("shadowJar") {
        archiveBaseName.set("ZellysNexus")
        archiveClassifier.set("")
        relocate("at.favre.lib", "dev.zellys.nexus.lib.bcrypt")
        relocate("org.yaml.snakeyaml", "dev.zellys.nexus.lib.snakeyaml")
    }
    named<ProcessResources>("processResources") {
        val replacements = mapOf("version" to project.version.toString())
        inputs.properties(replacements)
        filesMatching("paper-plugin.yml") {
            expand(replacements)
        }
    }
    named<Javadoc>("javadoc") {
        (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:none", "-quiet")
    }
    runServer {
        minecraftVersion("26.3")
    }
}
