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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.boot.ModuleGroups;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.setup.ModulesOverview;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

class ModulesCommandTest {
    private static CommandSender sender(List<String> lines) {
        return (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args != null && args[0] instanceof Component c) {
                        lines.add(PlainTextComponentSerializer.plainText().serialize(c));
                    }
                    return null;
                });
    }

    @Test
    void theOverviewListsEveryModuleByGroupWithStateAndPurposeInBothLanguages() {
        for (String language : List.of("en", "es")) {
            Translator t = new Translator(language);
            List<String> lines = new ArrayList<>();
            ModulesCommand.send(sender(lines), t, id -> !id.equals("chat"), true);
            String all = String.join("\n", lines);
            List<ModulesOverview.Section> sections = ModulesOverview.sections(t, id -> true);
            assertEquals(21, ModulesOverview.total(sections));
            assertTrue(all.contains("20") && all.contains("21"), all);
            int last = -1;
            for (ModuleGroups.Group group : ModuleGroups.ALL) {
                int at = all.indexOf(t.get(group.title()));
                assertTrue(at > last, language + " group order " + group.key() + "\n" + all);
                last = at;
                for (String id : group.ids()) {
                    String title = t.getModuleTitle(id);
                    assertTrue(all.contains(title), language + " " + id);
                    assertTrue(all.contains(t.getModuleDescription(id)), language + " description of " + id);
                }
            }
            assertTrue(all.contains(t.get(TranslationKey.STATUS_OFF)) && all.contains(t.get(TranslationKey.STATUS_ON)), language);
            assertTrue(all.contains(t.get(TranslationKey.MODULES_FOOTER_ADMIN).trim()), language);
        }
    }

    @Test
    void aPlayerSeesThePlayerFooterNotTheAdminOne() {
        Translator t = new Translator("en");
        List<String> lines = new ArrayList<>();
        ModulesCommand.send(sender(lines), t, id -> true, false);
        String all = String.join("\n", lines);
        assertTrue(all.contains(t.get(TranslationKey.MODULES_FOOTER_PLAYER)));
        assertTrue(!all.contains(t.get(TranslationKey.MODULES_FOOTER_ADMIN)));
    }

    @Test
    void theCommandIsGatedByItsPermission() {
        assertEquals("zn.modules", ModulesCommand.PERMISSION);
    }
}
