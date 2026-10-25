/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.homes;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class HomesModule {
    private HomesModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        HomesService service = new HomesService(plugin);
        plugin.setHomesService(service);
        plugin.onReload(service::loadConfig);
        HomesSubcommand command = new HomesSubcommand(plugin, service);

        plugin.permission("zn.homes.use", PermissionDefault.TRUE);
        plugin.permission("zn.homes.admin", PermissionDefault.OP, "zn.homes.use");

        if (znCommand != null) {
            znCommand.registerHandler("homes", "home", command);
            znCommand.registerHandler("sethome", null, SubcommandHandler.forward(command, null, "set"));
            znCommand.registerHandler("delhome", null, SubcommandHandler.forward(command, null, "del"));
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "homes",
                    TranslationKey.HOMES_DIALOG_TITLE,
                    TranslationKey.HOMES_DIALOG_BODY,
                    DialogPalette.PASTEL_PURPLE,
                    command::canUse,
                    35,
                    (player, back) -> {
                        HomesDialog.show(plugin, player, service, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
                    }
            ));
        }

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("homes", command);
        aliases.put("home", command);
        aliases.put("sethome", SubcommandHandler.forward(command, null, "set"));
        aliases.put("delhome", SubcommandHandler.forward(command, null, "del"));
        plugin.registerRootAliases(aliases);

        return (System.nanoTime() - start) / 1_000_000;
    }
}
