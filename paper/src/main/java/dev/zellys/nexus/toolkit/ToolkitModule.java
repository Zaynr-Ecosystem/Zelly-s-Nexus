/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.toolkit;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.KitCommands;
import dev.zellys.nexus.toolkit.commands.ModerationCommands;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import dev.zellys.nexus.toolkit.commands.ServerCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class ToolkitModule {
    private static List<DomainCommands> activeDomains;

    public static List<DomainCommands> activeDomains() {
        return activeDomains;
    }

    private ToolkitModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.ToolkitSettings settings) {
        long start = System.nanoTime();

        ToolkitData data = new ToolkitData(plugin);
        data.setTprRange(settings.rtpMin(), settings.rtpMax());

        plugin.registerEvents("toolkit", new ToolkitListener(plugin, data));
        plugin.registerEvents("toolkit", new dev.zellys.nexus.dialog.PrankInventoryListener());

        List<DomainCommands> domains = List.of(
                new TeleportCommands(plugin, data, plugin.translator(), settings.tpaTimeoutSeconds()),
                new PlayerCommands(plugin, data, plugin.translator(), settings.nearRadius()),
                new ServerCommands(plugin, data, plugin.translator()),
                new KitCommands(plugin, data, plugin.translator()),
                new ModerationCommands(plugin, data, plugin.translator(), settings.burnTicks()),
                new dev.zellys.nexus.toolkit.commands.ItemsCommands(plugin, data, plugin.translator())
        );
        activeDomains = domains;
        ToolkitSubcommand command = new ToolkitSubcommand(plugin, data, domains);
        if (znCommand != null) {
            znCommand.registerCommand("toolkit", "tools", command);
            for (DomainCommands domain : domains) {
                if (domain instanceof PlayerCommands) {
                    SubcommandHandler prankHandler = domain.handler("prank");
                    if (prankHandler != null) {
                        znCommand.registerHandler("prank", "pranks", prankHandler.permission(), null, prankHandler);
                    }
                }
                if (domain instanceof ModerationCommands) {
                    SubcommandHandler banHandler = domain.handler("ban");
                    if (banHandler != null) {
                        znCommand.registerHandler("ban", null, banHandler.permission(), null, banHandler);
                    }
                }
            }
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "toolkit",
                    TranslationKey.DIALOG_ROOT_TOOLKIT,
                    TranslationKey.DIALOG_ROOT_TOOLKIT_TIP,
                    DialogPalette.SOFT_BLUE,
                    command::canUse,
                    30,
                    (player, back) -> ToolkitMenu.showMain(plugin.translator(), command, data, player, back)
            ));
        }

        plugin.permission("zn.toolkit.admin", PermissionDefault.OP);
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
        plugin.registerRootAliases(rootAliases(domains));

        return (System.nanoTime() - start) / 1_000_000;
    }

    public static Map<String, SubcommandHandler> rootAliases(List<DomainCommands> domains) {
        Map<String, SubcommandHandler> all = new LinkedHashMap<>();
        for (DomainCommands domain : domains) {
            all.putAll(domain.handlers());
        }
        all.remove("prank");
        all.put("ec", all.get("enderchest"));
        all.put("wb", all.get("workbench"));
        return all;
    }
}
