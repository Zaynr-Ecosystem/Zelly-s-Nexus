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
package dev.zellys.nexus.command;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;

public final class RecommendedCommand implements SubcommandHandler {
    private final ZellysNexus plugin;

    public RecommendedCommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length == 0) {
            sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_USAGE, "/zn recommended <all|config|modules|<module>> [force]"));
            return;
        }
        boolean undo = args[0].equalsIgnoreCase("undo");
        int index = undo ? 1 : 0;
        if (args.length <= index) {
            sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_USAGE, "/zn recommended undo <all|config|modules|<module>>"));
            return;
        }
        String target = args[index];
        boolean force = !undo && args.length > index + 1 && args[index + 1].equalsIgnoreCase("force");
        RecommendedService.Result result = undo
                ? RecommendedService.undo(plugin, target)
                : RecommendedService.apply(plugin, target, force);
        report(sender, target, result);
    }

    private void report(CommandSender sender, String target, RecommendedService.Result result) {
        switch (result) {
            case APPLIED -> {
                sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_APPLIED, target));
                sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_RESTART));
            }
            case ALREADY -> sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_ALREADY, target));
            case UNDONE -> {
                sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_UNDONE, target));
                sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_RESTART));
            }
            case NOTHING_TO_UNDO -> sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_NOTHING, target));
            case UNKNOWN_TARGET -> sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_UNKNOWN, target));
            case FAILED -> sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RECOMMENDED_FAILED, target));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 0) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> options = new ArrayList<>(RecommendedService.targets());
            options.add("undo");
            String lower = args[0].toLowerCase();
            return options.stream().filter(option -> option.startsWith(lower)).sorted().toList();
        }
        if (args.length == 2) {
            String lower = args[1].toLowerCase();
            if (args[0].equalsIgnoreCase("undo")) {
                return RecommendedService.targets().stream().filter(target -> target.startsWith(lower)).sorted().toList();
            }
            return "force".startsWith(lower) ? List.of("force") : List.of();
        }
        return List.of();
    }

    @Override
    public String permission() {
        return null;
    }

    @Override
    public boolean allowConsole() {
        return true;
    }

    @Override
    public boolean canUse(CommandSender sender) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            return true;
        }
        boolean tiers = plugin != null && plugin.config() != null && plugin.config().adminTiersEnabled();
        return PermissionTiers.owner(sender, tiers);
    }
}
