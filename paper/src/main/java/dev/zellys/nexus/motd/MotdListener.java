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
package dev.zellys.nexus.motd;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;

public final class MotdListener implements Listener {
    private final MotdService service;

    public MotdListener(MotdService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onServerListPing(ServerListPingEvent event) {
        event.motd(service.buildMotdComponent());
        if (service.cachedIcon() != null) {
            try {
                event.setServerIcon(service.cachedIcon());
            } catch (Throwable e) { ConsoleLog.log(org.bukkit.Bukkit.getPluginManager().getPlugin("ZellysNexus"), java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_MOTD_ICON_FAILED, e.getMessage()); }
        }
    }
}
