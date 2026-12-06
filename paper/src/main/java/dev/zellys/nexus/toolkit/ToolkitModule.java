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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.KitCommands;
import dev.zellys.nexus.toolkit.commands.ModerationCommands;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import dev.zellys.nexus.toolkit.commands.ServerCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import java.util.List;
import org.bukkit.permissions.PermissionDefault;

public final class ToolkitModule {
    private static List<DomainCommands> activeDomains;
    private static volatile ToolkitData activeData;
    private static volatile AfkService activeAfk;

    public static AfkService afk() {
        return activeAfk;
    }

    public static ToolkitData activeData() {
        return activeData;
    }

    /** Whether {@code receiver} ignores {@code sender}; false while the toolkit module is off. */
    public static boolean ignores(java.util.UUID receiver, java.util.UUID sender) {
        ToolkitData data = activeData;
        return data != null && data.isIgnoring(receiver, sender);
    }

    public static List<DomainCommands> activeDomains() {
        return activeDomains;
    }

    public static void disable() {
        ToolkitData current = activeData;
        AfkService afk = activeAfk;
        activeAfk = null;
        if (afk != null) {
            afk.stop();
        }
        activeData = null;
        activeDomains = null;
        if (current != null) {
            current.flush();
        }
    }

    private ToolkitModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.ToolkitSettings settings) {
        long start = System.nanoTime();

        ToolkitData data = new ToolkitData(plugin);
        activeData = data;
        plugin.onPlayerErase("toolkit", person -> data.forget(person.ids(), person.names()));
        data.setTprRange(settings.rtpMin(), settings.rtpMax());

        plugin.registerEvents("toolkit", new ToolkitListener(plugin, data));
        java.io.File toolkitConfig = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "toolkit");
        AfkService afk = new AfkService(plugin, data, AfkService.Settings.load(toolkitConfig));
        activeAfk = afk;
        plugin.registerEvents("toolkit", afk);
        afk.start();

        List<DomainCommands> domains = List.of(
                new TeleportCommands(plugin, data, plugin.translator(), settings.tpaTimeoutSeconds()),
                new PlayerCommands(plugin, data, plugin.translator(), settings.nearRadius()),
                new ServerCommands(plugin, data, plugin.translator()),
                new KitCommands(plugin, data, plugin.translator()),
                new ModerationCommands(plugin, data, plugin.translator(), settings.burnTicks()),
                new dev.zellys.nexus.toolkit.commands.ItemsCommands(plugin, data, plugin.translator())
        );
        activeDomains = domains;
        for (DomainCommands domain : domains) {
            if (domain instanceof TeleportCommands tc) {
                tc.updateBackAccess(settings.backOpenToAll());
            }
        }
        ToolkitSubcommand command = new ToolkitSubcommand(plugin, data, domains);
        if (znCommand != null) {
            znCommand.registerCommand("toolkit", null, command);
            for (DomainCommands domain : domains) {
                if (domain instanceof PlayerCommands) {
                    SubcommandHandler prankHandler = domain.handler("prank");
                    if (prankHandler != null) {
                        znCommand.registerHandler("prank", null, prankHandler.permission(), null, prankHandler);
                    }
                }
                if (domain instanceof ModerationCommands) {
                    SubcommandHandler banHandler = domain.handler("ban");
                    if (banHandler != null) {
                        znCommand.registerHandler("ban", null, banHandler.permission(), null, banHandler);
                    }
                }
            }
        }

        plugin.permission("zn.toolkit.admin", PermissionDefault.OP);
        plugin.permission("zn.kit.admin", PermissionDefault.OP);
        plugin.permission("zn.toolkit.mod", PermissionDefault.OP);
        plugin.permission("zn.toolkit.heal", PermissionDefault.OP);
        plugin.permission("zn.toolkit.feed", PermissionDefault.OP);
        plugin.permission("zn.toolkit.fly", PermissionDefault.OP);
        plugin.permission("zn.toolkit.god", PermissionDefault.OP);
        plugin.permission("zn.toolkit.workbench", PermissionDefault.OP);
        plugin.permission("zn.toolkit.enderchest", PermissionDefault.OP);
        plugin.permission("zn.toolkit.disposal", PermissionDefault.OP);
        plugin.permission("zn.toolkit.hat", PermissionDefault.OP);
        plugin.permission("zn.toolkit.prank", PermissionDefault.OP);
        plugin.permission("zn.toolkit.bypass.cooldown", PermissionDefault.OP);
        plugin.permission("zn.toolkit.bypass.warmup", PermissionDefault.OP);
        plugin.permission("zn.toolkit.afk.exempt", PermissionDefault.OP);
        plugin.permission(dev.zellys.nexus.toolkit.commands.player.MailCommand.SENDALL_PERMISSION, PermissionDefault.OP);
        plugin.onModuleReload("toolkit", () -> {
            afk.update(AfkService.Settings.load(toolkitConfig));
            NexusConfig.ToolkitSettings s = plugin.config().toolkit();
            if (s != null) {
                data.setTprRange(s.rtpMin(), s.rtpMax());
                for (DomainCommands domain : domains) {
                    if (domain instanceof TeleportCommands tc) {
                        tc.update(s.tpaTimeoutSeconds());
                        tc.updateBackAccess(s.backOpenToAll());
                    } else if (domain instanceof PlayerCommands pc) {
                        pc.update(s.nearRadius());
                    } else if (domain instanceof ModerationCommands mc) {
                        mc.update(s.burnTicks());
                    }
                }
            }
        });

        return (System.nanoTime() - start) / 1_000_000;
    }
}
