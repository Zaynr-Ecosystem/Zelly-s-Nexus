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
package dev.zellys.nexus.toolkit;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogPager;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class ToolkitMenu {
    private ToolkitMenu() {
    }

    private static boolean can(ToolkitSubcommand toolkit, Player player, String action) {
        DomainCommands domain = toolkit.domainOf(action);
        return domain != null && domain.hasPermission(player, action);
    }

    public static void showMain(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player) {
        showMain(translator, toolkit, data, player, null);
    }

    public static void showMain(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, @Nullable Runnable back) {
        Runnable self = () -> showMain(translator, toolkit, data, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_TOOLKIT_TITLE)
                .header(TranslationKey.DIALOG_TOOLKIT_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_TELEPORTS, DialogPalette.SOFT_BLUE),
                view -> showTeleports(translator, toolkit, data, player, self)));

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_ACTIONS, DialogPalette.SOFT_BLUE),
                view -> showActions(translator, toolkit, data, player, self)));

        if (can(toolkit, player, "kit")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_KITS, DialogPalette.SOFT_BLUE),
                    view -> showKits(translator, toolkit, data, player, 0, self)));
        }

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_SERVER, DialogPalette.SOFT_BLUE),
                view -> showServer(translator, toolkit, data, player, self)));

        screen.back(back);
        screen.open(player);
    }

    public static void showTeleports(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player) {
        showTeleports(translator, toolkit, data, player, null);
    }

    public static void showTeleports(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, @Nullable Runnable back) {
        Runnable self = () -> showTeleports(translator, toolkit, data, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_TOOLKIT_TELEPORTS)
                .header(TranslationKey.DIALOG_TOOLKIT_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        if (can(toolkit, player, "spawn")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_SPAWN, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit spawn")));
        }

        if (can(toolkit, player, "setspawn")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_SET_SPAWN, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn toolkit setspawn")));
        }

        if (can(toolkit, player, "home")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_HOMES_TITLE, DialogPalette.SOFT_BLUE),
                    view -> showHomes(translator, toolkit, data, player, 0, self)));
        }

        if (can(toolkit, player, "warp")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_WARPS_TITLE, DialogPalette.SOFT_BLUE),
                    view -> showWarps(translator, toolkit, data, player, 0, self)));
        }

        if (can(toolkit, player, "tpr")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_TPR, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit tpr")));
        }

        if (can(toolkit, player, "back")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_BACK, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit back")));
        }

        screen.back(back, TranslationKey.DIALOG_TOOLKIT_TITLE);
        screen.open(player);
    }

    public static void showHomes(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, int page) {
        showHomes(translator, toolkit, data, player, page, null);
    }

    public static void showHomes(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, int page, @Nullable Runnable back) {
        Object raw = data.homesData.get(player.getUniqueId().toString());
        List<PaperDialogs.Button> entries = new ArrayList<>();
        if (raw instanceof Map<?, ?> userHomes) {
            for (Object key : userHomes.keySet()) {
                String name = String.valueOf(key);
                entries.add(new PaperDialogs.Button(
                        PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, name, "Home"),
                        view -> player.performCommand("zn toolkit home " + name)));
            }
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_TOOLKIT_HOMES_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                TranslationKey.DIALOG_TOOLKIT_NO_HOMES,
                entries,
                page,
                back,
                TranslationKey.DIALOG_TOOLKIT_TELEPORTS,
                next -> showHomes(translator, toolkit, data, player, next, back)
        );
    }

    public static void showWarps(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, int page) {
        showWarps(translator, toolkit, data, player, page, null);
    }

    public static void showWarps(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, int page, @Nullable Runnable back) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String warp : data.warpsData.keySet()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, warp, "Warp"),
                    view -> player.performCommand("zn toolkit warp " + warp)));
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_TOOLKIT_WARPS_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                TranslationKey.DIALOG_TOOLKIT_NO_WARPS,
                entries,
                page,
                back,
                TranslationKey.DIALOG_TOOLKIT_TELEPORTS,
                next -> showWarps(translator, toolkit, data, player, next, back)
        );
    }

    public static void showActions(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player) {
        showActions(translator, toolkit, data, player, null);
    }

    public static void showActions(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, @Nullable Runnable back) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_TOOLKIT_ACTIONS)
                .header(TranslationKey.DIALOG_TOOLKIT_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        if (can(toolkit, player, "heal")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_HEAL, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn toolkit heal")));
        }

        if (can(toolkit, player, "feed")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_FEED, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn toolkit feed")));
        }

        if (can(toolkit, player, "fly")) {
            screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_TOOLKIT_FLY, player.getAllowFlight(), view -> {
                player.performCommand("zn toolkit fly");
                showActions(translator, toolkit, data, player, back);
            }));
        }

        if (can(toolkit, player, "workbench")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_WORKBENCH, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit workbench")));
        }

        if (can(toolkit, player, "god")) {
            screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_TOOLKIT_GOD, data.godMode.getOrDefault(player.getUniqueId(), false), view -> {
                player.performCommand("zn toolkit god");
                showActions(translator, toolkit, data, player, back);
            }));
        }

        if (can(toolkit, player, "disposal")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_DISPOSAL, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit disposal")));
        }

        if (can(toolkit, player, "hat")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_HAT, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit hat")));
        }
        if (can(toolkit, player, "enderchest")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_ENDERCHEST, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit enderchest")));
        }

        screen.back(back, TranslationKey.DIALOG_TOOLKIT_TITLE);
        screen.open(player);
    }

    public static void showKits(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, int page) {
        showKits(translator, toolkit, data, player, page, null);
    }

    public static void showKits(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, int page, @Nullable Runnable back) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String kit : data.kits.keySet()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, kit, "Kit"),
                    view -> player.performCommand("zn toolkit kit " + kit)));
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_TOOLKIT_KITS_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                TranslationKey.DIALOG_TOOLKIT_NO_KITS,
                entries,
                page,
                back,
                TranslationKey.DIALOG_TOOLKIT_TITLE,
                next -> showKits(translator, toolkit, data, player, next, back)
        );
    }

    public static void showServer(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player) {
        showServer(translator, toolkit, data, player, null);
    }

    public static void showServer(Translator translator, ToolkitSubcommand toolkit, ToolkitData data, Player player, @Nullable Runnable back) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_TOOLKIT_SERVER)
                .header(TranslationKey.DIALOG_TOOLKIT_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        if (can(toolkit, player, "time")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_TIME_DAY, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit time day")));

            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_TIME_NIGHT, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit time night")));
        }

        if (can(toolkit, player, "weather")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_WEATHER_CLEAR, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit weather clear")));

            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_WEATHER_RAIN, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn toolkit weather rain")));
        }

        if (can(toolkit, player, "gamemode")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_GAMEMODE_TITLE, DialogPalette.SOFT_BLUE, "Survival"),
                    view -> player.performCommand("zn toolkit gamemode survival")));

            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_GAMEMODE_TITLE, DialogPalette.SOFT_BLUE, "Creative"),
                    view -> player.performCommand("zn toolkit gamemode creative")));
        }

        if (can(toolkit, player, "vanish")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TOOLKIT_VANISH, DialogPalette.PASTEL_CORAL, "Toggle"),
                    view -> player.performCommand("zn toolkit vanish")));
        }

        screen.back(back, TranslationKey.DIALOG_TOOLKIT_TITLE);
        screen.open(player);
    }
}
