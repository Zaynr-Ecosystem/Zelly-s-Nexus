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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.KitCommands;
import dev.zellys.nexus.toolkit.commands.ModerationCommands;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import dev.zellys.nexus.toolkit.commands.ServerCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

public final class MenuCommandParityTest {

    private static final Path SOURCE_ROOT = Path.of("src", "main", "java", "dev", "zellys", "nexus");
    private static final Pattern MENU_CALL = Pattern.compile("performCommand\\(\"zn ([a-z]+)(?: ([a-z0-9-]+))?");
    private static final Set<String> ROOT_COMMANDS = Set.of(
            "antibot", "auth", "authdata", "balance", "baltop", "ban", "chat", "clans", "eco", "economy", "pay", "sidebar",
            "config", "data", "debug", "guide", "help", "homes", "integrations",
            "inventory", "itemedit", "jail", "join", "menu", "motd", "mydata", "prank",
            "recommended", "reload", "servercontrol", "tab", "thor", "toolkit",
            "updater", "warps", "whitelist"
    );
    private static final Map<String, List<String>> MODULE_SOURCES = Map.ofEntries(
            Map.entry("antibot", List.of("antibot/AntibotModule.java")),
            Map.entry("auth", List.of("auth/AuthSubcommand.java")),
            Map.entry("authdata", List.of("auth/AuthDataSubcommand.java")),
            Map.entry("chat", List.of("chat/ChatModule.java")),
            Map.entry("data", List.of("privacy/DataSubcommand.java")),
            Map.entry("mydata", List.of("privacy/MyDataSubcommand.java")),
            Map.entry("clans", List.of("clans/ClanSubcommand.java")),
            Map.entry("debug", List.of("debug/DebugModule.java")),
            Map.entry("homes", List.of("homes/HomesSubcommand.java")),
            Map.entry("integrations", List.of("integration/IntegrationsModule.java")),
            Map.entry("inventory", List.of("inventory/InventoryModule.java")),
            Map.entry("itemedit", List.of("itemedit/ItemCommands.java")),
            Map.entry("jail", List.of("jail/JailModule.java", "jail/JailSubcommand.java")),
            Map.entry("join", List.of("join/JoinModule.java")),
            Map.entry("motd", List.of("motd/MotdModule.java")),
            Map.entry("prank", List.of("toolkit/commands/player/PrankCommand.java")),
            Map.entry("servercontrol", List.of("servercontrol/ServerControlModule.java")),
            Map.entry("tab", List.of("tab/TabModule.java")),
            Map.entry("thor", List.of("thor/ThorModule.java")),
            Map.entry("warps", List.of("warps/WarpsSubcommand.java")),
            Map.entry("whitelist", List.of("whitelist/WhitelistModule.java", "whitelist/WhitelistSubcommand.java"))
    );

    private static List<String[]> menuCalls() {
        List<String[]> calls = new ArrayList<>();
        try (Stream<Path> files = Files.walk(SOURCE_ROOT)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = MENU_CALL.matcher(Files.readString(file));
                while (matcher.find()) {
                    calls.add(new String[] {matcher.group(1), matcher.group(2), file.getFileName().toString()});
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return calls;
    }

    private static List<DomainCommands> toolkitDomains() {
        Translator translator = new Translator("en");
        try {
            ToolkitData data = new ToolkitData(null, Files.createTempDirectory("zn-parity"));
            return List.of(
                    new TeleportCommands(null, data, translator),
                    new PlayerCommands(null, data, translator),
                    new ServerCommands(null, data, translator),
                    new KitCommands(null, data, translator),
                    new ModerationCommands(null, data, translator),
                    new dev.zellys.nexus.toolkit.commands.ItemsCommands(null, data, translator));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void everyMenuButtonRunsAnExistingCommand() throws IOException {
        List<String[]> calls = menuCalls();
        assertFalse(calls.isEmpty(), "No menu command calls were found");
        List<DomainCommands> domains = toolkitDomains();
        for (String[] call : calls) {
            String module = call[0];
            String action = call[1];
            String origin = call[2];
            if (action == null) {
                assertTrue(
                        ROOT_COMMANDS.contains(module),
                        origin + " runs /zn " + module + " but no root command or module alias registers it");
                continue;
            }
            if (module.equals("toolkit")) {
                boolean found = domains.stream().anyMatch(domain -> domain.handler(action) != null);
                assertTrue(found, origin + " runs /zn toolkit " + action + " but no handler exists");
                continue;
            }
            List<String> sources = MODULE_SOURCES.get(module);
            assertNotNull(sources, origin + " runs /zn " + module + " which has no entry in this test");
            boolean found = false;
            for (String source : sources) {
                if (Files.readString(SOURCE_ROOT.resolve(source)).contains("\"" + action + "\"")) {
                    found = true;
                }
            }
            assertTrue(found, origin + " runs /zn " + module + " " + action + " but its command source never handles it");
        }
    }

    @Test
    void pranksAliasIsNotRegisteredByTheToolkit() throws IOException {
        String source = Files.readString(SOURCE_ROOT.resolve("toolkit/ToolkitModule.java"));
        assertTrue(source.contains("registerHandler(\"prank\", null"), "The toolkit must register prank without aliases");
        assertFalse(source.contains("\"pranks\""), "The toolkit must not register the pranks alias");
    }
}
