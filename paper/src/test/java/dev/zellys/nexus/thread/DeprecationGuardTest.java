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
package dev.zellys.nexus.thread;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** UPD-1 / rule 25: a suppression annotation must not hide a deprecated or for-removal call outside the listed spots. */
class DeprecationGuardTest {
    private static final Path SOURCES = Path.of("src/main/java");
    /** Files allowed to suppress, each with a reason in its own comment: the Vault contract and one Paper event with no other constructor. */
    private static final List<String> ALLOWED = List.of("economy/VaultEconomyProvider.java", "debug/ListenersDiagnostics.java");

    @Test
    void noRemovalSuppressionAnywhere() throws IOException {
        assertEquals(List.of(), offenders("@SuppressWarnings(\"removal\")", List.of()));
    }

    @Test
    void deprecationSuppressionOnlyWhereListed() throws IOException {
        assertEquals(List.of(), offenders("@SuppressWarnings(\"deprecation\")", ALLOWED));
    }

    private static List<String> offenders(String marker, List<String> allowed) throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            return files.filter(p -> p.toString().endsWith(".java"))
                .filter(p -> allowed.stream().noneMatch(a -> p.toString().replace(java.io.File.separatorChar, '/').endsWith(a)))
                .filter(p -> read(p).contains(marker))
                .map(Path::toString).sorted().toList();
        }
    }

    private static String read(Path p) {
        try {
            return Files.readString(p);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
