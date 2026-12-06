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
package dev.zellys.nexus.jail;

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class JailListener implements Listener {
    private final ZellysNexus plugin;
    private final JailService service;

    public JailListener(ZellysNexus plugin, JailService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (service.isJailed(player.getUniqueId())) {
            Location to = event.getTo();
            if (to != null) {
                dev.zellys.nexus.auth.AuthWorldManager awm = dev.zellys.nexus.auth.AuthModule.worldManager();
                if (awm != null && awm.isAuthWorld(to.getWorld())) {
                    return;
                }
                JailData.JailedRecord record = service.getJailedRecord(player.getUniqueId());
                if (record != null) {
                    JailData.JailLocation jail = service.getJail(record.jailName());
                    if (jail != null) {
                        Location cell = jail.toBukkitLocation();
                        if (cell != null && cell.getWorld() != null && cell.getWorld().equals(to.getWorld())
                                && cell.distanceSquared(to) <= 4.0) {
                            return;
                        }
                    }
                }
            }
            event.setCancelled(true);
            Messages.send(player, plugin.translator(), TranslationKey.JAIL_TELEPORT_BLOCKED);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (service.isJailed(player.getUniqueId())) {
            JailData.JailedRecord record = service.getJailedRecord(player.getUniqueId());
            if (record != null) {
                JailData.JailLocation jail = service.getJail(record.jailName());
                if (jail != null) {
                    Location loc = jail.toBukkitLocation();
                    if (loc != null) {
                        event.setRespawnLocation(loc);
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (service.isJailed(player.getUniqueId())) {
            if (service.isCommandBlocked(event.getMessage())) {
                event.setCancelled(true);
                Messages.send(player, plugin.translator(), TranslationKey.JAIL_COMMAND_BLOCKED);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (service.isJailed(player.getUniqueId()) && service.isChatBlocked()) {
            event.setCancelled(true);
            Messages.send(player, plugin.translator(), TranslationKey.JAIL_CHAT_BLOCKED);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (service.isJailed(player.getUniqueId())) {
            JailData.JailedRecord record = service.getJailedRecord(player.getUniqueId());
            if (record != null) {
                JailData.JailLocation jail = service.getJail(record.jailName());
                if (jail != null) {
                    Location loc = jail.toBukkitLocation();
                    if (loc != null) {
                        boolean unauthed = dev.zellys.nexus.auth.AuthModule.service() != null
                                && !dev.zellys.nexus.auth.AuthModule.service().isAuthed(
                                        player.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(player));
                        if (unauthed && dev.zellys.nexus.auth.AuthModule.worldManager() != null) {
                            dev.zellys.nexus.auth.AuthModule.worldManager().setSavedLocation(player.getUniqueId(), loc);
                        } else {
                            AsyncFailures.logged(player.teleportAsync(loc));
                        }
                    }
                }
            }
        }
    }
}
