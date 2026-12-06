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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;

public final class PrankCommand extends ToolkitCommand {

    public PrankCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "prank", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        org.bukkit.command.CommandSender sender = source.getSender();
        if (!isClientModActive()) {
            domain.send(sender, TranslationKey.CLIENTMOD_FEATURE_DISABLED);
            return;
        }
        if (args.length == 0) {
            if (sender instanceof Player player && domain.plugin() != null) {
                dev.zellys.nexus.dialog.PrankDialog.show(domain.plugin(), player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
                return;
            }
            domain.send(sender, TranslationKey.TOOLKIT_PRANK_USAGE);
            return;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("menu")) {
            if (sender instanceof Player player && domain.plugin() != null) {
                dev.zellys.nexus.dialog.PrankDialog.show(domain.plugin(), player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
                return;
            }
            domain.send(sender, TranslationKey.CMD_PLAYER_ONLY);
            return;
        }

        if (args[0].equalsIgnoreCase("worlds")) {
            worlds(sender, args);
            return;
        }

        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }

        if (args.length == 1) {
            if (sender instanceof Player player && domain.plugin() != null) {
                dev.zellys.nexus.dialog.PrankDialog.showForTarget(domain.plugin(), player, target, dev.zellys.nexus.dialog.DialogOrigin.NONE);
                return;
            }
            domain.send(sender, TranslationKey.TOOLKIT_PRANK_USAGE);
            return;
        }

        String levelArg = args[1];
        TranslationKey prankKey = resolvePrankKey(levelArg);
        if (prankKey == null) {
            domain.send(sender, TranslationKey.TOOLKIT_PRANK_INVALID_LEVEL);
            return;
        }

        domain.runOnOwner(target, () -> {
            if (domain.plugin() != null && domain.plugin().worldProfiles() != null) {
                var profile = domain.plugin().worldProfiles().resolve(target.getWorld());
                if (profile != null && !profile.allowPranks()) {
                    domain.send(sender, TranslationKey.CMD_MODULE_DISABLED, domain.translator().getModuleTitle("toolkit"));
                    return;
                }
            }
            if (domain.plugin() != null && domain.plugin().config() != null) {
                String world = target.getWorld().getName();
                if (!domain.plugin().config().toolkit().prankAllowedIn(world)) {
                    domain.send(sender, TranslationKey.TOOLKIT_PRANK_WORLD_DISABLED, world, world);
                    return;
                }
            }
            domain.send(target, prankKey);
            domain.send(sender, TranslationKey.TOOLKIT_PRANK_EXECUTED, target.getName(), levelArg);
        });
    }

    /** {@code /zn prank worlds [world|all]}: no argument opens the picker, a name toggles it. Admins only. */
    private void worlds(org.bukkit.command.CommandSender sender, String[] args) {
        ZellysNexus plugin = domain.plugin();
        if (plugin == null || !PermissionTiers.admin(sender)) {
            domain.send(sender, TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        if (args.length == 1) {
            if (sender instanceof Player player) {
                dev.zellys.nexus.dialog.PrankDialog.showWorlds(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
                return;
            }
            domain.send(sender, TranslationKey.TOOLKIT_PRANK_WORLD_LIST,
                    String.join(", ", plugin.config().toolkit().prankWorlds()));
            return;
        }
        if (args[1].equalsIgnoreCase("all")) {
            if (PrankWorlds.save(plugin, List.of("*"))) {
                domain.send(sender, TranslationKey.TOOLKIT_PRANK_WORLD_ALL);
            }
            return;
        }
        List<String> loaded = plugin.getServer().getWorlds().stream().map(org.bukkit.World::getName).toList();
        String world = loaded.stream().filter(name -> name.equalsIgnoreCase(args[1])).findFirst().orElse(null);
        if (world == null) {
            domain.send(sender, TranslationKey.TOOLKIT_PRANK_WORLD_UNKNOWN, args[1], String.join(", ", loaded));
            return;
        }
        if (PrankWorlds.save(plugin, PrankWorlds.toggle(plugin.config().toolkit().prankWorlds(), loaded, world))) {
            domain.send(sender, plugin.config().toolkit().prankAllowedIn(world)
                    ? TranslationKey.TOOLKIT_PRANK_WORLD_ON : TranslationKey.TOOLKIT_PRANK_WORLD_OFF, world);
        }
    }

    private TranslationKey resolvePrankKey(String levelArg) {
        return switch (levelArg) {
            case "1" -> TranslationKey.TOOLKIT_PRANK_LEVEL1;
            case "2" -> TranslationKey.TOOLKIT_PRANK_LEVEL2;
            case "3" -> TranslationKey.TOOLKIT_PRANK_LEVEL3;
            case "4" -> TranslationKey.TOOLKIT_PRANK_LEVEL4;
            case "5" -> TranslationKey.TOOLKIT_PRANK_LEVEL5;
            case "5.5", "6" -> TranslationKey.TOOLKIT_PRANK_LEVEL6;
            default -> null;
        };
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (!isClientModActive()) {
            return List.of();
        }
        boolean admin = PermissionTiers.admin(source.getSender());
        if (args.length <= 1) {
            List<String> first = new ArrayList<>(domain.playerNames(args, 0));
            if (admin) {
                first.addAll(domain.startingWith(List.of("worlds"), args, 0));
            }
            return first;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("worlds")) {
            if (!admin || domain.plugin() == null) {
                return List.of();
            }
            List<String> options = new ArrayList<>(List.of("all"));
            domain.plugin().getServer().getWorlds().forEach(w -> options.add(w.getName()));
            return domain.startingWith(options, args, 1);
        }
        if (args.length == 2) {
            return domain.startingWith(List.of("1", "2", "3", "4", "5", "5.5", "6"), args, 1);
        }
        return List.of();
    }

    private boolean isClientModActive() {
        if (domain.plugin() != null) {
            return domain.plugin().isClientModActive();
        }
        return dev.zellys.nexus.integration.ClientModBridge.currentEnvironment(null).isClientModActive();
    }
}
