/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.warps;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class WarpsModule {
    private WarpsModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        WarpsService service = new WarpsService(plugin);
        plugin.setWarpsService(service);
        plugin.onReload(service::loadConfig);
        WarpsSubcommand command = new WarpsSubcommand(plugin, service);

        plugin.permission("zn.warps.use", PermissionDefault.TRUE);
        plugin.permission("zn.warps.admin", PermissionDefault.OP, "zn.warps.use");

        if (znCommand != null) {
            znCommand.registerHandler("warps", "warp", command);
            znCommand.registerHandler("setwarp", null, "zn.warps.admin", null, SubcommandHandler.forward(command, "zn.warps.admin", "set"));
            znCommand.registerHandler("delwarp", null, "zn.warps.admin", null, SubcommandHandler.forward(command, "zn.warps.admin", "del"));
            znCommand.registerHandler("warpinfo", null, null, null, SubcommandHandler.forward(command, null, "info"));
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "warps",
                    TranslationKey.WARPS_DIALOG_TITLE,
                    TranslationKey.WARPS_DIALOG_BODY,
                    DialogPalette.PASTEL_MINT,
                    command::canUse,
                    36,
                    (player, back) -> {
                        WarpsDialog.show(plugin, player, service, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
                    }
            ));
        }

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("warps", command);
        aliases.put("warp", command);
        aliases.put("setwarp", SubcommandHandler.forward(command, "zn.warps.admin", "set"));
        aliases.put("delwarp", SubcommandHandler.forward(command, "zn.warps.admin", "del"));
        plugin.registerRootAliases(aliases);

        return (System.nanoTime() - start) / 1_000_000;
    }
}
