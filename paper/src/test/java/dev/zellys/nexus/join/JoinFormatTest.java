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
package dev.zellys.nexus.join;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.config.NexusConfig.JoinContext;
import dev.zellys.nexus.config.NexusConfig.JoinFormat;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class JoinFormatTest {
    @Test
    void langFormatFillsPlayerAndColours() {
        var line = JoinService.formatLine("<symbol>+</symbol> <name><player></name> <verb>entró</verb>",
                JoinContext.JOIN, JoinFormat.DEFAULTS, Map.of("<player>", "Zar"));
        assertEquals("+ Zar entró", PlainTextComponentSerializer.plainText().serialize(line));
        String json = GsonComponentSerializer.gson().serialize(line);
        assertTrue(json.toLowerCase().contains("#7fd18b"), json);
    }

    @Test
    void oldEnglishDefaultsFallBackToLang() {
        assertTrue(JoinService.isLegacyDefault(List.of("&8[&a+&8] &7<player> joined the server")));
        assertTrue(JoinService.isLegacyDefault(List.of()));
    }
}
