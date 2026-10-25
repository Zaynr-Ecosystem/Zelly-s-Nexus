/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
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
                dev.zellys.nexus.dialog.PrankDialog.showInventoryMenu(domain.plugin(), player, null);
                return;
            }
            domain.send(sender, TranslationKey.CMD_PLAYER_ONLY);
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

        if (domain.plugin() != null && domain.plugin().worldProfiles() != null) {
            var profile = domain.plugin().worldProfiles().resolve(target.getWorld());
            if (profile != null && !profile.allowPranks()) {
                domain.send(sender, TranslationKey.CMD_MODULE_DISABLED);
                return;
            }
        }

        domain.runOnOwner(target, () -> {
            domain.send(target, prankKey);
        });

        domain.send(sender, TranslationKey.TOOLKIT_PRANK_EXECUTED, target.getName(), levelArg);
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
        if (args.length <= 1) {
            return domain.playerNames(args, 0);
        }
        if (args.length == 2) {
            return domain.startingWith(List.of("1", "2", "3", "4", "5", "5.5", "6"), args, 1);
        }
        return List.of();
    }
}
