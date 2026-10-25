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
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class WarpCommand extends ToolkitCommand {

    public WarpCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "warp", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (domain.plugin() != null && domain.plugin().warps() != null) {
            if (args.length < 1) {
                dev.zellys.nexus.warps.WarpsDialog.show(domain.plugin(), player, domain.plugin().warps(), dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
                return;
            }
            String name = args[0].toLowerCase();
            dev.zellys.nexus.warps.WarpRecord warp = domain.plugin().warps().getWarp(name);
            if (warp == null) {
                domain.send(player, TranslationKey.WARPS_NOT_FOUND, name);
                return;
            }
            if (!domain.plugin().warps().canAccessWarp(player, name)) {
                domain.send(player, TranslationKey.WARPS_NO_PERMISSION, name);
                return;
            }
            domain.plugin().warps().teleportToWarp(player, warp);
            return;
        }
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_WARP, "warp");
            return;
        }
        String name = args[0].toLowerCase();
        Object raw = data.warpsData.get(name);
        if (!(raw instanceof Location loc)) {
            domain.send(player, TranslationKey.TOOLKIT_NO_WARP, name);
            return;
        }
        player.teleportAsync(loc).thenAccept(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                dev.zellys.nexus.teleport.TeleportFeedback.arrive(domain.plugin(), loc);
                domain.send(player, TranslationKey.TOOLKIT_WARP_TELEPORT, name);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (domain.plugin() != null && domain.plugin().warps() != null) {
            return domain.startingWith(domain.plugin().warps().getAllWarps().keySet(), args, 0);
        }
        return domain.startingWith(List.copyOf(data.warpsData.keySet()), args, 0);
    }
}
