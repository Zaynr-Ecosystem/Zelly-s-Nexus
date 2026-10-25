/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.servercontrol;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class ServerControlModule {
    private ServerControlModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        ServerControlService service = new ServerControlService(plugin);
        ServerControlSubcommand command = new ServerControlSubcommand(plugin, service);

        plugin.permission("zn.servercontrol.admin", PermissionDefault.OP);
        plugin.permission("zn.admin.owner", PermissionDefault.OP, "zn.servercontrol.admin");

        if (znCommand != null) {
            znCommand.registerHandler("servercontrol", "sc", command);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "servercontrol",
                    TranslationKey.SERVERCONTROL_DIALOG_TITLE,
                    TranslationKey.SERVERCONTROL_DIALOG_BODY,
                    DialogPalette.PASTEL_CORAL,
                    command::canUse,
                    80,
                    (player, back) -> {
                        ServerControlDialog.show(plugin, player, service, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                    }
            ));
        }

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("stop", SubcommandHandler.forward(command, null, "stop"));
        aliases.put("restart", SubcommandHandler.forward(command, null, "restart"));
        aliases.put("restart-cancel", SubcommandHandler.forward(command, null, "cancel"));
        plugin.registerRootAliases(aliases);

        return (System.nanoTime() - start) / 1_000_000;
    }
}
