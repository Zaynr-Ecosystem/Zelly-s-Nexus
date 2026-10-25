/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.thor;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class ThorModule {
    private ThorModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        ThorService service = new ThorService(plugin);
        ThorSubcommand command = new ThorSubcommand(plugin, service);

        plugin.permission("zn.thor.admin", PermissionDefault.OP);
        plugin.permission("zn.admin.t2", PermissionDefault.OP, "zn.thor.admin");

        if (znCommand != null) {
            znCommand.registerHandler("thor", null, command);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "thor",
                    TranslationKey.THOR_DIALOG_TITLE,
                    TranslationKey.THOR_DIALOG_BODY,
                    DialogPalette.PASTEL_GOLD,
                    command::canUse,
                    78,
                    (player, back) -> {
                        ThorDialog.show(plugin, player, service, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                    }
            ));
        }

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("thor", command);
        aliases.put("lightning", command);
        plugin.registerRootAliases(aliases);

        return (System.nanoTime() - start) / 1_000_000;
    }
}
