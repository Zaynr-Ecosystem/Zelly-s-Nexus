/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.itemedit;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.permissions.PermissionDefault;

public final class ItemEditModule {
    private ItemEditModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.ItemEditSettings settings) {
        long start = System.nanoTime();
        ItemStorage storage = new ItemStorage(plugin.getDataFolder().toPath());
        int loreLines = settings.loreLines();
        ItemEditSubcommand cmd = new ItemEditSubcommand(plugin::translator, storage, plugin.dialogs(), loreLines);
        if (znCommand != null) {
            znCommand.registerHandler("itemedit", "ie", cmd);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                    "itemedit",
                    TranslationKey.DIALOG_ROOT_ITEMEDIT,
                    TranslationKey.DIALOG_ROOT_ITEMEDIT_TIP,
                    DialogPalette.PASTEL_GOLD,
                    cmd::canUse,
                    70,
                    (player, back) -> ItemEditor.show(plugin.translator(), player, back)
            ));
        }
        plugin.permission(ItemEditSubcommand.PERMISSION, PermissionDefault.OP);
        plugin.permission(ItemEditSubcommand.LEGACY_PERMISSION, PermissionDefault.OP, ItemEditSubcommand.PERMISSION);
        plugin.registerRootAlias("itemedit", cmd);
        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("ie", cmd);
        aliases.put("rename", SubcommandHandler.forward(cmd, null, "rename"));
        aliases.put("lore", SubcommandHandler.forward(cmd, null, "lore"));
        plugin.registerRootAliases(aliases);
        return (System.nanoTime() - start) / 1_000_000;
    }
}
