/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may obtain a copy of the License at
 * <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus/blob/main/LICENSE>.
 */
package dev.zellys.nexus.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class NexusDynamicModuleLifecycleTest {

    @Test
    void testToolkitConvenienceSubcommands() {
        assertEquals("toolkit", ZnRootCommand.moduleFor("ban"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("tempban"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("unban"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("kick"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("mute"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("heal"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("fly"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("god"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("spawn"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("back"));
        assertEquals("homes", ZnRootCommand.moduleFor("sethome"));
        assertEquals("homes", ZnRootCommand.moduleFor("delhome"));
        assertEquals("homes", ZnRootCommand.moduleFor("homes"));
        assertEquals("warps", ZnRootCommand.moduleFor("warp"));
        assertEquals("warps", ZnRootCommand.moduleFor("warps"));
    }

    @Test
    void testAutoReloadSettingsDefaults() {
        YamlConfiguration yaml = new YamlConfiguration();
        NexusConfig config = NexusConfig.load(null, yaml);
        assertNotNull(config.autoReload());
        assertTrue(config.autoReload().enabled());
        assertEquals(3, config.autoReload().checkIntervalSeconds());
        assertTrue(config.autoReload().notifyAdmins());

        yaml.set("auto_reload.enabled", false);
        yaml.set("auto_reload.check_interval_seconds", 10);
        yaml.set("auto_reload.notify_admins", false);
        NexusConfig custom = NexusConfig.load(null, yaml);
        assertFalse(custom.autoReload().enabled());
        assertEquals(10, custom.autoReload().checkIntervalSeconds());
        assertFalse(custom.autoReload().notifyAdmins());
    }

    @Test
    void testCommandUnregistration() {
        Translator translator = new Translator("en");
        ZnRootCommand zn = new ZnRootCommand(translator);
        zn.register("testmodule", "tm", (source, args) -> {});
        assertNotNull(zn.modules().get("testmodule"));
        assertNotNull(zn.modules().get("tm"));

        zn.unregister("testmodule");
        assertNull(zn.modules().get("testmodule"));
        assertNull(zn.modules().get("tm"));
    }
}
