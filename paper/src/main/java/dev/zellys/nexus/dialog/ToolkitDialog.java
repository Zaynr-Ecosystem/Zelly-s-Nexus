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

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitModule;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ToolkitDialog {
    static final String FIELD_TIME = "time";
    static final String FIELD_WEATHER = "weather";
    static final String FIELD_GAMEMODE = "gamemode";
    static final String KEEP = "keep";
    private static final List<String> TIMES = List.of("day", "noon", "night", "midnight");
    private static final List<String> WEATHERS = List.of("clear", "rain", "thunder");
    private static final List<String> GAMEMODES = List.of("survival", "creative", "adventure", "spectator");

    private ToolkitDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        Runnable self = () -> show(plugin, player, backOrigin);
        List<DialogButton> actions = new ArrayList<>();

        if (canUse(player, "heal")) {
            actions.add(rerun(t, "heal", TranslationKey.DIALOG_TOOLKIT_HEAL, TranslationKey.DIALOG_TOOLKIT_HEAL_DESC, NexusDialogStyles.PASTEL_MINT, self));
        }
        if (canUse(player, "feed")) {
            actions.add(rerun(t, "feed", TranslationKey.DIALOG_TOOLKIT_FEED, TranslationKey.DIALOG_TOOLKIT_FEED_DESC, NexusDialogStyles.PASTEL_GOLD, self));
        }
        if (canUse(player, "fly")) {
            actions.add(rerun(t, "fly", TranslationKey.DIALOG_TOOLKIT_FLY_BTN, TranslationKey.DIALOG_TOOLKIT_FLY_DESC, NexusDialogStyles.PASTEL_BLUE, self));
        }
        if (canUse(player, "god")) {
            actions.add(rerun(t, "god", TranslationKey.DIALOG_TOOLKIT_GOD_BTN, TranslationKey.DIALOG_TOOLKIT_GOD_DESC, NexusDialogStyles.PASTEL_CORAL, self));
        }
        if (canUse(player, "vanish")) {
            actions.add(rerun(t, "vanish", TranslationKey.DIALOG_TOOLKIT_VANISH_BTN, TranslationKey.DIALOG_TOOLKIT_VANISH_DESC, NexusDialogStyles.PASTEL_PURPLE, self));
        }
        if (canUse(player, "hat")) {
            actions.add(rerun(t, "hat", TranslationKey.DIALOG_TOOLKIT_HAT, TranslationKey.DIALOG_TOOLKIT_HAT_DESC, NexusDialogStyles.SOFT_BLUE, self));
        }
        if (canUse(player, "workbench")) {
            actions.add(closeAndRun(bridge, t, "workbench", TranslationKey.DIALOG_TOOLKIT_WORKBENCH, TranslationKey.DIALOG_TOOLKIT_WORKBENCH_DESC, NexusDialogStyles.SOFT_BLUE));
        }
        if (canUse(player, "enderchest")) {
            actions.add(closeAndRun(bridge, t, "enderchest", TranslationKey.DIALOG_TOOLKIT_ENDERCHEST, TranslationKey.DIALOG_TOOLKIT_ENDERCHEST_DESC, NexusDialogStyles.PASTEL_PURPLE));
        }
        if (canUse(player, "disposal")) {
            actions.add(closeAndRun(bridge, t, "disposal", TranslationKey.DIALOG_TOOLKIT_DISPOSAL, TranslationKey.DIALOG_TOOLKIT_DISPOSAL_DESC, NexusDialogStyles.SOFT_GRAY));
        }
        if (canUse(player, "kit")) {
            actions.add(button(t, "kits", TranslationKey.DIALOG_TOOLKIT_KITS, TranslationKey.DIALOG_TOOLKIT_KITS_DESC, NexusDialogStyles.PASTEL_GOLD,
                p -> KitsDialog.show(plugin, p, self)));
        }
        if (SocialDialog.available(player)) {
            actions.add(button(t, "social", TranslationKey.SOCIAL_DIALOG_TITLE, TranslationKey.SOCIAL_MENU_TIP, NexusDialogStyles.PASTEL_MINT,
                p -> SocialDialog.show(plugin, p, self)));
        }
        if (canUse(player, "time") || canUse(player, "weather") || canUse(player, "gamemode")) {
            actions.add(button(t, "server", TranslationKey.DIALOG_TOOLKIT_SERVER, TranslationKey.DIALOG_TOOLKIT_SERVER_DESC, NexusDialogStyles.SOFT_BLUE,
                p -> showServer(plugin, bridge, p, self)));
        }
        if (canUse(player, "setspawn")) {
            actions.add(rerun(t, "setspawn", TranslationKey.DIALOG_TOOLKIT_SET_SPAWN, TranslationKey.DIALOG_TOOLKIT_SET_SPAWN_DESC, NexusDialogStyles.PASTEL_CORAL, self));
        }
        if (plugin.isClientModActive() && canUse(player, "prank")) {
            actions.add(button(t, "prank", TranslationKey.MENU_PRANK, TranslationKey.MENU_PRANK_TIP, NexusDialogStyles.PASTEL_CORAL,
                p -> {
                    DialogNavigation.cameFrom(p, "prank", self);
                    PrankDialog.show(plugin, p, backOrigin);
                }));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title(t, TranslationKey.DIALOG_TOOLKIT_TITLE), DialogChrome.framed(t, TranslationKey.DIALOG_TOOLKIT_TITLE, org.bukkit.Material.IRON_PICKAXE, body(t, TranslationKey.DIALOG_TOOLKIT_BODY)), DialogChrome.withSettings(plugin, player, "toolkit", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    private static void showServer(ZellysNexus plugin, DialogBridge bridge, Player player, Runnable back) {
        Translator t = plugin.translator();
        List<DialogFormField> fields = new ArrayList<>();
        if (canUse(player, "time")) {
            fields.add(keepDropdown(t, FIELD_TIME, TranslationKey.DIALOG_TOOLKIT_TIME, TIMES));
        }
        if (canUse(player, "weather")) {
            fields.add(keepDropdown(t, FIELD_WEATHER, TranslationKey.DIALOG_TOOLKIT_WEATHER, WEATHERS));
        }
        if (canUse(player, "gamemode")) {
            fields.add(keepDropdown(t, FIELD_GAMEMODE, TranslationKey.DIALOG_TOOLKIT_GAMEMODE_TITLE, GAMEMODES));
        }
        bridge.showForm(player, title(t, TranslationKey.DIALOG_TOOLKIT_SERVER), body(t, TranslationKey.DIALOG_TOOLKIT_SERVER_DESC), fields,
            Component.text(t.get(TranslationKey.DIALOG_TOOLKIT_APPLY), NexusDialogStyles.PASTEL_MINT),
            values -> {
                serverCommands(values).forEach(player::performCommand);
                showServer(plugin, bridge, player, back);
            },
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run()));
    }

    static @NotNull List<String> serverCommands(@NotNull DialogFormValues values) {
        List<String> commands = new ArrayList<>();
        for (String field : List.of(FIELD_TIME, FIELD_WEATHER, FIELD_GAMEMODE)) {
            String choice = values.choice(field);
            if (!choice.isEmpty() && !KEEP.equals(choice)) {
                commands.add("zn toolkit " + field + " " + choice);
            }
        }
        return commands;
    }

    private static DialogFormField keepDropdown(Translator t, String key, TranslationKey label, List<String> choices) {
        List<DialogFormField.Option> options = new ArrayList<>();
        options.add(new DialogFormField.Option(KEEP, Component.text(t.get(TranslationKey.DIALOG_TOOLKIT_KEEP))));
        for (String choice : choices) {
            options.add(new DialogFormField.Option(choice, Component.text(choiceLabel(t, choice))));
        }
        return new DialogFormField.Dropdown(key, Component.text(t.get(label)), options, KEEP);
    }

    private static String choiceLabel(Translator t, String choice) {
        return switch (choice) {
            case "day" -> t.get(TranslationKey.DIALOG_TOOLKIT_TIME_DAY);
            case "noon" -> t.get(TranslationKey.DIALOG_TOOLKIT_TIME_NOON);
            case "night" -> t.get(TranslationKey.DIALOG_TOOLKIT_TIME_NIGHT);
            case "midnight" -> t.get(TranslationKey.DIALOG_TOOLKIT_TIME_MIDNIGHT);
            case "clear" -> t.get(TranslationKey.DIALOG_TOOLKIT_WEATHER_CLEAR);
            case "rain" -> t.get(TranslationKey.DIALOG_TOOLKIT_WEATHER_RAIN);
            case "thunder" -> t.get(TranslationKey.DIALOG_TOOLKIT_WEATHER_THUNDER);
            default -> Character.toUpperCase(choice.charAt(0)) + choice.substring(1);
        };
    }

    private static DialogButton rerun(Translator t, String action, TranslationKey label, TranslationKey tip, TextColor color, Runnable self) {
        return button(t, action, label, tip, color, p -> {
            p.performCommand("zn toolkit " + action);
            self.run();
        });
    }

    private static DialogButton closeAndRun(DialogBridge bridge, Translator t, String action, TranslationKey label, TranslationKey tip, TextColor color) {
        return button(t, action, label, tip, color, p -> {
            bridge.closeDialog(p);
            p.performCommand("zn toolkit " + action);
        });
    }

    private static DialogButton button(Translator t, String id, TranslationKey label, TranslationKey tip, TextColor color, DialogButton.DialogClickHandler handler) {
        return new DialogButton(id,
            Component.text(t.get(label), color),
            Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY),
            handler);
    }

    private static Component title(Translator t, TranslationKey key) {
        return Component.text(t.get(key), NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD);
    }

    private static List<DialogBodyEntry> body(Translator t, TranslationKey key) {
        return List.of(DialogBodyEntry.text(Component.text(t.get(key), NexusDialogStyles.SOFT_GRAY)));
    }

    public static boolean canUse(@NotNull Player player, @NotNull String action) {
        List<DomainCommands> domains = ToolkitModule.activeDomains();
        if (domains != null) {
            for (DomainCommands domain : domains) {
                if (domain.handler(action) != null) {
                    return domain.hasPermission(player, action);
                }
            }
            return false;
        }
        return player.hasPermission("zn.toolkit." + action)
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.toolkit.admin");
    }
}
