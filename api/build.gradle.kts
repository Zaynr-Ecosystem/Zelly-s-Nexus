// Copyright (c) 2026 Zar
//
// This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
//
// Zelly's Nexus is free software: you can redistribute it and/or modify it
// under the terms of the GNU General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version. It is distributed WITHOUT ANY
// WARRANTY. See the LICENSE file at the root of this repository.

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
}

base {
    archivesName.set("ZellysNexus-api")
}

java {
    withSourcesJar()
    withJavadocJar()
}
