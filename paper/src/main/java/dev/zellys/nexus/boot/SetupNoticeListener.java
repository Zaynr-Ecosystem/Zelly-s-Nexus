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
package dev.zellys.nexus.boot;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.setup.SetupState;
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
        SetupState state = SetupState.load(plugin);
        long now = System.currentTimeMillis();
        int reminderDays = plugin.getConfig().getInt("setup_reminder_days", 7);
        if (!state.shouldNotifyAdmin(event.getPlayer().getUniqueId(), now, reminderDays)) {
            return;
        }
        boolean reminder = state.isNotified(event.getPlayer().getUniqueId());
        state.markAdminNotified(event.getPlayer().getUniqueId(), now);
        if (reminder) {
            Messages.send(event.getPlayer(), plugin.translator(), TranslationKey.SETUP_REMINDER);
            return;
        }
        SetupNotice.sendGuide(event.getPlayer(), plugin.translator(), plugin);
    }
}
