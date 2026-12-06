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
package dev.zellys.nexus.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EssentialsImporterTest {
    @TempDir
    Path essentials;

    @Test
    void readsHomesByWorldNameOrIdAndWarps() throws IOException {
        UUID player = UUID.randomUUID();
        Files.createDirectories(essentials.resolve("userdata"));
        Files.createDirectories(essentials.resolve("warps"));
        Files.writeString(essentials.resolve("userdata").resolve(player + ".yml"), """
            homes:
              base:
                world: 11111111-2222-3333-4444-555555555555
                world-name: world
                x: 10.5
                y: 64.0
                z: -3.5
                yaw: 90.0
                pitch: 0.0
              mine:
                world: 11111111-2222-3333-4444-555555555555
                x: 1.0
                y: 12.0
                z: 1.0
            """);
        Files.writeString(essentials.resolve("userdata").resolve("not-a-uuid.yml"), "homes: {}\n");
        Files.writeString(essentials.resolve("warps").resolve("plaza.yml"), """
            name: Plaza
            world-name: world_nether
            x: 0.0
            y: 70.0
            z: 0.0
            """);

        EssentialsImporter.Result result = EssentialsImporter.read(essentials.toFile(), id -> "resolved_" + id.substring(0, 4));

        assertEquals(2, result.homeCount());
        assertEquals("world", result.homes().get(player).get(0).world());
        assertEquals(10.5, result.homes().get(player).get(0).x());
        assertEquals("resolved_1111", result.homes().get(player).get(1).world());
        assertEquals(1, result.warps().size());
        assertEquals("Plaza", result.warps().get(0).name());
        assertEquals("world_nether", result.warps().get(0).world());
    }

    @Test
    void missingFolderGivesEmptyResult() {
        EssentialsImporter.Result result = EssentialsImporter.read(essentials.resolve("absent").toFile(), id -> id);
        assertEquals(0, result.homeCount());
        assertEquals(0, result.warps().size());
    }
}
