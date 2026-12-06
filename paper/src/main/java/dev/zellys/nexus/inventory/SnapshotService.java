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
package dev.zellys.nexus.inventory;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class SnapshotService implements Listener {
    public enum Part { INVENTORY, ENDERCHEST, ALL;
        public static @Nullable Part parse(@Nullable String raw) {
            if (raw == null || raw.isBlank()) {
                return ALL;
            }
            return switch (raw.toLowerCase(java.util.Locale.ROOT)) {
                case "inventory", "inv" -> INVENTORY;
                case "enderchest", "ender" -> ENDERCHEST;
                case "all" -> ALL;
                default -> null;
            };
        }
    }

    public record Triggers(boolean join, boolean worldChange) {
        public static Triggers load(@Nullable File file) {
            if (file == null || !file.isFile()) {
                return new Triggers(false, true);
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            return new Triggers(yaml.getBoolean("rollback.save-on-join", false), yaml.getBoolean("rollback.save-on-world-change", true));
        }
    }

    static final int INVENTORY_SLOTS = 41;
    static final int ENDER_SLOTS = 27;

    static final class View implements InventoryHolder {
        final UUID target;
        final String targetName;
        final boolean ender;
        final boolean editable;
        Inventory inventory;

        View(UUID target, String targetName, boolean ender, boolean editable) {
            this.target = target;
            this.targetName = targetName;
            this.ender = ender;
            this.editable = editable;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final ZellysNexus plugin;
    private final SnapshotStore store;
    private final File configFile;
    private final Map<UUID, View> openOffline = new ConcurrentHashMap<>();
    private volatile Triggers triggers;

    public SnapshotService(ZellysNexus plugin, SnapshotStore store, File configFile) {
        this.plugin = plugin;
        this.store = store;
        this.configFile = configFile;
        this.triggers = Triggers.load(configFile);
    }

    public SnapshotStore store() {
        return store;
    }

    public void shutdown() {
        for (UUID viewerId : Map.copyOf(openOffline).keySet()) {
            Player viewer = plugin.getServer().getPlayer(viewerId);
            if (viewer != null) {
                viewer.closeInventory();
            }
        }
        openOffline.clear();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            saveQuitState(player);
        }
    }

    public void reload() {
        triggers = Triggers.load(configFile);
        NexusConfig.InventorySettings s = settings();
        ThreadRouter.async(plugin, () -> {
            try {
                store.prune(s.maxSnapshotsPerPlayer(), s.snapshotRetentionDays(), System.currentTimeMillis());
            } catch (IOException e) {
                ConsoleLog.warning(plugin, TranslationKey.CONSOLE_INVENTORY_PRUNE_FAILED, e.getMessage());
            }
        });
    }

    private NexusConfig.InventorySettings settings() {
        NexusConfig.InventorySettings s = plugin.config() != null ? plugin.config().inventory() : null;
        return s != null ? s : new NexusConfig.InventorySettings();
    }

    static int countItems(ItemStack[] items) {
        int count = 0;
        for (ItemStack item : items) {
            if (item != null && !item.getType().isAir()) {
                count += item.getAmount();
            }
        }
        return count;
    }

    static ItemStack[] fit(ItemStack[] items, int size) {
        return Arrays.copyOf(items == null ? new ItemStack[0] : items, size);
    }

    static byte[] encode(ItemStack[] items) {
        ItemStack[] safe = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            safe[i] = items[i] == null ? ItemStack.empty() : items[i];
        }
        return ItemStack.serializeItemsAsBytes(safe);
    }

    static ItemStack[] decode(byte[] data, int size) {
        if (data == null || data.length == 0) {
            return new ItemStack[size];
        }
        return fit(ItemStack.deserializeItemsFromBytes(data), size);
    }

    public void capture(@NotNull Player player, @NotNull SnapshotStore.Cause cause, @Nullable Runnable after) {
        if (player.getInventory() == null) {
            return;
        }
        ItemStack[] inv = fit(player.getInventory().getContents(), INVENTORY_SLOTS);
        ItemStack[] ender = fit(player.getEnderChest().getContents(), ENDER_SLOTS);
        Location loc = player.getLocation();
        SnapshotStore.Snapshot snapshot = new SnapshotStore.Snapshot(System.currentTimeMillis(), cause,
            loc.getWorld() == null ? "" : loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(), player.getLevel(), player.getExp(),
            player.getHealth(), player.getFoodLevel(), countItems(inv) + countItems(ender), encode(inv), encode(ender));
        SnapshotStore.State state = new SnapshotStore.State(player.getName(), player.getLevel(), player.getExp(), snapshot.inventory(), snapshot.ender());
        UUID id = player.getUniqueId();
        String name = player.getName();
        NexusConfig.InventorySettings s = settings();
        Runnable write = () -> {
            try {
                store.add(id, name, snapshot, s.maxSnapshotsPerPlayer(), s.snapshotRetentionDays(), System.currentTimeMillis());
                if (cause == SnapshotStore.Cause.QUIT) {
                    store.saveState(id, state);
                }
            } catch (IOException e) {
                ConsoleLog.severe(plugin, TranslationKey.CONSOLE_INVENTORY_SNAPSHOT_FAILED, name, e.getMessage());
            }
            if (after != null) {
                after.run();
            }
        };
        if (plugin.isEnabled()) {
            ThreadRouter.async(plugin, write);
        } else {
            write.run();
        }
    }

    private void saveQuitState(Player player) {
        if (player.getInventory() == null) {
            return;
        }
        ItemStack[] inv = fit(player.getInventory().getContents(), INVENTORY_SLOTS);
        ItemStack[] ender = fit(player.getEnderChest().getContents(), ENDER_SLOTS);
        SnapshotStore.State state = new SnapshotStore.State(player.getName(), player.getLevel(), player.getExp(), encode(inv), encode(ender));
        UUID id = player.getUniqueId();
        Runnable write = () -> {
            try {
                store.saveState(id, state);
            } catch (IOException e) {
                ConsoleLog.severe(plugin, TranslationKey.CONSOLE_INVENTORY_OFFLINE_STATE_FAILED, state.name(), e.getMessage());
            }
        };
        if (plugin.isEnabled()) {
            ThreadRouter.async(plugin, write);
        } else {
            write.run();
        }
    }

    public boolean restore(@NotNull UUID target, @NotNull SnapshotStore.Snapshot snapshot, @NotNull Part part) {
        Player online = plugin.getServer().getPlayer(target);
        if (online != null) {
            ThreadRouter.owner(plugin, online, () -> apply(online, snapshot.inventory(), snapshot.ender(), snapshot.level(), snapshot.exp(), part));
            return true;
        }
        SnapshotStore.State base = store.offlineView(target);
        String name = store.nameOf(target);
        byte[] inv = part != Part.ENDERCHEST ? snapshot.inventory() : base == null ? new byte[0] : base.inventory();
        byte[] ender = part != Part.INVENTORY ? snapshot.ender() : base == null ? new byte[0] : base.ender();
        int level = part == Part.ALL ? snapshot.level() : base == null ? 0 : base.level();
        float exp = part == Part.ALL ? snapshot.exp() : base == null ? 0f : base.exp();
        try {
            store.savePending(target, new SnapshotStore.State(name == null ? "" : name, level, exp, inv, ender));
            return true;
        } catch (IOException e) {
            ConsoleLog.severe(plugin, TranslationKey.CONSOLE_INVENTORY_RESTORE_FAILED, target, e.getMessage());
            return false;
        }
    }

    private static void apply(Player player, byte[] inv, byte[] ender, int level, float exp, Part part) {
        if (part != Part.ENDERCHEST) {
            player.getInventory().setContents(fit(decode(inv, INVENTORY_SLOTS), player.getInventory().getSize()));
        }
        if (part != Part.INVENTORY) {
            player.getEnderChest().setContents(decode(ender, ENDER_SLOTS));
        }
        if (part == Part.ALL) {
            player.setLevel(level);
            player.setExp(Math.max(0f, Math.min(0.9999f, exp)));
        }
    }

    public void preview(@NotNull Player viewer, @NotNull SnapshotStore.Snapshot snapshot, @NotNull String targetName, boolean ender) {
        View holder = new View(new UUID(0, 0), targetName, ender, false);
        open(viewer, holder, ender ? decode(snapshot.ender(), ENDER_SLOTS) : decode(snapshot.inventory(), INVENTORY_SLOTS),
            plugin.translator().get(ender ? TranslationKey.INV_PREVIEW_ENDER_TITLE : TranslationKey.INV_PREVIEW_TITLE, targetName));
    }

    public boolean openOffline(@NotNull Player viewer, @NotNull UUID target, boolean ender, boolean editable) {
        SnapshotStore.State state = store.offlineView(target);
        if (state == null) {
            return false;
        }
        View holder = new View(target, state.name(), ender, editable);
        if (editable) {
            for (View other : openOffline.values()) {
                if (other.target.equals(target) && other.ender == ender) {
                    return false;
                }
            }
            openOffline.put(viewer.getUniqueId(), holder);
        }
        open(viewer, holder, ender ? decode(state.ender(), ENDER_SLOTS) : decode(state.inventory(), INVENTORY_SLOTS),
            plugin.translator().get(ender ? TranslationKey.INV_OFFLINE_ENDER_TITLE : TranslationKey.INV_OFFLINE_TITLE, state.name()));
        return true;
    }

    private void open(Player viewer, View holder, ItemStack[] items, String title) {
        int size = holder.ender ? 27 : 45;
        Inventory inventory = plugin.getServer().createInventory(holder, size, Component.text(title));
        holder.inventory = inventory;
        for (int i = 0; i < items.length && i < size; i++) {
            inventory.setItem(i, items[i]);
        }
        if (!holder.ender) {
            ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
            filler.editMeta(meta -> meta.displayName(Component.empty()));
            for (int i = INVENTORY_SLOTS; i < size; i++) {
                inventory.setItem(i, filler);
            }
        }
        ThreadRouter.owner(plugin, viewer, () -> viewer.openInventory(inventory));
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof View view)) {
            return;
        }
        if (!view.editable) {
            event.setCancelled(true);
            return;
        }
        boolean inTop = event.getRawSlot() < event.getView().getTopInventory().getSize();
        if ((inTop && !view.ender && event.getRawSlot() >= INVENTORY_SLOTS) || event.isShiftClick()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof View view)) {
            return;
        }
        int topSize = event.getView().getTopInventory().getSize();
        for (int slot : event.getRawSlots()) {
            if (slot < topSize && (!view.editable || (!view.ender && slot >= INVENTORY_SLOTS))) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof View view) || !view.editable) {
            return;
        }
        openOffline.remove(event.getPlayer().getUniqueId());
        ItemStack[] edited = Arrays.copyOf(event.getInventory().getContents(), view.ender ? ENDER_SLOTS : INVENTORY_SLOTS);
        Player online = plugin.getServer().getPlayer(view.target);
        if (online != null) {
            Part part = view.ender ? Part.ENDERCHEST : Part.INVENTORY;
            byte[] data = encode(edited);
            ThreadRouter.owner(plugin, online, () -> apply(online, view.ender ? new byte[0] : data, view.ender ? data : new byte[0], 0, 0f, part));
            return;
        }
        SnapshotStore.State base = store.offlineView(view.target);
        if (base == null) {
            return;
        }
        byte[] data = encode(edited);
        SnapshotStore.State next = new SnapshotStore.State(base.name(), base.level(), base.exp(),
            view.ender ? base.inventory() : data, view.ender ? data : base.ender());
        try {
            store.savePending(view.target, next);
            Messages.send(event.getPlayer(), plugin.translator(), TranslationKey.INV_OFFLINE_SAVED, view.targetName);
        } catch (IOException e) {
            ConsoleLog.severe(plugin, TranslationKey.CONSOLE_INVENTORY_OFFLINE_EDIT_FAILED, view.targetName, e.getMessage());
            Messages.send(event.getPlayer(), plugin.translator(), TranslationKey.INV_OFFLINE_SAVE_FAILED, view.targetName);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        if (settings().saveOnDeath()) {
            capture(event.getEntity(), SnapshotStore.Cause.DEATH, null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (triggers.worldChange()) {
            capture(event.getPlayer(), SnapshotStore.Cause.WORLD_CHANGE, null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        View editing = openOffline.remove(player.getUniqueId());
        if (editing != null) {
            player.closeInventory();
        }
        if (settings().saveOnDisconnect()) {
            capture(player, SnapshotStore.Cause.QUIT, null);
        } else {
            saveQuitState(player);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        SnapshotStore.State pending = store.pending(id);
        if (pending != null) {
            apply(player, pending.inventory(), pending.ender(), pending.level(), pending.exp(), Part.ALL);
            try {
                store.clearPending(id);
            } catch (IOException e) {
                ConsoleLog.severe(plugin, TranslationKey.CONSOLE_INVENTORY_PENDING_CLEAR_FAILED, player.getName(), e.getMessage());
            }
            Messages.send(player, plugin.translator(), TranslationKey.INV_PENDING_APPLIED);
        }
        for (Map.Entry<UUID, View> entry : Map.copyOf(openOffline).entrySet()) {
            if (entry.getValue().target.equals(id)) {
                Player viewer = plugin.getServer().getPlayer(entry.getKey());
                if (viewer != null) {
                    ThreadRouter.owner(plugin, viewer, viewer::closeInventory);
                }
            }
        }
        if (triggers.join()) {
            capture(player, SnapshotStore.Cause.JOIN, null);
        }
    }
}
