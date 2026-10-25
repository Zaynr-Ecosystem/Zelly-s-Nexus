/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.clans;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.command.SubcommandHandler;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;
import dev.zellys.nexus.config.ModulePaths;

public final class ClanModule {
    private ClanModule() {
    }

    public static ClanService enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.ClanSettings settings) {
        long start = System.nanoTime();
        ClanService service = new ClanService(new YamlStore(ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "clans", "clans.yml")), settings.inviteSeconds(), settings.maxNameLength(), settings.friendlyFireDefault());
        plugin.registerEvents("clans", new ClanListener(service));
        ClanSubcommand cmd = new ClanSubcommand(plugin::translator, service, plugin.dialogs());
        if (znCommand != null) {
            znCommand.registerHandler("clans", "clan", cmd);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "clans",
                    TranslationKey.DIALOG_ROOT_CLANS,
                    TranslationKey.DIALOG_ROOT_CLANS_TIP,
                    DialogPalette.PASTEL_MINT,
                    cmd::canUse,
                    60,
                    (player, back) -> ClanMenu.show(plugin.translator(), service, player, back)
            ));
        }
        plugin.permission(ClanSubcommand.PLAYER_PERMISSION, PermissionDefault.TRUE);
        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("clan", cmd);
        aliases.put("clans", cmd);
        plugin.registerRootAliases(aliases);
        return service;
    }
}
