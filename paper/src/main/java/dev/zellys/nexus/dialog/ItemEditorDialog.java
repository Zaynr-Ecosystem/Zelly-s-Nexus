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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

public final class ItemEditorDialog {
    private static final String FIELD_FLAG = "flag";
    private static final String FIELD_REMOVE = "remove";
    private static final String FIELD_PROPERTY = "property";
    private static final String FIELD_VALUE = "value";

    private ItemEditorDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            plugin.translator().get(TranslationKey.MENU_ITEMEDIT_TITLE),
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(plugin.translator().get(TranslationKey.MODULE_ITEMEDIT_DESC), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "name",
            Component.text(plugin.translator().get(TranslationKey.MENU_ITEMEDIT_RENAME), NexusDialogStyles.PASTEL_GOLD),
            Component.text(plugin.translator().get(TranslationKey.MENU_ITEMEDIT_RENAME_TIP), NexusDialogStyles.DARK_GRAY),
            p -> promptCommand(plugin, bridge, p, backOrigin, TranslationKey.MENU_ITEMEDIT_RENAME, TranslationKey.MENU_ITEMEDIT_RENAME_TIP, "name", val -> "zn itemedit rename " + val)
        ));

        actions.add(new DialogButton(
            "lore",
            Component.text(plugin.translator().get(TranslationKey.MENU_ITEMEDIT_LORE), NexusDialogStyles.SOFT_BLUE),
            Component.text(plugin.translator().get(TranslationKey.MENU_ITEMEDIT_LORE_TIP), NexusDialogStyles.DARK_GRAY),
            p -> promptCommand(plugin, bridge, p, backOrigin, TranslationKey.MENU_ITEMEDIT_LORE, TranslationKey.MENU_ITEMEDIT_LORE_TIP, "lore", val -> "zn itemedit lore add " + val)
        ));

        actions.add(new DialogButton(
            "enchant",
            Component.text(plugin.translator().get(TranslationKey.MENU_ITEMEDIT_ENCHANT), NexusDialogStyles.PASTEL_PURPLE),
            Component.text(plugin.translator().get(TranslationKey.MENU_ITEMEDIT_ENCHANT_TIP), NexusDialogStyles.DARK_GRAY),
            p -> promptCommand(plugin, bridge, p, backOrigin, TranslationKey.MENU_ITEMEDIT_ENCHANT, TranslationKey.MENU_ITEMEDIT_ENCHANT_TIP, "enchant", val -> {
                String[] parts = val.split("\\s+");
                return parts.length >= 2 ? "zn itemedit enchant " + val : "zn itemedit enchant " + val + " 1";
            })
        ));

        actions.add(new DialogButton(
            "attribute",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_ATTRIBUTE), NexusDialogStyles.PASTEL_BLUE),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_ATTRIBUTE_DESC), NexusDialogStyles.DARK_GRAY),
            p -> promptCommand(plugin, bridge, p, backOrigin, TranslationKey.DIALOG_ITEMEDIT_ATTRIBUTE, TranslationKey.DIALOG_ITEMEDIT_ATTRIBUTE_DESC, "attribute", val -> "zn itemedit attribute add " + val)
        ));

        actions.add(new DialogButton(
            "flags",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_FLAGS), NexusDialogStyles.SOFT_BLUE),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_FLAGS_DESC), NexusDialogStyles.DARK_GRAY),
            p -> showFlagsForm(plugin, bridge, p, backOrigin)
        ));

        actions.add(new DialogButton(
            "model",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_MODEL), NexusDialogStyles.PASTEL_PURPLE),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_MODEL_DESC), NexusDialogStyles.DARK_GRAY),
            p -> promptCommand(plugin, bridge, p, backOrigin, TranslationKey.DIALOG_ITEMEDIT_MODEL, TranslationKey.DIALOG_ITEMEDIT_MODEL_DESC, "model", val -> "zn itemedit custommodeldata " + val)
        ));

        actions.add(new DialogButton(
            "properties",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_PROPERTIES), NexusDialogStyles.PASTEL_MINT),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_PROPERTIES_DESC), NexusDialogStyles.DARK_GRAY),
            p -> showPropertiesForm(plugin, bridge, p, backOrigin)
        ));

        boolean unbreakable = isUnbreakable(player);
        actions.add(new DialogButton(
            "unbreakable",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_UNBREAKABLE_STATE,
                plugin.translator().get(unbreakable ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_DISABLED)),
                unbreakable ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_CORAL),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_UNBREAKABLE_DESC), NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn itemedit unbreakable " + !unbreakable);
                show(plugin, p, backOrigin);
            }
        ));

        actions.add(new DialogButton(
            "lore_clear",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_LORE_CLEAR), NexusDialogStyles.PASTEL_CORAL),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_ITEMEDIT_LORE_CLEAR_DESC), NexusDialogStyles.DARK_GRAY),
            p -> showLoreClearConfirm(plugin, bridge, p, backOrigin)
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else if (backOrigin == DialogOrigin.ADMIN_MENU) {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.MENU_ITEMEDIT_TITLE, org.bukkit.Material.ANVIL, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "itemedit", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    private static void showFlagsForm(ZellysNexus plugin, DialogBridge bridge, Player player, DialogOrigin backOrigin) {
        Translator t = plugin.translator();
        List<DialogFormField.Option> flags = java.util.Arrays.stream(ItemFlag.values())
            .map(flag -> new DialogFormField.Option(flag.name(), Component.text(flag.name())))
            .toList();
        List<DialogFormField> fields = List.of(
            new DialogFormField.Dropdown(FIELD_FLAG, Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_FLAG)), flags, flags.get(0).id()),
            new DialogFormField.Toggle(FIELD_REMOVE, Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_FLAG_REMOVE)), false)
        );
        bridge.showForm(player,
            Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_FLAGS), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD),
            List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_FLAGS_DESC), NexusDialogStyles.SOFT_GRAY))),
            fields,
            Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_APPLY), NexusDialogStyles.PASTEL_MINT),
            values -> {
                player.performCommand(flagCommand(values));
                show(plugin, player, backOrigin);
            },
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p, backOrigin)));
    }

    private static void showPropertiesForm(ZellysNexus plugin, DialogBridge bridge, Player player, DialogOrigin backOrigin) {
        Translator t = plugin.translator();
        List<DialogFormField.Option> properties = dev.zellys.nexus.itemedit.ItemProperties.NAMES.stream()
            .map(name -> new DialogFormField.Option(name, Component.text(name)))
            .toList();
        List<DialogFormField> fields = List.of(
            new DialogFormField.Dropdown(FIELD_PROPERTY, Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_PROPERTY)), properties, properties.get(0).id()),
            new DialogFormField.Text(FIELD_VALUE, Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_VALUE)), "", 64)
        );
        bridge.showForm(player,
            Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_PROPERTIES), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD),
            List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_PROPERTIES_DESC), NexusDialogStyles.SOFT_GRAY))),
            fields,
            Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_APPLY), NexusDialogStyles.PASTEL_MINT),
            values -> {
                String command = propertyCommand(values);
                if (command != null) {
                    player.performCommand(command);
                }
                show(plugin, player, backOrigin);
            },
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p, backOrigin)));
    }

    static String propertyCommand(@NotNull DialogFormValues values) {
        String value = values.text(FIELD_VALUE).trim();
        if (value.isEmpty() || value.contains(" ")) {
            return null;
        }
        return "zn itemedit " + values.choice(FIELD_PROPERTY) + " " + value;
    }

    static @NotNull String flagCommand(@NotNull DialogFormValues values) {
        return "zn itemedit flags " + (values.toggle(FIELD_REMOVE) ? "remove " : "add ") + values.choice(FIELD_FLAG);
    }

    private static void showLoreClearConfirm(ZellysNexus plugin, DialogBridge bridge, Player player, DialogOrigin backOrigin) {
        Translator t = plugin.translator();
        java.util.concurrent.atomic.AtomicBoolean fired = new java.util.concurrent.atomic.AtomicBoolean(false);
        bridge.showConfirmation(player,
            Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_LORE_CLEAR), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
            List.of(Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_LORE_CLEAR_CONFIRM), NexusDialogStyles.SOFT_GRAY)),
            new DialogButton("confirm_lore_clear", Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_LORE_CLEAR), NexusDialogStyles.PASTEL_CORAL), Component.text(t.get(TranslationKey.DIALOG_ITEMEDIT_LORE_CLEAR_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                if (fired.compareAndSet(false, true)) {
                    p.performCommand("zn itemedit lore clear");
                    show(plugin, p, backOrigin);
                }
            }),
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p, backOrigin)));
    }

    private static boolean isUnbreakable(Player player) {
        ItemStack hand = player.getInventory() == null ? null : player.getInventory().getItemInMainHand();
        ItemMeta meta = hand == null || hand.getType().isAir() ? null : hand.getItemMeta();
        return meta != null && meta.isUnbreakable();
    }

    private static void promptCommand(
        ZellysNexus plugin,
        DialogBridge bridge,
        Player player,
        DialogOrigin backOrigin,
        TranslationKey titleKey,
        TranslationKey tipKey,
        String fieldKey,
        java.util.function.Function<String, String> commandBuilder
    ) {
        String label = plugin.translator().get(titleKey);
        String tip = plugin.translator().get(tipKey);
        bridge.showValueInput(
            player,
            Component.text(label, NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD),
            List.of(DialogBodyEntry.text(Component.text(tip, NexusDialogStyles.SOFT_GRAY))),
            DialogTextField.of(fieldKey, Component.text(label), ""),
            val -> {
                String trimmed = val == null ? "" : val.trim();
                if (!trimmed.isEmpty()) {
                    String cmd = commandBuilder.apply(trimmed);
                    dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                        player.performCommand(cmd);
                        show(plugin, player, backOrigin);
                    });
                } else {
                    show(plugin, player, backOrigin);
                }
            },
            DialogNavigation.backButton(plugin, DialogOrigin.NONE, backP -> show(plugin, backP, backOrigin))
        );
    }
}
