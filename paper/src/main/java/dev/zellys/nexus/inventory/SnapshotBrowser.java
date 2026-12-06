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

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogUnavailable;
import dev.zellys.nexus.dialog.InventoryDialog;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import dev.zellys.nexus.text.Messages;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

final class SnapshotBrowser {
    static final int MAX_PLAYERS = 60;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private SnapshotBrowser() {
    }

    static String time(long millis) {
        return TIME.format(Instant.ofEpochMilli(millis));
    }

    static TranslationKey causeKey(SnapshotStore.Cause cause) {
        return switch (cause) {
            case DEATH -> TranslationKey.INV_CAUSE_DEATH;
            case QUIT -> TranslationKey.INV_CAUSE_QUIT;
            case JOIN -> TranslationKey.INV_CAUSE_JOIN;
            case WORLD_CHANGE -> TranslationKey.INV_CAUSE_WORLD_CHANGE;
            case MANUAL -> TranslationKey.INV_CAUSE_MANUAL;
        };
    }

    static List<UUID> orderedPlayers(List<UUID> known, java.util.function.Predicate<UUID> online, java.util.function.Function<UUID, String> name) {
        return known.stream()
            .sorted(Comparator.<UUID, Boolean>comparing(id -> !online.test(id))
                .thenComparing(id -> {
                    String n = name.apply(id);
                    return n == null ? id.toString() : n.toLowerCase(Locale.ROOT);
                }))
            .toList();
    }

    private static String nameOf(SnapshotService service, UUID id) {
        String name = service.store().nameOf(id);
        return name == null || name.isBlank() ? id.toString() : name;
    }

    static void showPlayers(@NotNull ZellysNexus plugin, @NotNull Player viewer, @NotNull SnapshotService service) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, viewer);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, viewer);
            return;
        }
        Translator t = plugin.translator();
        List<UUID> players = orderedPlayers(service.store().knownPlayers(), id -> plugin.getServer().getPlayer(id) != null, id -> service.store().nameOf(id));
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogBodyEntry.text(Component.text(t.get(players.isEmpty() ? TranslationKey.DIALOG_ROLLBACK_EMPTY : TranslationKey.DIALOG_ROLLBACK_HINT), NexusDialogStyles.SOFT_GRAY)));
        if (players.size() > MAX_PLAYERS) {
            body.add(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_TRUNCATED, MAX_PLAYERS, players.size()), NexusDialogStyles.DARK_GRAY)));
        }
        List<DialogButton> actions = new ArrayList<>();
        for (UUID id : players.subList(0, Math.min(players.size(), MAX_PLAYERS))) {
            String name = nameOf(service, id);
            boolean online = plugin.getServer().getPlayer(id) != null;
            int count = service.store().list(id).size();
            actions.add(new DialogButton("player_" + id,
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_ENTRY, name, count), online ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(online ? TranslationKey.DIALOG_ROLLBACK_ONLINE : TranslationKey.DIALOG_ROLLBACK_OFFLINE), NexusDialogStyles.DARK_GRAY),
                p -> showSnapshots(plugin, p, service, id)));
        }
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> InventoryDialog.show(plugin, p, DialogOrigin.ADMIN_MENU));
        bridge.showMultiAction(viewer, title(t.get(TranslationKey.DIALOG_ROLLBACK_TITLE)), body, actions, back, 2);
    }

    static boolean showSnapshots(@NotNull ZellysNexus plugin, @NotNull Player viewer, @NotNull SnapshotService service, @NotNull UUID target) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, viewer);
        if (bridge == null) {
            return false;
        }
        Translator t = plugin.translator();
        String name = nameOf(service, target);
        List<SnapshotStore.Snapshot> snapshots = service.store().list(target);
        List<DialogBodyEntry> body = List.of(DialogBodyEntry.text(Component.text(
            t.get(snapshots.isEmpty() ? TranslationKey.INV_NO_SNAPSHOTS : TranslationKey.DIALOG_ROLLBACK_LIST_HINT, name), NexusDialogStyles.SOFT_GRAY)));
        List<DialogButton> actions = new ArrayList<>();
        Player online = plugin.getServer().getPlayer(target);
        if (online != null) {
            actions.add(new DialogButton("take_snapshot",
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_TAKE), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_TAKE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn inventory snapshot " + online.getName());
                    bridge.closeDialog(p);
                }));
        }
        for (SnapshotStore.Snapshot snap : snapshots) {
            actions.add(new DialogButton("snapshot_" + snap.id(),
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_SNAPSHOT_ENTRY, time(snap.id()), t.get(causeKey(snap.cause()))), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_SNAPSHOT_DESC, snap.items(), snap.world()), NexusDialogStyles.DARK_GRAY),
                p -> showDetail(plugin, p, service, target, snap.id())));
        }
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> showPlayers(plugin, p, service));
        bridge.showMultiAction(viewer, title(t.get(TranslationKey.DIALOG_ROLLBACK_LIST_TITLE, name)), body, actions, back, 1);
        return true;
    }

    static void showDetail(@NotNull ZellysNexus plugin, @NotNull Player viewer, @NotNull SnapshotService service, @NotNull UUID target, long id) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, viewer);
        Translator t = plugin.translator();
        SnapshotStore.Snapshot snap = service.store().get(target, id);
        if (bridge == null || snap == null) {
            Messages.send(viewer, t, TranslationKey.INV_SNAPSHOT_NOT_FOUND, id);
            return;
        }
        String name = nameOf(service, target);
        String base = "zn inventory %s " + name + " " + id;
        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.icon(Material.CLOCK, Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_DETAIL_TIME, time(snap.id()), t.get(causeKey(snap.cause()))), NexusDialogStyles.SOFT_GRAY)),
            DialogBodyEntry.icon(Material.COMPASS, Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_DETAIL_LOCATION, snap.world(),
                Math.round(snap.x()), Math.round(snap.y()), Math.round(snap.z())), NexusDialogStyles.SOFT_GRAY)),
            DialogBodyEntry.icon(Material.EXPERIENCE_BOTTLE, Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_DETAIL_STATS, snap.level(),
                Math.round(snap.health()), snap.food(), snap.items()), NexusDialogStyles.SOFT_GRAY)));
        List<DialogButton> actions = new ArrayList<>();
        actions.add(command("preview_inventory", t, TranslationKey.DIALOG_ROLLBACK_PREVIEW_INV, TranslationKey.DIALOG_ROLLBACK_PREVIEW_INV_DESC, NexusDialogStyles.SOFT_BLUE,
            bridge, String.format(base, "preview") + " inventory"));
        actions.add(command("preview_ender", t, TranslationKey.DIALOG_ROLLBACK_PREVIEW_ENDER, TranslationKey.DIALOG_ROLLBACK_PREVIEW_ENDER_DESC, NexusDialogStyles.SOFT_BLUE,
            bridge, String.format(base, "preview") + " enderchest"));
        for (SnapshotService.Part part : SnapshotService.Part.values()) {
            TranslationKey label = switch (part) {
                case INVENTORY -> TranslationKey.DIALOG_ROLLBACK_RESTORE_INV;
                case ENDERCHEST -> TranslationKey.DIALOG_ROLLBACK_RESTORE_ENDER;
                case ALL -> TranslationKey.DIALOG_ROLLBACK_RESTORE_ALL;
            };
            String command = String.format(base, "restore") + " " + part.name().toLowerCase(Locale.ROOT);
            actions.add(new DialogButton("restore_" + part.name().toLowerCase(Locale.ROOT),
                Component.text(t.get(label), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_RESTORE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> confirmRestore(plugin, bridge, p, service, target, id, t.get(label), name, command)));
        }
        World world = plugin.getServer().getWorld(snap.world());
        if (world != null) {
            actions.add(new DialogButton("teleport",
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_TELEPORT), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_TELEPORT_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    AsyncFailures.logged(p.teleportAsync(new Location(world, snap.x(), snap.y(), snap.z())));
                }));
        }
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> showSnapshots(plugin, p, service, target));
        bridge.showMultiAction(viewer, title(t.get(TranslationKey.DIALOG_ROLLBACK_DETAIL_TITLE, name, time(snap.id()))), body, actions, back, 2);
    }

    private static DialogButton command(String id, Translator t, TranslationKey label, TranslationKey tip, net.kyori.adventure.text.format.TextColor color,
                                        DialogBridge bridge, String command) {
        return new DialogButton(id, Component.text(t.get(label), color), Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY), p -> {
            bridge.closeDialog(p);
            p.performCommand(command);
        });
    }

    private static void confirmRestore(ZellysNexus plugin, DialogBridge bridge, Player viewer, SnapshotService service, UUID target, long id,
                                       String what, String name, String command) {
        Translator t = plugin.translator();
        AtomicBoolean fired = new AtomicBoolean(false);
        bridge.showConfirmation(viewer,
            title(what),
            List.of(Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_CONFIRM, what, name, time(id)), NexusDialogStyles.SOFT_GRAY)),
            new DialogButton("confirm_restore", Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_CONFIRM_BTN), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.DIALOG_ROLLBACK_RESTORE_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                    if (fired.compareAndSet(false, true)) {
                        bridge.closeDialog(p);
                        p.performCommand(command);
                    }
                }),
            DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> showDetail(plugin, p, service, target, id)));
    }

    static void printSnapshots(@NotNull ZellysNexus plugin, @NotNull Player viewer, @NotNull SnapshotService service, @NotNull UUID target) {
        Translator t = plugin.translator();
        String name = nameOf(service, target);
        List<SnapshotStore.Snapshot> snapshots = service.store().list(target);
        if (snapshots.isEmpty()) {
            Messages.send(viewer, t, TranslationKey.INV_NO_SNAPSHOTS, name);
            return;
        }
        Messages.send(viewer, t, TranslationKey.INV_SNAPSHOTS_HEADER, name);
        for (SnapshotStore.Snapshot snap : snapshots) {
            Messages.send(viewer, t, TranslationKey.INV_SNAPSHOT_LINE, snap.id(), time(snap.id()), t.get(causeKey(snap.cause())), snap.items(), snap.world());
        }
    }

    private static Component title(String text) {
        return Component.text(text, NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD);
    }
}
