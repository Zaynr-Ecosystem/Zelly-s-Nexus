/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PrankDialog {

    private PrankDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        showForTarget(plugin, player, null, backOrigin);
    }

    public static void showForTarget(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable Player target, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            target != null ? "Prank: " + target.getName() : "Prank Operations",
            NexusDialogStyles.PASTEL_CORAL,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(
                target != null
                    ? "Select a prank level to execute on " + target.getName() + ", or open the inventory menu."
                    : "Select a prank level or open the interactive inventory menu.",
                NexusDialogStyles.SOFT_GRAY
            ))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "level_1",
            Component.text("Prank Level 1", NexusDialogStyles.SOFT_BLUE),
            Component.text("Execute level 1 prank", NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "1", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_2",
            Component.text("Prank Level 2", NexusDialogStyles.PASTEL_MINT),
            Component.text("Execute level 2 prank", NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "2", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_3",
            Component.text("Prank Level 3", NexusDialogStyles.PASTEL_GOLD),
            Component.text("Execute level 3 prank", NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "3", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_4",
            Component.text("Prank Level 4", NexusDialogStyles.PASTEL_PURPLE),
            Component.text("Execute level 4 prank", NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "4", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_5",
            Component.text("Prank Level 5", NexusDialogStyles.PASTEL_CORAL),
            Component.text("Execute level 5 prank", NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "5", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_6",
            Component.text("Prank Level 5.5", NexusDialogStyles.PASTEL_CORAL),
            Component.text("Execute meme level 5.5 prank", NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "5.5", backOrigin)
        ));

        actions.add(new DialogButton(
            "inventory_menu",
            Component.text("Inventory Menu", NexusDialogStyles.PASTEL_MINT),
            Component.text("Open custom inventory chest GUI", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                showInventoryMenu(plugin, p, target);
            }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    private static void triggerPrank(ZellysNexus plugin, Player sender, @Nullable Player target, String level, DialogOrigin backOrigin) {
        if (target != null) {
            sender.performCommand("zn prank " + target.getName() + " " + level);
        } else {
            sender.performCommand("zn prank " + sender.getName() + " " + level);
        }
        showForTarget(plugin, sender, target, backOrigin);
    }

    public static void showInventoryMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable Player target) {
        PrankInventoryHolder holder = new PrankInventoryHolder(target);
        Inventory inv = Bukkit.createInventory(
            holder,
            27,
            Component.text(target != null ? "Pranks: " + target.getName() : "Prank Menu", NexusDialogStyles.PASTEL_CORAL)
        );
        holder.setInventory(inv);

        inv.setItem(10, createItem(Material.FEATHER, "Prank Level 1", "Execute level 1"));
        inv.setItem(11, createItem(Material.SNOWBALL, "Prank Level 2", "Execute level 2"));
        inv.setItem(12, createItem(Material.EGG, "Prank Level 3", "Execute level 3"));
        inv.setItem(13, createItem(Material.TNT, "Prank Level 4", "Execute level 4"));
        inv.setItem(14, createItem(Material.FIREWORK_ROCKET, "Prank Level 5", "Execute level 5"));
        inv.setItem(15, createItem(Material.PUFFERFISH, "Prank Level 5.5", "Execute meme level 5.5"));
        inv.setItem(22, createItem(Material.BARRIER, "Close", "Click to close inventory"));

        player.openInventory(inv);
    }

    private static ItemStack createItem(Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name, NexusDialogStyles.PASTEL_CORAL));
            meta.lore(List.of(Component.text(lore, NexusDialogStyles.DARK_GRAY)));
            item.setItemMeta(meta);
        }
        return item;
    }
}
