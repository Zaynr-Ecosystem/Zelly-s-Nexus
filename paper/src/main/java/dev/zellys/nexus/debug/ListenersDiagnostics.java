/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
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
            Bukkit.getPluginManager().callEvent(joinEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_join"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_join", t.getMessage()));
        }

        try {
            PlayerQuitEvent quitEvent = new PlayerQuitEvent(player, Component.text("ListenerTester quit"));
            Bukkit.getPluginManager().callEvent(quitEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_quit"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_quit", t.getMessage()));
        }

        try {
            World world = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
            Location locFrom = new Location(world, 0, 64, 0);
            Location locTo = new Location(world, 100, 64, 100);
            PlayerTeleportEvent tpEvent = new PlayerTeleportEvent(player, locFrom, locTo, PlayerTeleportEvent.TeleportCause.COMMAND);
            Bukkit.getPluginManager().callEvent(tpEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_teleport"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_teleport", t.getMessage()));
        }

        try {
            PlayerCommandPreprocessEvent cmdEvent = new PlayerCommandPreprocessEvent(player, "/help");
            Bukkit.getPluginManager().callEvent(cmdEvent);
            r.add(DiagnosticResult.pass(id(), "event_command_preprocess"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_command_preprocess", t.getMessage()));
        }

        try {
            PlayerInteractEvent interactEvent = new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, new ItemStack(Material.AIR), null, BlockFace.NORTH);
            Bukkit.getPluginManager().callEvent(interactEvent);
            r.add(DiagnosticResult.pass(id(), "event_player_interact"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_player_interact", t.getMessage()));
        }

        try {
            EntityDamageEvent damageEvent = new EntityDamageEvent(player, EntityDamageEvent.DamageCause.CUSTOM, 5.0);
            Bukkit.getPluginManager().callEvent(damageEvent);
            r.add(DiagnosticResult.pass(id(), "event_entity_damage"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "event_entity_damage", t.getMessage()));
        }

        try {
            InventoryView view = createMockInventoryView(player);
            InventoryOpenEvent openEvent = new InventoryOpenEvent(view);
            Bukkit.getPluginManager().callEvent(openEvent);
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
}
