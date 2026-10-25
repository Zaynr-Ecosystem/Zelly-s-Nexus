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
package dev.zellys.nexus.boot;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.permission.PermissionTiers;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class SetupNoticeListener implements Listener {
    private final ZellysNexus plugin;

    public SetupNoticeListener(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!SetupNotice.pending()) {
            return;
        }
        if (!PermissionTiers.admin(event.getPlayer())) {
            return;
        }
        SetupNotice.sendGuide(event.getPlayer(), plugin.translator(), plugin);
    }
}
