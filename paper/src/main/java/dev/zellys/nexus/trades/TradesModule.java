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
package dev.zellys.nexus.trades;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.permissions.PermissionDefault;

/** Player to player trades of items and Nexus money. Off until an admin enables it. */
public final class TradesModule {
    public static final String ID = "trades";
    private static TradeService service;
    private static ScheduledTask ticker;

    private TradesModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        File config = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "trades");
        TradeService trades = new TradeService(plugin, TradeSettings.load(config));
        service = trades;
        plugin.onModuleReload(ID, () -> trades.settings(TradeSettings.load(config)));
        plugin.permission(TradeService.PERM_USE, PermissionDefault.TRUE);
        plugin.permission(TradeService.PERM_ADMIN, PermissionDefault.OP, TradeService.PERM_USE);
        plugin.registerEvents(ID, listener(trades));
        ticker = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, task -> trades.tick(), 20L, 20L);
        if (znCommand != null) {
            TradeSubcommand command = new TradeSubcommand(trades);
            znCommand.registerHandler("trade", null, command);
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry("trade",
                    p -> Component.text(plugin.translator().get(TranslationKey.MENU_TRADE_TITLE), NexusDialogStyles.PASTEL_MINT),
                    p -> TradeDialog.show(trades, p),
                    command::canUse));
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    public static void disable(ZellysNexus plugin) {
        if (plugin.znCommand() != null) {
            plugin.znCommand().unregister("trade");
            plugin.znCommand().menuRegistry().unregister("trade");
        }
        plugin.unregisterEvents(ID);
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        if (service != null) {
            service.shutdown();
            service = null;
        }
    }

    /** Logging out, getting hurt or leaving ends the trade; nothing has left either inventory. */
    private static Listener listener(TradeService trades) {
        return new Listener() {
            @EventHandler(priority = EventPriority.MONITOR)
            public void onQuit(PlayerQuitEvent event) {
                trades.end(event.getPlayer().getUniqueId(), TradeSession.Cancel.QUIT);
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onDamage(EntityDamageEvent event) {
                if (event.getEntity() instanceof Player player) {
                    trades.end(player.getUniqueId(), TradeSession.Cancel.DAMAGE);
                }
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onTeleport(PlayerTeleportEvent event) {
                trades.end(event.getPlayer().getUniqueId(), TradeSession.Cancel.TELEPORT);
            }

            @EventHandler(priority = EventPriority.MONITOR)
            public void onWorld(PlayerChangedWorldEvent event) {
                trades.end(event.getPlayer().getUniqueId(), TradeSession.Cancel.WORLD);
            }
        };
    }
}
