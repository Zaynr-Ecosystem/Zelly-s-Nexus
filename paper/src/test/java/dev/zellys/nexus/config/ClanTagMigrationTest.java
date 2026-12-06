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
package dev.zellys.nexus.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClanTagMigrationTest {
    @TempDir Path folder;

    @Test
    void oldDefaultsAreUpgradedOnceAndALaterChoiceStays() throws Exception {
        Path clans = folder.resolve("modules/community/clans/config.yml");
        Path tab = folder.resolve("modules/community/tab/config.yml");
        Files.createDirectories(clans.getParent());
        Files.createDirectories(tab.getParent());
        Files.writeString(clans, "naming:\n  max-tag-length: 6\n");
        Files.writeString(tab, "tablist:\n  clan-tag-format: \"<gold>[<clan>] </gold>\"\n");
        ConfigMigrator.removeRetired(folder, s -> {}, s -> {});
        assertEquals(0, YamlConfiguration.loadConfiguration(clans.toFile()).getInt("naming.max-tag-length"));
        assertEquals("<clan_color>[<clan>] </clan_color>",
                YamlConfiguration.loadConfiguration(tab.toFile()).getString("tablist.clan-tag-format"));
        assertEquals(2, Files.list(folder.resolve("backups")).count());

        Files.writeString(clans, Files.readString(clans).replace("max-tag-length: 0", "max-tag-length: 6"));
        ConfigMigrator.removeRetired(folder, s -> {}, s -> {});
        assertEquals(6, YamlConfiguration.loadConfiguration(clans.toFile()).getInt("naming.max-tag-length"));
    }

    @Test
    void oldChatTemplatesAreRewrittenOnceAndEditedOnesStay() throws Exception {
        Path chat = folder.resolve("modules/community/chat/config.yml");
        Files.createDirectories(chat.getParent());
        Files.writeString(chat, String.join("\n",
                "formatting:",
                "  local-format: \"<gray>[L] <prefix><player><suffix><gray>: <white><message>\"",
                "  global-format: \"my own <player>: <message>\"",
                "  groups:",
                "    admin:",
                "      global-format: \"<dark_red>[G-Admin] <prefix><player><suffix><dark_gray> » <white><message>\"",
                ""));
        ConfigMigrator.upgradeChatFormats(folder, s -> {}, s -> {});
        YamlConfiguration c = YamlConfiguration.loadConfiguration(chat.toFile());
        assertEquals("<channel><tag><prefix><player><suffix><gray>: <white><message>", c.getString("formatting.local-format"));
        assertEquals("my own <player>: <message>", c.getString("formatting.global-format"));
        assertEquals("<channel><tag><prefix><red><player></red><suffix><gray>: <white><message>",
                c.getString("formatting.groups.admin.global-format"));
        assertEquals(1, Files.list(folder.resolve("backups")).count());
        ConfigMigrator.upgradeChatFormats(folder, s -> {}, s -> {});
        assertEquals(1, Files.list(folder.resolve("backups")).count());
    }
}
