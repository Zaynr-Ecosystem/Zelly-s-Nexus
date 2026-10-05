/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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

public final class UtilitiesMenu {
    private UtilitiesMenu() {
    }

    private static boolean can(ToolkitSubcommand utils, Player player, String action) {
        DomainCommands domain = utils.domainOf(action);
        return domain != null && domain.hasPermission(player, action);
    }

    public static void showMain(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player) {
        showMain(translator, utils, data, player, null);
    }

    public static void showMain(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, @Nullable Runnable back) {
        Runnable self = () -> showMain(translator, utils, data, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_UTILS_TITLE)
                .header(TranslationKey.DIALOG_UTILS_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TELEPORTS, DialogPalette.SOFT_BLUE),
                view -> showTeleports(translator, utils, data, player, self)));

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_ACTIONS, DialogPalette.SOFT_BLUE),
                view -> showActions(translator, utils, data, player, self)));

        if (can(utils, player, "kit")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_KITS, DialogPalette.SOFT_BLUE),
                    view -> showKits(translator, utils, data, player, 0, self)));
        }

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_SERVER, DialogPalette.SOFT_BLUE),
                view -> showServer(translator, utils, data, player, self)));

        screen.back(back);
        screen.open(player);
    }

    public static void showTeleports(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player) {
        showTeleports(translator, utils, data, player, null);
    }

    public static void showTeleports(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, @Nullable Runnable back) {
        Runnable self = () -> showTeleports(translator, utils, data, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_UTILS_TELEPORTS)
                .header(TranslationKey.DIALOG_UTILS_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        if (can(utils, player, "spawn")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_SPAWN, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils spawn")));
        }

        if (can(utils, player, "setspawn")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_SET_SPAWN, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn utils setspawn")));
        }

        if (can(utils, player, "home")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_HOMES_TITLE, DialogPalette.SOFT_BLUE),
                    view -> showHomes(translator, utils, data, player, 0, self)));
        }

        if (can(utils, player, "warp")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WARPS_TITLE, DialogPalette.SOFT_BLUE),
                    view -> showWarps(translator, utils, data, player, 0, self)));
        }

        if (can(utils, player, "tpr")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TPR, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils tpr")));
        }

        if (can(utils, player, "back")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_BACK, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils back")));
        }

        screen.back(back, TranslationKey.DIALOG_UTILS_TITLE);
        screen.open(player);
    }

    public static void showHomes(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, int page) {
        showHomes(translator, utils, data, player, page, null);
    }

    public static void showHomes(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, int page, @Nullable Runnable back) {
        Object raw = data.homesData.get(player.getUniqueId().toString());
        List<PaperDialogs.Button> entries = new ArrayList<>();
        if (raw instanceof Map<?, ?> userHomes) {
            for (Object key : userHomes.keySet()) {
                String name = String.valueOf(key);
                entries.add(new PaperDialogs.Button(
                        PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, name, "Home"),
                        view -> player.performCommand("zn utils home " + name)));
            }
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_UTILS_HOMES_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                TranslationKey.DIALOG_UTILS_NO_HOMES,
                entries,
                page,
                back,
                TranslationKey.DIALOG_UTILS_TELEPORTS,
                next -> showHomes(translator, utils, data, player, next, back)
        );
    }

    public static void showWarps(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, int page) {
        showWarps(translator, utils, data, player, page, null);
    }

    public static void showWarps(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, int page, @Nullable Runnable back) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String warp : data.warpsData.keySet()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, warp, "Warp"),
                    view -> player.performCommand("zn utils warp " + warp)));
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_UTILS_WARPS_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                TranslationKey.DIALOG_UTILS_NO_WARPS,
                entries,
                page,
                back,
                TranslationKey.DIALOG_UTILS_TELEPORTS,
                next -> showWarps(translator, utils, data, player, next, back)
        );
    }

    public static void showActions(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player) {
        showActions(translator, utils, data, player, null);
    }

    public static void showActions(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, @Nullable Runnable back) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_UTILS_ACTIONS)
                .header(TranslationKey.DIALOG_UTILS_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        if (can(utils, player, "heal")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_HEAL, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn utils heal")));
        }

        if (can(utils, player, "feed")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_FEED, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn utils feed")));
        }

        if (can(utils, player, "fly")) {
            screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_UTILS_FLY, player.getAllowFlight(), view -> {
                player.performCommand("zn utils fly");
                showActions(translator, utils, data, player, back);
            }));
        }

        if (can(utils, player, "workbench")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WORKBENCH, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils workbench")));
        }

        if (can(utils, player, "god")) {
            screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_UTILS_GOD, data.godMode.getOrDefault(player.getUniqueId(), false), view -> {
                player.performCommand("zn utils god");
                showActions(translator, utils, data, player, back);
            }));
        }

        if (can(utils, player, "disposal")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_DISPOSAL, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils disposal")));
        }

        if (can(utils, player, "hat")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_HAT, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils hat")));
        }
        if (can(utils, player, "enderchest")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_ENDERCHEST, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils enderchest")));
        }

        screen.back(back, TranslationKey.DIALOG_UTILS_TITLE);
        screen.open(player);
    }

    public static void showKits(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, int page) {
        showKits(translator, utils, data, player, page, null);
    }

    public static void showKits(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, int page, @Nullable Runnable back) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String kit : data.kits.keySet()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, kit, "Kit"),
                    view -> player.performCommand("zn utils kit " + kit)));
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_UTILS_KITS_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                TranslationKey.DIALOG_UTILS_NO_KITS,
                entries,
                page,
                back,
                TranslationKey.DIALOG_UTILS_TITLE,
                next -> showKits(translator, utils, data, player, next, back)
        );
    }

    public static void showServer(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player) {
        showServer(translator, utils, data, player, null);
    }

    public static void showServer(Translator translator, ToolkitSubcommand utils, ToolkitData data, Player player, @Nullable Runnable back) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_UTILS_SERVER)
                .header(TranslationKey.DIALOG_UTILS_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        if (can(utils, player, "time")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TIME_DAY, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils time day")));

            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TIME_NIGHT, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils time night")));
        }

        if (can(utils, player, "weather")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WEATHER_CLEAR, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils weather clear")));

            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WEATHER_RAIN, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils weather rain")));
        }

        if (can(utils, player, "gamemode")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_GAMEMODE_TITLE, DialogPalette.SOFT_BLUE, "Survival"),
                    view -> player.performCommand("zn utils gamemode survival")));

            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_GAMEMODE_TITLE, DialogPalette.SOFT_BLUE, "Creative"),
                    view -> player.performCommand("zn utils gamemode creative")));
        }

        if (can(utils, player, "vanish")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_VANISH, DialogPalette.PASTEL_CORAL, "Toggle"),
                    view -> player.performCommand("zn utils vanish")));
        }

        screen.back(back, TranslationKey.DIALOG_UTILS_TITLE);
        screen.open(player);
    }
}
