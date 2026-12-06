/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.command;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every module that ships a config has a usage and an example line in EN and ES. */
class ModuleHelpCoverageTest {
    private static final Path ROOT = Path.of("..");

    @Test
    void everyModuleHasUsageAndExampleInBothLanguages() throws IOException {
        List<String> modules;
        try (Stream<Path> s = Files.list(ROOT.resolve("paper/src/main/resources/modules"))) {
            modules = s.filter(Files::isDirectory).map(p -> p.getFileName().toString()).toList();
        }
        assertTrue(modules.size() >= 19, "modules found: " + modules);
        for (String lang : List.of("en", "es")) {
            String yml = Files.readString(ROOT.resolve("common/src/main/resources/lang/translations_" + lang + ".yml"));
            for (String m : modules) {
                if (m.equals("economy")) {
                    continue; // economy has its own verb help (economy_usage_*)
                }
                assertTrue(yml.contains("\n  usage_" + m + ":"), lang + " missing usage_" + m);
                assertTrue(yml.contains("\n  example_" + m + ":"), lang + " missing example_" + m);
            }
        }
    }
}
