/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.jail;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class JailModule {
    private JailModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        JailService service = new JailService(plugin);
        JailSubcommand command = new JailSubcommand(plugin, service);

        plugin.permission("zn.jail.admin", PermissionDefault.OP);
        plugin.permission("zn.admin.t1", PermissionDefault.OP, "zn.jail.admin");

        plugin.registerEvents("jail", new JailListener(plugin, service));

        if (znCommand != null) {
            znCommand.registerHandler("jail", null, command);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "jail",
                    TranslationKey.JAIL_DIALOG_TITLE,
                    TranslationKey.JAIL_DIALOG_BODY,
                    DialogPalette.PASTEL_CORAL,
                    command::canUse,
                    75,
                    (player, back) -> {
                        JailDialog.show(plugin, player, service, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                    }
            ));
        }

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("jail", command);
        aliases.put("unjail", SubcommandHandler.forward(command, null, "unjail"));
        plugin.registerRootAliases(aliases);

        return (System.nanoTime() - start) / 1_000_000;
    }
}
