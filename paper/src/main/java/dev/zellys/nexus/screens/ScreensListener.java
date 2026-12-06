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
package dev.zellys.nexus.screens;

import com.destroystokyo.paper.event.profile.ProfileWhitelistVerifyEvent;
import io.papermc.paper.event.player.PlayerServerFullCheckEvent;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/** Whitelist, maintenance and server-full screens on login refusal. */
public final class ScreensListener implements Listener {
    private final ScreensService service;

    public ScreensListener(ScreensService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onWhitelist(ProfileWhitelistVerifyEvent event) {
        ScreenSettings settings = service.settings();
        if (!settings.enabled() || !event.isWhitelistEnabled() || event.isWhitelisted()) {
            return;
        }
        ScreenKind kind = settings.maintenanceMode() ? ScreenKind.MAINTENANCE : ScreenKind.WHITELIST;
        String name = event.getPlayerProfile().getName();
        event.kickMessage(service.renderer().render(kind, Map.of("user", name != null ? name : "")));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFull(PlayerServerFullCheckEvent event) {
        if (!service.settings().enabled() || event.isAllowed()) {
            return;
        }
        String name = event.getPlayerProfile().getName();
        event.deny(service.renderer().render(ScreenKind.FULL, Map.of(
                "user", name != null ? name : "",
                "players", String.valueOf(Bukkit.getOnlinePlayers().size()),
                "max-players", String.valueOf(Bukkit.getMaxPlayers()))));
    }
}
