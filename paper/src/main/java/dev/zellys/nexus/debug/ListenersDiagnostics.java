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
package dev.zellys.nexus.debug;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.debug.DiagnosticResult;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import java.util.EnumMap;
import java.util.Map;
import com.google.common.base.Function;
import com.google.common.base.Functions;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredListener;

public final class ListenersDiagnostics implements DiagnosticGroup {

    @Override
    public String id() {
        return "listeners";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();

        List<RegisteredListener> listeners = HandlerList.getRegisteredListeners(plugin);
        if (!listeners.isEmpty()) {
            r.add(DiagnosticResult.pass(id(), "registered_listeners_count_" + listeners.size()));
        } else {
            r.add(DiagnosticResult.fail(id(), "registered_listeners", "No listeners registered for plugin"));
        }

        Player player = createMockPlayer(UUID.randomUUID(), "ListenerTester");

        try {
            PlayerJoinEvent joinEvent = new PlayerJoinEvent(player, Component.text("ListenerTester joined"));
            fireOwn(plugin, joinEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_join"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_join", t.getMessage()));
        }

        try {
            PlayerQuitEvent quitEvent = new PlayerQuitEvent(player, Component.text("ListenerTester quit"),
                    PlayerQuitEvent.QuitReason.DISCONNECTED);
            fireOwn(plugin, quitEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_quit"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_quit", t.getMessage()));
        }

        try {
            World world = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
            Location locFrom = new Location(world, 0, 64, 0);
            Location locTo = new Location(world, 100, 64, 100);
            PlayerTeleportEvent tpEvent = new PlayerTeleportEvent(player, locFrom, locTo, PlayerTeleportEvent.TeleportCause.COMMAND);
            fireOwn(plugin, tpEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_teleport"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_teleport", t.getMessage()));
        }

        try {
            PlayerCommandPreprocessEvent cmdEvent = new PlayerCommandPreprocessEvent(player, "/help");
            fireOwn(plugin, cmdEvent);
            r.add(DiagnosticResult.pass(id(), "event_command_preprocess"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_command_preprocess", t.getMessage()));
        }

        try {
            PlayerInteractEvent interactEvent = new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, new ItemStack(Material.AIR), null, BlockFace.NORTH);
            fireOwn(plugin, interactEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_interact"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_interact", t.getMessage()));
        }

        try {
            EntityDamageEvent damageEvent = damageEvent(player);
            fireOwn(plugin, damageEvent);
            r.add(DiagnosticResult.pass(id(), "event_entity_damage"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_entity_damage", t.getMessage()));
        }

        try {
            InventoryView view = createMockInventoryView(player);
            InventoryOpenEvent openEvent = new InventoryOpenEvent(view);
            fireOwn(plugin, openEvent);
            r.add(DiagnosticResult.pass(id(), "event_inventory_open"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_inventory_open", t.getMessage()));
        }

        return r;
    }

    private Player createMockPlayer(UUID uuid, String name) {
        return (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (proxy, method, args) -> {
                String mName = method.getName();
                if ("getName".equals(mName)) return name;
                if ("getUniqueId".equals(mName)) return uuid;
                if ("hasPermission".equals(mName)) return true;
                if ("isOp".equals(mName)) return true;
                if ("sendMessage".equals(mName)) return null;
                if ("getServer".equals(mName)) return Bukkit.getServer();
                if ("getWorld".equals(mName)) {
                    return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
                }
                if ("getLocation".equals(mName)) {
                    return Bukkit.getWorlds().isEmpty() ? new Location(null, 0, 64, 0) : Bukkit.getWorlds().get(0).getSpawnLocation();
                }
                if ("isOnline".equals(mName)) return true;
                if ("isValid".equals(mName)) return true;
                if ("equals".equals(mName)) return proxy == (args != null && args.length > 0 ? args[0] : null);
                if ("hashCode".equals(mName)) return uuid.hashCode();
                if ("toString".equals(mName)) return "MockPlayer[" + name + "]";
                if (method.getReturnType().equals(boolean.class)) return true;
                if (method.getReturnType().equals(java.util.concurrent.CompletableFuture.class)) {
                    return java.util.concurrent.CompletableFuture.completedFuture(true);
                }
                return defaultValue(method.getReturnType());
            }
        );
    }

    private InventoryView createMockInventoryView(Player player) {
        return (InventoryView) Proxy.newProxyInstance(
            InventoryView.class.getClassLoader(),
            new Class<?>[]{InventoryView.class},
            (proxy, method, args) -> {
                if ("getPlayer".equals(method.getName())) return player;
                if ("getTitle".equals(method.getName())) return "Mock Inventory";
                if ("title".equals(method.getName())) return Component.text("Mock Inventory");
                return defaultValue(method.getReturnType());
            }
        );
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0;
        return null;
    }

    static void fireOwn(org.bukkit.plugin.Plugin plugin, org.bukkit.event.Event event) throws org.bukkit.event.EventException {
        for (RegisteredListener listener : event.getHandlers().getRegisteredListeners()) {
            if (listener.getPlugin() == plugin) {
                listener.callEvent(event);
            }
        }
    }

    /**
     * Paper marks the plain constructors for removal and keeps no other way to build this event, so the one
     * modifier-map constructor the server itself still uses is called here, in this one place.
     */
    @SuppressWarnings("deprecation")
    private static EntityDamageEvent damageEvent(Player player) {
        Map<EntityDamageEvent.DamageModifier, Double> modifiers = new EnumMap<>(EntityDamageEvent.DamageModifier.class);
        modifiers.put(EntityDamageEvent.DamageModifier.BASE, 5.0);
        Map<EntityDamageEvent.DamageModifier, Function<? super Double, Double>> functions =
                new EnumMap<>(EntityDamageEvent.DamageModifier.class);
        functions.put(EntityDamageEvent.DamageModifier.BASE, Functions.constant(-0.0));
        return new EntityDamageEvent(player, EntityDamageEvent.DamageCause.CUSTOM,
                DamageSource.builder(DamageType.GENERIC).build(), modifiers, functions);
    }
}
