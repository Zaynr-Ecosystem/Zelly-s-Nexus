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
package dev.zellys.nexus.toolkit;

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;

public final class ToolkitListener implements Listener {
    private final ZellysNexus plugin;
    private final ToolkitData data;

    public ToolkitListener(ZellysNexus plugin, ToolkitData data) {
        this.plugin = plugin;
        this.data = data;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (data.muted.contains(player.getUniqueId())) {
            Messages.send(player, plugin.translator(), TranslationKey.TOOLKIT_MUTED_NOTICE);
            event.setCancelled(true);
        }
        event.viewers().removeIf(audience -> audience instanceof Player viewer
                && data.isIgnoring(viewer.getUniqueId(), player.getUniqueId()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }
        Player player = event.getPlayer();
        if (data.jailed.containsKey(player.getUniqueId())) {
            Location from = event.getFrom();
            Location to = event.getTo();
            if (from.getWorld() != to.getWorld() || from.distanceSquared(to) > 0.01) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        dev.zellys.nexus.auth.AuthWorldManager awm = dev.zellys.nexus.auth.AuthModule.worldManager();
        if (awm != null && (awm.isAuthWorld(event.getFrom().getWorld())
                || (event.getTo() != null && awm.isAuthWorld(event.getTo().getWorld())))) {
            return;
        }
        data.backLocations.put(event.getPlayer().getUniqueId(), event.getFrom());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)
                || dev.zellys.nexus.auth.AuthModule.isInAuthWorld(player)) {
            return;
        }
        if (!data.powertoolsEnabled.contains(player.getUniqueId())) {
            return;
        }
        if (!event.getAction().isRightClick()) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR) {
            return;
        }
        var bindings = data.powertools.get(player.getUniqueId());
        if (bindings != null) {
            String cmd = bindings.get(item.getType());
            if (cmd != null) {
                player.chat("/" + cmd);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        boolean unauthed = dev.zellys.nexus.auth.AuthModule.service() != null
                && !dev.zellys.nexus.auth.AuthModule.service().isAuthed(
                        player.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(player));
        boolean spawnJoin = plugin.config() != null && plugin.config().toolkit() != null && plugin.config().toolkit().spawnOnFirstJoin();
        if (spawnJoin && !player.hasPlayedBefore()) {
            Location spawnLoc = data.getSpawn(player.getWorld());
            if (spawnLoc != null) {
                if (unauthed && dev.zellys.nexus.auth.AuthModule.worldManager() != null) {
                    dev.zellys.nexus.auth.AuthModule.worldManager().setSavedLocation(player.getUniqueId(), spawnLoc);
                } else {
                    AsyncFailures.logged(player.teleportAsync(spawnLoc));
                }
            }
        }
        dev.zellys.nexus.kits.KitService.giveFirstJoin(plugin.translator(), data, player);
        if (data.vanished.getOrDefault(player.getUniqueId(), false)) {
            player.setInvisible(true);
        }
        if (data.flyMode.getOrDefault(player.getUniqueId(), false)) {
            player.setAllowFlight(true);
            player.setFlying(true);
        }
        String jail = data.jailed.get(player.getUniqueId());
        if (jail != null) {
            Location cell = data.jails.get(jail);
            if (cell != null) {
                if (unauthed && dev.zellys.nexus.auth.AuthModule.worldManager() != null) {
                    dev.zellys.nexus.auth.AuthModule.worldManager().setSavedLocation(player.getUniqueId(), cell);
                } else {
                    AsyncFailures.logged(player.teleportAsync(cell));
                }
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        data.clearSessionState(player.getUniqueId());
        dev.zellys.nexus.dialog.DialogActionGuard.clearPlayer(player.getUniqueId());
        if (dev.zellys.nexus.OnlinePlayers.listed(player)) {
            data.lastSeen.put(player.getUniqueId(), System.currentTimeMillis());
            data.saveLastSeenAsync();
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (data.godMode.getOrDefault(player.getUniqueId(), false)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(org.bukkit.event.entity.PlayerDeathEvent event) {
        dev.zellys.nexus.auth.AuthWorldManager awm = dev.zellys.nexus.auth.AuthModule.worldManager();
        if (awm != null && awm.isAuthWorld(event.getEntity().getWorld())) {
            return;
        }
        boolean saveDeath = plugin.config() == null || plugin.config().toolkit() == null || plugin.config().toolkit().backSaveOnDeath();
        if (saveDeath) {
            data.backLocations.put(event.getEntity().getUniqueId(), event.getEntity().getLocation());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(org.bukkit.event.player.PlayerRespawnEvent event) {
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(event.getPlayer())
                || dev.zellys.nexus.auth.AuthModule.isInAuthWorld(event.getPlayer())) {
            return;
        }
        boolean spawnDeath = plugin.config() != null && plugin.config().toolkit() != null && plugin.config().toolkit().spawnOnDeath();
        if (spawnDeath) {
            Location spawnLoc = data.getSpawn(event.getPlayer().getWorld());
            if (spawnLoc != null) {
                event.setRespawnLocation(spawnLoc);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(org.bukkit.event.block.BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (data.unlimited.contains(player.getUniqueId())) {
            ItemStack hand = event.getItemInHand().clone();
            hand.setAmount(1);
            ThreadRouter.ownerLater(plugin, player, 1L, () -> {
                if (player.isOnline()) {
                    player.getInventory().addItem(hand);
                }
            });
        }
    }
}
