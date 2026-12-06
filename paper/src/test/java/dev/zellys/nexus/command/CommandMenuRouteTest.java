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
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Direction command to menu: every registered root subcommand must have a menu
 * route (a dialog button or MenuRegistry entry with that id), map to one through {@link #ROUTE_OF},
 * or be exempt with a reason. The other direction is {@link MenuCommandParityTest}.
 */
class CommandMenuRouteTest {
    private static final Path SRC = Path.of("src", "main", "java", "dev", "zellys", "nexus");
    private static final Pattern VERB = Pattern.compile("registerHandler[(]\"([a-z0-9]+)\"");
    private static final Pattern ROUTE = Pattern.compile("(?:DialogButton|MenuEntry)[(][ \\t\\r\\n]*\"([a-z0-9_]+)\"");

    /** Verb aliases whose menu button carries another id. */
    static final Map<String, String> ROUTE_OF = Map.of(
            "balance", "pay", "eco", "pay", "economy", "pay",
            "recommended", "apply_recommended");
    /** Verbs with no menu on purpose. */
    static final Map<String, String> EXEMPT = Map.of(
            "clientmod", "Client mod-only status, hidden from consumers",
            "import", "one-off console migration from other plugins");

    @Test
    void everyRootSubcommandHasAMenuRoute() throws IOException {
        Set<String> verbs = new TreeSet<>();
        Set<String> routes = new TreeSet<>();
        try (Stream<Path> files = Files.walk(SRC)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                collect(VERB, text, verbs);
                collect(ROUTE, text, routes);
            }
        }
        assertTrue(verbs.size() > 10, "registered verbs not found: " + verbs);
        Set<String> missing = new TreeSet<>();
        for (String verb : verbs) {
            if (EXEMPT.containsKey(verb)) {
                continue;
            }
            if (!routes.contains(ROUTE_OF.getOrDefault(verb, verb))) {
                missing.add(verb);
            }
        }
        assertTrue(missing.isEmpty(), "subcommands without a menu route: " + missing);
    }

    private static void collect(Pattern pattern, String text, Set<String> out) {
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            out.add(m.group(1));
        }
    }
}
