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
package dev.zellys.nexus.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.TranslationKey;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DiscordRelayTest {
    @TempDir
    Path dir;

    @AfterEach
    void reset() {
        DiscordRelay.disable();
    }

    @Test
    void settingsDefaultToOffAndReadEventToggles() throws Exception {
        assertFalse(DiscordRelay.Settings.load(dir.resolve("missing.yml").toFile()).enabled());
        Path cfg = dir.resolve("config.yml");
        Files.writeString(cfg, "discordsrv:\n  enabled: true\n  channel: staff\n  events:\n    kicks: false\n");
        DiscordRelay.Settings s = DiscordRelay.Settings.load(cfg.toFile());
        assertEquals("staff", s.channel());
        assertTrue(s.wants("bans"));
        assertFalse(s.wants("kicks"));
        assertFalse(s.wants("quits"));
    }

    @Test
    void postOnlyDeliversEnabledEvents() {
        List<String> sent = new ArrayList<>();
        DiscordRelay.setSink(sent::add, new DiscordRelay.Settings(true, "global", Set.of("bans")));
        DiscordRelay.post("bans", TranslationKey.DISCORD_BAN, "Steve", "Alex", "griefing");
        DiscordRelay.post("kicks", TranslationKey.DISCORD_KICK, "Steve", "spam");
        assertEquals(List.of("discord.ban"), sent);
        DiscordRelay.setSink(sent::add, new DiscordRelay.Settings(false, "global", Set.of("bans")));
        DiscordRelay.post("bans", TranslationKey.DISCORD_BAN, "Steve", "Alex", "x");
        assertEquals(1, sent.size());
    }
}
