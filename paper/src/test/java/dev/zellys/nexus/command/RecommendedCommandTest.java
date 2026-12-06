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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.EcosystemRecommended;
import dev.zellys.nexus.config.EcosystemRecommended.EcosystemPlugin;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.RecommendedService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

class RecommendedCommandTest {

    @TempDir
    Path tempDir;

    private ZellysNexus plugin;
    private CommandSourceStack source;
    private List<String> messages;

    @BeforeEach
    void setup() throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        YamlConfiguration root = new YamlConfiguration();
        root.set("language", "en");
        root.save(tempDir.resolve("config.yml").toFile());
        for (String mod : NexusConfig.MODULE_IDS) {
            Path modDir = dev.zellys.nexus.config.ModuleLayout.moduleDir(tempDir, mod);
            Files.createDirectories(modDir);
            YamlConfiguration modConf = new YamlConfiguration();
            modConf.set("enabled", false);
            modConf.save(modDir.resolve("config.yml").toFile());
        }

        setField(plugin, "translator", new Translator("en"));
        setField(org.bukkit.plugin.java.JavaPlugin.class, plugin, "dataFolder", tempDir.toFile());
        setField(org.bukkit.plugin.java.JavaPlugin.class, plugin, "logger", Logger.getLogger("NexusTest"));

        messages = new ArrayList<>();
        CommandSender sender = (ConsoleCommandSender) Proxy.newProxyInstance(
                ConsoleCommandSender.class.getClassLoader(),
                new Class<?>[]{ConsoleCommandSender.class},
                (p, m, a) -> switch (m.getName()) {
                    case "hasPermission" -> true;
                    case "isOp" -> true;
                    case "sendMessage", "sendActionBar" -> {
                        if (a != null && a.length > 0 && a[0] instanceof Component c) {
                            messages.add(PlainTextComponentSerializer.plainText().serialize(c));
                        }
                        yield null;
                    }
                    default -> null;
                });

        source = (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[]{CommandSourceStack.class},
                (p, m, a) -> "getSender".equals(m.getName()) ? sender : null);
    }

    @Test
    void trioCascadeConfiguresAllAndUndoCascadesCleanly() {
        List<String> dispatched = new ArrayList<>();
        Set<EcosystemPlugin> trio = EnumSet.of(EcosystemPlugin.NEXUS, EcosystemPlugin.GUARD, EcosystemPlugin.BLOCKPROT_RELOADED);
        RecommendedCommand cmd = new RecommendedCommand(plugin, () -> trio, (s, c) -> {
            assertTrue(EcosystemRecommended.isExternalCascadeActive());
            dispatched.add(c);
            return true;
        }, () -> {});

        cmd.execute(source, new String[]{"all"});
        assertFalse(EcosystemRecommended.isExternalCascadeActive());
        assertTrue(YamlConfiguration.loadConfiguration(tempDir.resolve("config.yml").toFile())
                .getBoolean(RecommendedService.marker(plugin, "config")));
        assertEquals(List.of("zg recommended all", "bp recommended all"), dispatched);

        dispatched.clear();
        cmd.execute(source, new String[]{"undo", "all", "exclude", "bpr"});
        assertEquals(List.of("zg recommended undo all"), dispatched);
    }

    @Test
    void excludeDirectShortcutAppliesRemainingPluginsAndRejectsUnknownExclude() {
        List<String> dispatched = new ArrayList<>();
        Set<EcosystemPlugin> trio = EnumSet.of(EcosystemPlugin.NEXUS, EcosystemPlugin.GUARD, EcosystemPlugin.BLOCKPROT_RELOADED);
        RecommendedCommand cmd = new RecommendedCommand(plugin, () -> trio, (s, c) -> {
            dispatched.add(c);
            return true;
        }, () -> {});

        cmd.execute(source, new String[]{"exclude", "nexus"});
        assertFalse(YamlConfiguration.loadConfiguration(tempDir.resolve("config.yml").toFile())
                .getBoolean(RecommendedService.marker(plugin, "config"), false));
        assertEquals(List.of("zg recommended all", "bp recommended all"), dispatched);

        dispatched.clear();
        cmd.execute(source, new String[]{"all", "exclude", "nonexistent"});
        assertTrue(dispatched.isEmpty());
    }

    @Test
    void bareCommandEnablesTheRecommendedModulesHomesIncluded() throws Exception {
        RecommendedCommand cmd = new RecommendedCommand(plugin, () -> EnumSet.of(EcosystemPlugin.NEXUS), (s, c) -> true, () -> {});
        cmd.execute(source, new String[0]);
        assertTrue(RecommendedService.RECOMMENDED_MODULES.contains("homes"));
        YamlConfiguration root = YamlConfiguration.loadConfiguration(tempDir.resolve("config.yml").toFile());
        for (String module : RecommendedService.RECOMMENDED_MODULES) {
            assertTrue(root.getBoolean("recommended_module_" + module + "_applied"), module);
        }
    }

    @Test
    void recommendedTargetsShowTranslatedNames() {
        Translator es = new Translator("es");
        assertEquals("los módulos recomendados", RecommendedCommand.targetName(es, RecommendedService.MODULES));
        assertEquals("los ajustes globales", RecommendedCommand.targetName(es, RecommendedService.CONFIG));
        assertEquals("todos los módulos", RecommendedCommand.targetName(es, RecommendedService.ALL));
    }

    @Test
    void aSingleModuleIsNotARecommendedTarget() {
        assertFalse(RecommendedService.targets().contains("auth"));
        assertEquals(RecommendedService.Result.UNKNOWN_TARGET, RecommendedService.apply(plugin, "auth", false));
        assertEquals(RecommendedService.Result.UNKNOWN_TARGET, RecommendedService.undo(plugin, "auth"));
    }

    @Test
    void dynamicTabCompletionAdaptsToTrioDuoAndSolo() {
        Set<EcosystemPlugin> trio = EnumSet.of(EcosystemPlugin.NEXUS, EcosystemPlugin.GUARD, EcosystemPlugin.BLOCKPROT_RELOADED);
        RecommendedCommand trioCmd = new RecommendedCommand(plugin, () -> trio, (s, c) -> true, () -> {});

        assertTrue(trioCmd.suggest(source, new String[]{""}).contains("exclude"));
        assertEquals(List.of("exclude", "force"), List.copyOf(trioCmd.suggest(source, new String[]{"all", ""})));
        assertEquals(List.of("bpr", "guard", "nexus"), List.copyOf(trioCmd.suggest(source, new String[]{"all", "exclude", ""})));
        assertEquals(List.of("bpr", "guard"), List.copyOf(trioCmd.suggest(source, new String[]{"all", "exclude", "nexus", ""})));
        assertTrue(trioCmd.suggest(source, new String[]{"all", "exclude", "nexus", "guard", ""}).isEmpty());

        Set<EcosystemPlugin> duo = EnumSet.of(EcosystemPlugin.NEXUS, EcosystemPlugin.BLOCKPROT_RELOADED);
        RecommendedCommand duoCmd = new RecommendedCommand(plugin, () -> duo, (s, c) -> true, () -> {});
        assertEquals(List.of("bpr", "nexus"), List.copyOf(duoCmd.suggest(source, new String[]{"exclude", ""})));
        assertTrue(duoCmd.suggest(source, new String[]{"exclude", "bpr", ""}).isEmpty());

        Set<EcosystemPlugin> solo = EnumSet.of(EcosystemPlugin.NEXUS);
        RecommendedCommand soloCmd = new RecommendedCommand(plugin, () -> solo, (s, c) -> true, () -> {});
        assertFalse(soloCmd.suggest(source, new String[]{""}).contains("exclude"));
        assertEquals(List.of("force"), List.copyOf(soloCmd.suggest(source, new String[]{"all", ""})));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        setField(target.getClass(), target, name, value);
    }

    private static void setField(Class<?> cls, Object target, String name, Object value) throws Exception {
        Field f = cls.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}
