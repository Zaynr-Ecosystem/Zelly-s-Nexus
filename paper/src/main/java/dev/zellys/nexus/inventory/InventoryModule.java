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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;

import java.util.*;

final class DeathBackup {
    private DeathBackup() {
    }

    static ItemStack[] copy(ItemStack[] stacks) {
        ItemStack[] out = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) {
            out[i] = stacks[i] == null ? null : stacks[i].clone();
        }
        return out;
    }
}

final class InventoryEventListener implements Listener {
    private final ZellysNexus plugin;

    InventoryEventListener(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        InventorySubcommand.SPECTATING_INV.remove(event.getPlayer().getUniqueId());
        InventorySubcommand.SPECTATING_EC.remove(event.getPlayer().getUniqueId());
        InventorySubcommand.SNAPSHOT_SPECTATORS.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            if (InventorySubcommand.SNAPSHOT_SPECTATORS.contains(player.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
            if (InventorySubcommand.SPECTATING_INV.contains(player.getUniqueId())) {
                if (plugin.config() != null && plugin.config().inventory() != null && !plugin.config().inventory().seeinvAllowInteract()) {
                    event.setCancelled(true);
                }
            } else if (InventorySubcommand.SPECTATING_EC.contains(player.getUniqueId())) {
                if (plugin.config() != null && plugin.config().inventory() != null && !plugin.config().inventory().enderseeAllowInteract()) {
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            InventorySubcommand.SPECTATING_INV.remove(player.getUniqueId());
            InventorySubcommand.SPECTATING_EC.remove(player.getUniqueId());
            InventorySubcommand.SNAPSHOT_SPECTATORS.remove(player.getUniqueId());
        }
    }
}

final class InventorySubcommand implements SubcommandHandler {
    static final String SEE = "zn.inventory.see";
    static final String CLEAR = "zn.inventory.clear";
    static final String CLONE = "zn.inventory.clone";
    static final String GIVE = "zn.inventory.give";
    static final String ROLLBACK = "zn.inventory.rollback";
    static final String ADMIN = "zn.inventory.admin";
    static final Set<UUID> SPECTATING_INV = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static final Set<UUID> SPECTATING_EC = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static final Set<UUID> SNAPSHOT_SPECTATORS = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final Map<String, String> ACTIONS = actions();
    private final ZellysNexus plugin;

    InventorySubcommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = plugin.translator();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                dev.zellys.nexus.dialog.InventoryDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                return;
            }
            Messages.send(player, translator, TranslationKey.INV_USAGE);
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "see":
                if (!player.hasPermission("zn.inventory.see")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length != 2) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player seeTarget = player.getServer().getPlayerExact(args[1]);
                if (seeTarget == null) {
                    openOfflineView(plugin, player, args[1], false);
                    return;
                }
                openInventoryView(plugin, player, seeTarget, false);
                break;

            case "endersee":
                if (!player.hasPermission("zn.inventory.see")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length != 2) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player enderSeeTarget = player.getServer().getPlayerExact(args[1]);
                if (enderSeeTarget == null) {
                    openOfflineView(plugin, player, args[1], true);
                    return;
                }
                openInventoryView(plugin, player, enderSeeTarget, true);
                break;

            case "clear":
                if (!player.hasPermission("zn.inventory.clear")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length > 2) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player clearTarget = args.length == 1 ? player : player.getServer().getPlayerExact(args[1]);
                if (clearTarget == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                ThreadRouter.owner(plugin, clearTarget, () -> clearTarget.getInventory().clear());
                Messages.send(player, translator, TranslationKey.INV_CLEARED, clearTarget.getName());
                break;

            case "enderclear":
                if (!player.hasPermission("zn.inventory.clear")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length != 2) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player enderClearTarget = player.getServer().getPlayerExact(args[1]);
                if (enderClearTarget == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                ThreadRouter.owner(plugin, enderClearTarget, () -> enderClearTarget.getEnderChest().clear());
                Messages.send(player, translator, TranslationKey.INV_ENDER_CLEARED, enderClearTarget.getName());
                break;

            case "clone":
                if (!player.hasPermission("zn.inventory.clone")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length != 3) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player cloneSrc = player.getServer().getPlayerExact(args[1]);
                Player cloneDest = player.getServer().getPlayerExact(args[2]);
                if (cloneSrc == null || cloneDest == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                ThreadRouter.owner(plugin, cloneSrc, () -> {
                    ItemStack[] contents = DeathBackup.copy(cloneSrc.getInventory().getContents());
                    ThreadRouter.owner(plugin, cloneDest, () -> cloneDest.getInventory().setContents(contents));
                });
                Messages.send(player, translator, TranslationKey.INV_CLONED, cloneSrc.getName(), cloneDest.getName());
                break;

            case "enderclone":
                if (!player.hasPermission("zn.inventory.clone")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length != 3) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player enderCloneSrc = player.getServer().getPlayerExact(args[1]);
                Player enderCloneDest = player.getServer().getPlayerExact(args[2]);
                if (enderCloneSrc == null || enderCloneDest == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                ThreadRouter.owner(plugin, enderCloneSrc, () -> {
                    ItemStack[] contents = DeathBackup.copy(enderCloneSrc.getEnderChest().getContents());
                    ThreadRouter.owner(plugin, enderCloneDest, () -> enderCloneDest.getEnderChest().setContents(contents));
                });
                Messages.send(player, translator, TranslationKey.INV_ENDER_CLONED, enderCloneSrc.getName(), enderCloneDest.getName());
                break;

            case "give":
                if (!player.hasPermission("zn.inventory.give")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 3 || args.length > 4) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player giveTarget = player.getServer().getPlayerExact(args[1]);
                if (giveTarget == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                Material mat = Material.matchMaterial(args[2]);
                if (mat == null) {
                    Messages.send(player, translator, TranslationKey.TOOLKIT_INVALID_MATERIAL, args[2]);
                    return;
                }
                int amount = 1;
                if (args.length == 4) {
                    try {
                        amount = Integer.parseInt(args[3]);
                    } catch (NumberFormatException e) {
                        Messages.send(player, translator, TranslationKey.INV_USAGE);
                        return;
                    }
                }
                ItemStack given = new ItemStack(mat, amount);
                ThreadRouter.owner(plugin, giveTarget, () -> giveTarget.getInventory().addItem(given));
                Messages.send(player, translator, TranslationKey.INV_GIVEN, amount + "x " + mat.name(), giveTarget.getName());
                break;

            case "endergive":
                if (!player.hasPermission("zn.inventory.give")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 3 || args.length > 4) {
                    Messages.send(player, translator, TranslationKey.INV_USAGE);
                    return;
                }
                Player enderGiveTarget = player.getServer().getPlayerExact(args[1]);
                if (enderGiveTarget == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                Material enderMat = Material.matchMaterial(args[2]);
                if (enderMat == null) {
                    Messages.send(player, translator, TranslationKey.TOOLKIT_INVALID_MATERIAL, args[2]);
                    return;
                }
                int enderAmount = 1;
                if (args.length == 4) {
                    try {
                        enderAmount = Integer.parseInt(args[3]);
                    } catch (NumberFormatException e) {
                        Messages.send(player, translator, TranslationKey.INV_USAGE);
                        return;
                    }
                }
                ItemStack enderGiven = new ItemStack(enderMat, enderAmount);
                ThreadRouter.owner(plugin, enderGiveTarget, () -> enderGiveTarget.getEnderChest().addItem(enderGiven));
                Messages.send(player, translator, TranslationKey.INV_ENDER_GIVEN, enderAmount + "x " + enderMat.name(), enderGiveTarget.getName());
                break;

            case "rollback":
                if (!player.hasPermission(ROLLBACK)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length == 1 && plugin.dialogs().useDialogs()) {
                    SnapshotBrowser.showPlayers(plugin, player, InventoryModule.service());
                    return;
                }
                UUID rollId = args.length >= 2 ? resolve(args[1]) : player.getUniqueId();
                SnapshotStore.Snapshot latest = rollId == null ? null : InventoryModule.service().store().latest(rollId);
                if (latest == null) {
                    Messages.send(player, translator, TranslationKey.INV_EMPTY);
                    return;
                }
                if (InventoryModule.service().restore(rollId, latest, SnapshotService.Part.INVENTORY)) {
                    Messages.send(player, translator, TranslationKey.INV_RESTORED);
                }
                break;

            case "snapshot":
                if (!player.hasPermission(ROLLBACK)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                Player snapTarget = args.length >= 2 ? player.getServer().getPlayerExact(args[1]) : player;
                if (snapTarget == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                ThreadRouter.owner(plugin, snapTarget, () -> InventoryModule.service().capture(snapTarget, SnapshotStore.Cause.MANUAL,
                        () -> Messages.send(player, translator, TranslationKey.INV_SNAPSHOT_TAKEN, snapTarget.getName())));
                break;

            case "snapshots":
                if (!player.hasPermission(ROLLBACK)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 2) {
                    SnapshotBrowser.showPlayers(plugin, player, InventoryModule.service());
                    return;
                }
                UUID listId = resolve(args[1]);
                if (listId == null) {
                    Messages.send(player, translator, TranslationKey.INV_OFFLINE);
                    return;
                }
                if (plugin.dialogs().useDialogs() && SnapshotBrowser.showSnapshots(plugin, player, InventoryModule.service(), listId)) {
                    return;
                }
                SnapshotBrowser.printSnapshots(plugin, player, InventoryModule.service(), listId);
                break;

            case "preview":
            case "restore":
                if (!player.hasPermission(ROLLBACK)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 3) {
                    Messages.send(player, translator, TranslationKey.INV_SNAPSHOT_USAGE);
                    return;
                }
                UUID snapOwner = resolve(args[1]);
                SnapshotStore.Snapshot chosen = snapOwner == null ? null : InventoryModule.service().store().get(snapOwner, parseId(args[2]));
                SnapshotService.Part part = SnapshotService.Part.parse(args.length >= 4 ? args[3] : null);
                if (chosen == null || part == null) {
                    Messages.send(player, translator, TranslationKey.INV_SNAPSHOT_NOT_FOUND, args[2]);
                    return;
                }
                String ownerName = InventoryModule.service().store().nameOf(snapOwner);
                String shownName = ownerName == null ? args[1] : ownerName;
                if (sub.equals("preview")) {
                    InventoryModule.service().preview(player, chosen, shownName, part == SnapshotService.Part.ENDERCHEST);
                } else if (InventoryModule.service().restore(snapOwner, chosen, part)) {
                    boolean online = player.getServer().getPlayer(snapOwner) != null;
                    Messages.send(player, translator, online ? TranslationKey.INV_RESTORED_TARGET : TranslationKey.INV_RESTORE_QUEUED, shownName);
                }
                break;

            case "reload":
                if (!player.hasPermission(ADMIN)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                InventoryModule.service().reload();
                Messages.send(player, translator, TranslationKey.INV_RELOADED);
                int corrupt = InventoryModule.service().store().corruptEntries().size();
                if (corrupt > 0) {
                    Messages.send(player, translator, TranslationKey.INV_SNAPSHOT_CORRUPT, corrupt);
                }
                break;

            default:
                Messages.send(player, translator, TranslationKey.CMD_UNKNOWN_SUB, sub);
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            List<String> visible = ACTIONS.entrySet().stream()
                    .filter(e -> e.getValue() == null || source.getSender().hasPermission(e.getValue()))
                    .map(Map.Entry::getKey)
                    .toList();
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        String permission = ACTIONS.get(sub);
        if (!ACTIONS.containsKey(sub) || sub.equals("menu") || sub.equals("reload") || !source.getSender().hasPermission(permission)) {
            return List.of();
        }
        if (args.length == 2) {
            return SubcommandHandler.players(args, 1);
        }
        if (args.length == 3 && (sub.equals("preview") || sub.equals("restore"))) {
            UUID owner = resolve(args[1]);
            return owner == null ? List.of() : SubcommandHandler.matching(InventoryModule.service().store().list(owner).stream()
                    .map(snap -> Long.toString(snap.id())).toList(), args, 2);
        }
        if (args.length == 4 && (sub.equals("preview") || sub.equals("restore"))) {
            return SubcommandHandler.matching(sub.equals("preview") ? List.of("inventory", "enderchest") : List.of("inventory", "enderchest", "all"), args, 3);
        }
        if (args.length == 3 && (sub.equals("clone") || sub.equals("enderclone"))) {
            return SubcommandHandler.players(args, 2);
        }
        if (args.length == 3 && (sub.equals("give") || sub.equals("endergive"))) {
            return SubcommandHandler.matching(Arrays.stream(Material.values())
                    .filter(Material::isItem)
                    .map(m -> m.name().toLowerCase(Locale.ROOT))
                    .toList(), args, 2);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return SEE;
    }

    @Override
    public boolean allowConsole() {
        return false;
    }

    private static UUID resolve(String name) {
        Player online = org.bukkit.Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        return InventoryModule.service().store().findByName(name);
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static Map<String, String> actions() {
        Map<String, String> actions = new LinkedHashMap<>();
        actions.put("menu", null);
        actions.put("see", SEE);
        actions.put("endersee", SEE);
        actions.put("clear", CLEAR);
        actions.put("enderclear", CLEAR);
        actions.put("clone", CLONE);
        actions.put("enderclone", CLONE);
        actions.put("give", GIVE);
        actions.put("endergive", GIVE);
        actions.put("rollback", ROLLBACK);
        actions.put("snapshot", ROLLBACK);
        actions.put("snapshots", ROLLBACK);
        actions.put("preview", ROLLBACK);
        actions.put("restore", ROLLBACK);
        actions.put("reload", ADMIN);
        return actions;
    }

    private static void openOfflineView(ZellysNexus plugin, Player viewer, String name, boolean ender) {
        UUID id = InventoryModule.service().store().findByName(name);
        if (id == null) {
            Messages.send(viewer, plugin.translator(), TranslationKey.INV_OFFLINE);
            return;
        }
        if (InventoryModule.service().store().offlineView(id) == null) {
            Messages.send(viewer, plugin.translator(), TranslationKey.INV_NO_SNAPSHOTS, name);
            return;
        }
        boolean editable = plugin.config() != null && plugin.config().inventory() != null
                && (ender ? plugin.config().inventory().enderseeAllowInteract() : plugin.config().inventory().seeinvAllowInteract());
        if (!InventoryModule.service().openOffline(viewer, id, ender, editable)) {
            Messages.send(viewer, plugin.translator(), TranslationKey.INV_OFFLINE_BUSY, name);
        }
    }

    private static void openInventoryView(ZellysNexus plugin, Player viewer, Player target, boolean ender) {
        if (!ThreadRouter.REGIONIZED || plugin.getServer().isOwnedByCurrentRegion(target)) {
            if (ender) {
                SPECTATING_EC.add(viewer.getUniqueId());
                viewer.openInventory(target.getEnderChest());
            } else {
                SPECTATING_INV.add(viewer.getUniqueId());
                viewer.openInventory(target.getInventory());
            }
            return;
        }
        ThreadRouter.owner(plugin, target, () -> {
            if (!target.isOnline() || !viewer.isOnline()) {
                return;
            }
            if (ender) {
                ItemStack[] snapshot = DeathBackup.copy(target.getEnderChest().getContents());
                org.bukkit.inventory.Inventory view = org.bukkit.Bukkit.createInventory(null, 27, net.kyori.adventure.text.Component.text(target.getName()));
                view.setContents(snapshot);
                ThreadRouter.owner(plugin, viewer, () -> {
                    if (viewer.isOnline()) {
                        SNAPSHOT_SPECTATORS.add(viewer.getUniqueId());
                        SPECTATING_EC.add(viewer.getUniqueId());
                        viewer.openInventory(view);
                    }
                });
            } else {
                ItemStack[] contents = DeathBackup.copy(target.getInventory().getContents());
                org.bukkit.inventory.Inventory view = org.bukkit.Bukkit.createInventory(null, 45, net.kyori.adventure.text.Component.text(target.getName()));
                for (int i = 0; i < Math.min(contents.length, 41); i++) {
                    view.setItem(i, contents[i]);
                }
                ThreadRouter.owner(plugin, viewer, () -> {
                    if (viewer.isOnline()) {
                        SNAPSHOT_SPECTATORS.add(viewer.getUniqueId());
                        SPECTATING_INV.add(viewer.getUniqueId());
                        viewer.openInventory(view);
                    }
                });
            }
        });
    }
}

public final class InventoryModule {
    private static volatile SnapshotService active;

    private InventoryModule() {
    }

    public static SnapshotService service() {
        return active;
    }

    public static void disable() {
        SnapshotService current = active;
        active = null;
        if (current != null) {
            current.shutdown();
        }
    }

    public static long enable(ZellysNexus plugin) {
        return enable(plugin, plugin.znCommand());
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand) {
        long start = System.nanoTime();
        SnapshotService snapshots = new SnapshotService(plugin,
                new SnapshotStore(dev.zellys.nexus.config.ModulePaths.inventoryDir(plugin.getDataFolder().toPath())),
                dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "inventory"));
        active = snapshots;
        plugin.onPlayerErase("inventory", person -> snapshots.store().forget(person.ids()));
        plugin.registerEvents("inventory", new InventoryEventListener(plugin));
        plugin.registerEvents("inventory", snapshots);
        plugin.onModuleReload("inventory", snapshots::reload);
        snapshots.reload();
        InventorySubcommand cmd = new InventorySubcommand(plugin);
        if (znCommand != null) {
            znCommand.registerHandler("inventory", null, cmd);
        }
        for (String node : List.of(InventorySubcommand.SEE, InventorySubcommand.CLEAR, InventorySubcommand.CLONE,
                InventorySubcommand.GIVE, InventorySubcommand.ROLLBACK, InventorySubcommand.ADMIN)) {
            plugin.permission(node, PermissionDefault.OP);
        }
        return (System.nanoTime() - start) / 1_000_000;
    }
}
