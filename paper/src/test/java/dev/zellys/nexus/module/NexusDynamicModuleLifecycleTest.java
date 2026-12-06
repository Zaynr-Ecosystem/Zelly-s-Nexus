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
        assertNull(ZnRootCommand.moduleFor("sethome"));
        assertNull(ZnRootCommand.moduleFor("delhome"));
        assertEquals("homes", ZnRootCommand.moduleFor("homes"));
        assertNull(ZnRootCommand.moduleFor("warp"));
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
        assertNull(zn.modules().get("tm"));

        zn.unregister("testmodule");
        assertNull(zn.modules().get("testmodule"));
        assertNull(zn.modules().get("tm"));
    }
}
