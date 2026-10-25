/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.whitelist;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class WhitelistModule {
    private WhitelistModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        WhitelistService service = new WhitelistService(plugin);
        WhitelistSubcommand command = new WhitelistSubcommand(plugin, service);

        plugin.permission("zn.whitelist.admin", PermissionDefault.OP);
        plugin.permission("zn.whitelist.bypass", PermissionDefault.OP);
        plugin.permission("zn.admin.t3", PermissionDefault.OP, "zn.whitelist.admin");

        plugin.registerEvents("whitelist", new WhitelistListener(service));

        if (znCommand != null) {
            znCommand.registerHandler("whitelist", "wl", command);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "whitelist",
                    TranslationKey.WHITELIST_DIALOG_TITLE,
                    TranslationKey.WHITELIST_DIALOG_BODY,
                    DialogPalette.SOFT_BLUE,
                    command::canUse,
                    85,
                    (player, back) -> {
                        WhitelistDialog.show(plugin, player, service, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                    }
            ));
        }

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("whitelist", command);
        plugin.registerRootAliases(aliases);

        return (System.nanoTime() - start) / 1_000_000;
    }
}
