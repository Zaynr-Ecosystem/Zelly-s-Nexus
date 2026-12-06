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
package dev.zellys.nexus.common.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlStoreTest {

    @Test
    void missingFileLoadsEmpty(@TempDir Path dir) {
        assertTrue(new YamlStore(dir.resolve("missing.yml")).load().isEmpty());
    }

    @Test
    void roundTrip(@TempDir Path dir) {
        YamlStore store = new YamlStore(dir.resolve("data.yml"));
        store.save(Map.of(
            "key", "value", 
            "num", 3,
            "nested", Map.of("inner", "val"),
            "list", java.util.List.of("a", "b", "c")
        ));
        Map<String, Object> loaded = store.load();
        assertEquals("value", loaded.get("key"));
        assertEquals(3, loaded.get("num"));
        assertEquals("val", ((Map<?, ?>) loaded.get("nested")).get("inner"));
        assertEquals(java.util.List.of("a", "b", "c"), loaded.get("list"));
    }

    @Test
    void unreadableFileFailsInsteadOfLoadingEmpty(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("broken.yml");
        Files.writeString(file, "key: [unclosed");
        assertThrows(RuntimeException.class, () -> new YamlStore(file).load());
    }
}
