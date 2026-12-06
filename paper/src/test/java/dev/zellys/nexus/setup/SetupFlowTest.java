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
package dev.zellys.nexus.setup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.config.ModuleLayout;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.dialog.SetupDialog;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SetupFlowTest {
    private static final long DAY = 86_400_000L;

    @TempDir
    Path dir;

    private Plugin plugin;

    @BeforeEach
    void setup() throws Exception {
        plugin = (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[] {Plugin.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getDataFolder" -> dir.toFile();
                    case "getLogger" -> Logger.getLogger("NexusTest");
                    case "getName" -> "ZellysNexus";
                    default -> null;
                });
        new YamlConfiguration().save(dir.resolve("config.yml").toFile());
        for (String module : NexusConfig.MODULE_IDS) {
            writeModule(module, false);
        }
    }

    private void writeModule(String module, boolean enabled) throws Exception {
        Path folder = ModuleLayout.moduleDir(dir, module);
        Files.createDirectories(folder);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("enabled", enabled);
        yaml.save(folder.resolve("config.yml").toFile());
    }

    private Set<String> enabledModules() {
        Set<String> on = new HashSet<>();
        for (String module : NexusConfig.MODULE_IDS) {
            if (YamlConfiguration.loadConfiguration(ModuleLayout.configFile(dir.toFile(), module)).getBoolean("enabled")) {
                on.add(module);
            }
        }
        return on;
    }

    @Test
    void enableAllTurnsOnEveryModuleAndReportsOnlyTheOnesThatWereOff() throws Exception {
        writeModule("toolkit", true);
        List<String> changed = SetupModules.enable(plugin, NexusConfig.MODULE_IDS);
        assertEquals(20, changed.size());
        assertFalse(changed.contains("toolkit"));
        assertEquals(Set.copyOf(NexusConfig.MODULE_IDS), enabledModules());
        assertEquals(21, enabledModules().size());
        assertEquals(List.of(), SetupModules.enable(plugin, NexusConfig.MODULE_IDS));
    }

    @Test
    void onlyAuthAsksForAConfirmationAndOnlyWhileItIsOff() {
        assertTrue(SetupDialog.needsConfirmation(false));
        assertFalse(SetupDialog.needsConfirmation(true));
    }

    @Test
    void unknownModuleFileFailsWithoutHalfApplying() throws Exception {
        Files.delete(ModuleLayout.configFile(dir.toFile(), "jail").toPath());
        assertNull(SetupModules.enable(plugin, List.of("toolkit", "jail", "warps")));
        assertNull(RecommendedService.setEnabled(plugin, "jail", true));
    }

    @Test
    void aFreshInstallStartsThePendingGuideAndAnAdminLookingAtTheModulesClosesIt() throws Exception {
        SetupState.load(plugin).markFreshInstall();
        assertTrue(RecommendedService.setupPending(plugin));
        SetupModules.enable(plugin, NexusConfig.MODULE_IDS);
        assertTrue(RecommendedService.setupPending(plugin), "turning modules on is not looking at them");
        SetupState.load(plugin).markCompleted();
        assertFalse(RecommendedService.setupPending(plugin));
        writeModule("toolkit", false);
        assertFalse(RecommendedService.setupPending(plugin), "turning modules off never reopens it");
    }

    @Test
    void markFreshInstallNeverReopensAGuideThatIsAlreadyDone() {
        SetupState.load(plugin).markCompleted();
        SetupState.load(plugin).markFreshInstall();
        assertTrue(SetupState.load(plugin).completed());
    }

    @Test
    void consoleBannerIsRecordedOnceAndSurvivesARestart() {
        assertFalse(SetupState.load(plugin).exists());
        assertFalse(SetupState.load(plugin).consoleBannerShown());
        SetupState.load(plugin).markConsoleBannerShown();
        assertTrue(SetupState.load(plugin).exists());
        assertTrue(SetupState.load(plugin).consoleBannerShown());
        assertTrue(Files.exists(dir.resolve("data/setup-state.yml")));
    }

    @Test
    void eachAdminIsNotifiedOnceThenRemindedOnlyAfterTheConfiguredDays() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        long now = 1_000 * DAY;
        SetupState state = SetupState.load(plugin);
        assertTrue(state.shouldNotifyAdmin(first, now, 7));
        state.markAdminNotified(first, now);
        state = SetupState.load(plugin);
        assertFalse(state.shouldNotifyAdmin(first, now + DAY, 7));
        assertFalse(state.shouldNotifyAdmin(first, now + 6 * DAY, 7));
        assertTrue(state.shouldNotifyAdmin(first, now + 7 * DAY, 7));
        assertTrue(state.shouldNotifyAdmin(second, now + DAY, 7), "a second admin is told too");
        assertFalse(state.shouldNotifyAdmin(first, now + 365 * DAY, 0), "0 days means never remind");
        assertTrue(state.isNotified(first));
        assertFalse(state.isNotified(second));
        assertEquals(1, state.adminsNotified());
    }
}
