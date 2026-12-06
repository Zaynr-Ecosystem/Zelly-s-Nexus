/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.toolkit.commands.kits;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.dialog.KitBuilderDialog;
import dev.zellys.nexus.kits.KitItems;
import dev.zellys.nexus.kits.KitPreset;
import dev.zellys.nexus.kits.KitPresets;
import dev.zellys.nexus.kits.KitsModule;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class CreateKitCommand extends KitSubcommand {

    public CreateKitCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "createkit", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            if (domain.plugin() != null) {
                KitBuilderDialog.create(domain.plugin(), player, () -> { });
            } else {
                domain.send(player, TranslationKey.TOOLKIT_USAGE_KIT, "createkit");
            }
            return;
        }
        long cooldown = 0L;
        if (args.length >= 2) {
            try {
                cooldown = Long.parseLong(args[1]);
            } catch (NumberFormatException e) {
                domain.send(player, TranslationKey.TOOLKIT_USAGE_KIT, "createkit");
                return;
            }
        }
        String presetId = args.length >= 3 ? args[2].toLowerCase() : KitPresets.OWN_INVENTORY;
        List<ItemStack> items = new ArrayList<>();
        if (KitPresets.OWN_INVENTORY.equals(presetId)) {
            for (ItemStack stack : player.getInventory().getContents()) {
                if (stack != null && !stack.getType().isAir()) {
                    items.add(stack.clone());
                }
            }
        } else {
            KitPreset preset = KitPresets.find(presetId).orElse(null);
            if (preset == null) {
                domain.send(player, TranslationKey.TOOLKIT_KIT_PRESET_UNKNOWN, presetId, String.join(", ", presetNames()));
                return;
            }
            items.addAll(KitItems.build(preset, KitsModule.settings().rules()));
        }
        data.kits.put(args[0].toLowerCase(), new ToolkitData.Kit(args[0], cooldown, items.toArray(new ItemStack[0]), new ConcurrentHashMap<>()));
        data.saveKits();
        domain.send(player, TranslationKey.TOOLKIT_KIT_CREATED, args[0]);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 2) {
            return domain.startingWith(List.of("0", "60", "300", "3600", "86400"), args, 1);
        }
        if (args.length == 3) {
            return domain.startingWith(presetNames(), args, 2);
        }
        return List.of();
    }

    private static List<String> presetNames() {
        List<String> names = new ArrayList<>(KitPresets.ids());
        names.add(KitPresets.OWN_INVENTORY);
        return names;
    }
}
