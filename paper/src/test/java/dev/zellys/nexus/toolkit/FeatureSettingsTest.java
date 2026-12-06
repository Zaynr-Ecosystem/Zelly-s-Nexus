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
package dev.zellys.nexus.toolkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.warps.WarpHolograms;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FeatureSettingsTest {
    @TempDir
    Path dir;

    @Test
    void afkSettingsDefaultAndClamp() throws Exception {
        AfkService.Settings defaults = AfkService.Settings.load(dir.resolve("none.yml").toFile());
        assertEquals(5, defaults.autoMinutes());
        assertTrue(defaults.broadcast());
        assertEquals(16, defaults.nickMaxLength());
        Path cfg = dir.resolve("config.yml");
        Files.writeString(cfg, "afk:\n  auto-minutes: -3\n  broadcast: false\nnick:\n  max-length: 99\nmail:\n  notify-on-join: false\n");
        AfkService.Settings s = AfkService.Settings.load(cfg.toFile());
        assertEquals(0, s.autoMinutes());
        assertFalse(s.broadcast());
        assertEquals(32, s.nickMaxLength());
        assertFalse(s.mailNotify());
    }

    @Test
    void hologramSettingsDefaultOffAndClampHeight() throws Exception {
        assertFalse(WarpHolograms.Settings.load(null).enabled());
        Path cfg = dir.resolve("warps.yml");
        Files.writeString(cfg, "holograms:\n  enabled: true\n  spawn: false\n  height: 50\n");
        WarpHolograms.Settings s = WarpHolograms.Settings.load(cfg.toFile());
        assertTrue(s.enabled());
        assertTrue(s.warps());
        assertFalse(s.spawn());
        assertEquals(10.0, s.height());
    }
}
