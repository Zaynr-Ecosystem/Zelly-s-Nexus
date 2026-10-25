/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.motd;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class MotdModule {
    private MotdModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        MotdService service = new MotdService(plugin);
        MotdSubcommand command = new MotdSubcommand(plugin, service);

        plugin.permission("zn.motd.admin", PermissionDefault.OP);
        plugin.permission("zn.admin.t3", PermissionDefault.OP, "zn.motd.admin");

        plugin.registerEvents("motd", new MotdListener(service));

        if (znCommand != null) {
            znCommand.registerHandler("motd", null, command);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "motd",
                    TranslationKey.MOTD_DIALOG_TITLE,
                    TranslationKey.MOTD_DIALOG_BODY,
                    DialogPalette.PASTEL_GOLD,
                    command::canUse,
                    90,
                    (player, back) -> {
                        MotdDialog.show(plugin, player, service, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                    }
            ));
        }

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("motd", command);
        plugin.registerRootAliases(aliases);

        return (System.nanoTime() - start) / 1_000_000;
    }
}
