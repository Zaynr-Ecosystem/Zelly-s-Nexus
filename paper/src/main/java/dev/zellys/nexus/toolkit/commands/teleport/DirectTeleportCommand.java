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
package dev.zellys.nexus.toolkit.commands.teleport;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class DirectTeleportCommand {

    private final TeleportCommands domain;

    public DirectTeleportCommand(TeleportCommands domain) {
        this.domain = domain;
    }

    public void register() {
        domain.register("tpo", this::executeTpo, domain::suggestOthers, false);
        domain.register("tphere", this::executeTphere, domain::suggestOthers, false);
        domain.register("tpall", this::executeTpall, (s, a) -> List.of(), false);
        domain.register("tppos", this::executeTppos, (s, a) -> List.of(), false);
    }

    public void executeTpo(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "tpo");
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        domain.teleport(player, target.getLocation(), TranslationKey.TOOLKIT_TP_OVERRIDE, target.getName());
    }

    public void executeTphere(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "tphere");
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        target.teleportAsync(player.getLocation()).thenAccept(success -> {
            if (Boolean.TRUE.equals(success)) {
                domain.send(player, TranslationKey.TOOLKIT_TP_HERE, target.getName());
            }
        });
    }

    public void executeTpall(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        for (Player online : domain.onlinePlayers()) {
            if (!online.equals(player)) {
                online.teleportAsync(player.getLocation());
            }
        }
        domain.send(player, TranslationKey.TOOLKIT_TP_ALL);
    }

    public void executeTppos(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 3) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TPPOS);
            return;
        }
        if (player.getWorld() == null) {
            return;
        }
        try {
            double x = Double.parseDouble(args[0]);
            double y = Double.parseDouble(args[1]);
            double z = Double.parseDouble(args[2]);
            Location here = player.getLocation();
            domain.teleport(player, new Location(player.getWorld(), x, y, z, here.getYaw(), here.getPitch()), TranslationKey.TOOLKIT_TP_POS, x, y, z);
        } catch (NumberFormatException e) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TPPOS);
        }
    }
}
