/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

public final class MenuCommandParityTest {

    private static final Path SOURCE_ROOT = Path.of("src", "main", "java", "dev", "zellys", "nexus");
    private static final Pattern MENU_CALL = Pattern.compile("performCommand\\(\"zn ([a-z]+)(?: ([a-z0-9-]+))?");
    private static final Map<String, List<String>> MODULE_SOURCES = Map.of(
            "auth", List.of("auth/AuthSubcommand.java"),
            "chat", List.of("chat/ChatModule.java"),
            "clans", List.of("clans/ClanSubcommand.java"),
            "debug", List.of("debug/DebugModule.java"),
            "int", List.of("integration/IntegrationsModule.java"),
            "inv", List.of("inventory/InventoryModule.java"),
            "inventory", List.of("inventory/InventoryModule.java"),
            "itemedit", List.of("itemedit/ItemCommands.java"),
            "tab", List.of("tab/TabModule.java")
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
                    new ModerationCommands(null, data, translator));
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
}
