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
package dev.zellys.nexus.join;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class JoinListener implements Listener {
    private final JoinService service;

    public JoinListener(JoinService service) {
        this.service = service;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(event.getPlayer())) {
            event.joinMessage(null);
            return;
        }
        if (service.handleJoin(event.getPlayer())) {
            event.joinMessage(null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(event.getPlayer())) {
            event.quitMessage(null);
            return;
        }
        if (service.handleQuit(event.getPlayer())) {
            event.quitMessage(null);
        }
    }
}
