// Copyright (c) 2026 Zar
//
// This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
//
// Zelly's Nexus is free software: you can redistribute it and/or modify it
// under the terms of the GNU General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version. It is distributed WITHOUT ANY
// WARRANTY. See the LICENSE file at the root of this repository.

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import java.util.Properties
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("com.gradleup.shadow") version "9.6.1"
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
    maven("https://jitpack.io") {
        content { includeGroup("com.github.MilkBowl") }
    }
}

dependencies {
    implementation(project(":common"))
    implementation(project(":api"))
    implementation("at.favre.lib:bcrypt:0.10.2")
    implementation("org.bstats:bstats-bukkit:3.2.1")
    compileOnly("io.papermc.paper:paper-api:26.3.build.273-stable")
    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7.1") { isTransitive = false }
    compileOnly("com.google.code.gson:gson:2.11.0")
    compileOnly("org.apache.logging.log4j:log4j-core:2.26.0")
    compileOnly("org.geysermc.floodgate:api:2.2.4-SNAPSHOT")
    compileOnly("org.geysermc.cumulus:cumulus:1.1.2")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.papermc.paper:paper-api:26.3.build.273-stable")
    testImplementation("me.clip:placeholderapi:2.11.6")
    testImplementation("com.github.MilkBowl:VaultAPI:1.7.1") { isTransitive = false }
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
        relocate("org.bstats", "dev.zellys.nexus.lib.bstats")
        relocate("org.yaml.snakeyaml", "dev.zellys.nexus.lib.snakeyaml")
        dependsOn(rootProject.tasks.named("generateBuildInfo"))
        // The licence terms travel with every copy of the jar.
        from(listOf(rootProject.file("LICENSE"), rootProject.file("legal/THIRD_PARTY_NOTICES.md"), rootProject.file("legal/THIRD_PARTY_LICENSES.txt"))) {
            into("META-INF")
        }
        doFirst {
            val info = Properties()
            val infoFile = rootProject.layout.buildDirectory.file("generated/build-info/build-info.properties").get().asFile
            if (infoFile.exists()) {
                infoFile.inputStream().use { info.load(it) }
            }
            manifest.attributes(
                mapOf(
                    "Implementation-Title" to "ZellysNexus",
                    "Implementation-Version" to project.version.toString(),
                    "Build-Compiled" to info.getProperty("compiled", "0"),
                    "Build-Published" to info.getProperty("published", "0")
                )
            )
        }
    }
    named<ProcessResources>("processResources") {
        val replacements = mapOf("version" to project.version.toString())
        inputs.properties(replacements)
        filesMatching("paper-plugin.yml") {
            expand(replacements)
        }
        from(rootProject.tasks.named("generateBuildInfo"))
    }
    named<Javadoc>("javadoc") {
        (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:none", "-quiet")
    }
    runServer {
        minecraftVersion("26.3")
    }
}
