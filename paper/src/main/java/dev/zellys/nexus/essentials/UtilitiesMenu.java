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
package dev.zellys.nexus.essentials;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

final class UtilitiesMenu {
    private UtilitiesMenu() {
    }

    static void showMain(Translator translator, ZellysNexus plugin, EssentialsData data, Player player) {
        List<PaperDialogs.Button> buttons = List.of(
                new PaperDialogs.Button(
                        PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TELEPORTS, DialogPalette.SOFT_BLUE),
                        view -> showTeleports(translator, plugin, data, player)),
                new PaperDialogs.Button(
                        PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_ACTIONS, DialogPalette.SOFT_BLUE),
                        view -> showActions(translator, plugin, data, player)),
                new PaperDialogs.Button(
                        PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_KITS, DialogPalette.SOFT_BLUE),
                        view -> showKits(translator, plugin, data, player, 0)),
                new PaperDialogs.Button(
                        PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_SERVER, DialogPalette.SOFT_BLUE),
                        view -> showServer(translator, plugin, data, player)),
                PaperDialogs.Button.blank(),
                PaperDialogs.close(translator));

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_UTILS_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_UTILS_BODY)),
                List.of(),
                buttons,
                PaperDialogs.COLUMNS);
    }

    static void showTeleports(Translator translator, ZellysNexus plugin, EssentialsData data, Player player) {
        List<PaperDialogs.Button> buttons = new ArrayList<>();

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_SPAWN, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn utils spawn")));

        if (player.hasPermission("zn.essentials.admin")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_SET_SPAWN, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn utils setspawn")));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_HOMES_TITLE, DialogPalette.SOFT_BLUE),
                view -> showHomes(translator, plugin, data, player, 0)));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WARPS_TITLE, DialogPalette.SOFT_BLUE),
                view -> showWarps(translator, plugin, data, player, 0)));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TPR, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn utils tpr")));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_BACK, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn utils back")));

        while (buttons.size() % PaperDialogs.COLUMNS != 0) {
            buttons.add(PaperDialogs.Button.blank());
        }
        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                view -> showMain(translator, plugin, data, player)));
        buttons.add(PaperDialogs.close(translator));
        buttons.add(PaperDialogs.Button.blank());

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_UTILS_TELEPORTS),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_UTILS_BODY)),
                List.of(),
                buttons,
                PaperDialogs.COLUMNS);
    }

    static void showHomes(Translator translator, ZellysNexus plugin, EssentialsData data, Player player, int page) {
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
        int pages = PaperDialogs.pages(entries.size());
        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_UTILS_HOMES_TITLE),
                List.of(PaperDialogs.text(translator, entries.isEmpty() ? TranslationKey.DIALOG_UTILS_NO_HOMES : TranslationKey.DIALOG_PAGE, Math.min(page, pages - 1) + 1, pages)),
                List.of(),
                PaperDialogs.page(translator, entries, page,
                        new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                                view -> showTeleports(translator, plugin, data, player)),
                        next -> showHomes(translator, plugin, data, player, next)),
                PaperDialogs.COLUMNS);
    }

    static void showWarps(Translator translator, ZellysNexus plugin, EssentialsData data, Player player, int page) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String warp : data.warpsData.keySet()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, warp, "Warp"),
                    view -> player.performCommand("zn utils warp " + warp)));
        }
        int pages = PaperDialogs.pages(entries.size());
        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_UTILS_WARPS_TITLE),
                List.of(PaperDialogs.text(translator, entries.isEmpty() ? TranslationKey.DIALOG_UTILS_NO_WARPS : TranslationKey.DIALOG_PAGE, Math.min(page, pages - 1) + 1, pages)),
                List.of(),
                PaperDialogs.page(translator, entries, page,
                        new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                                view -> showTeleports(translator, plugin, data, player)),
                        next -> showWarps(translator, plugin, data, player, next)),
                PaperDialogs.COLUMNS);
    }

    static void showActions(Translator translator, ZellysNexus plugin, EssentialsData data, Player player) {
        List<PaperDialogs.Button> buttons = new ArrayList<>();

        if (player.hasPermission("zn.essentials.heal")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_HEAL, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn utils heal")));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.essentials.feed")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_FEED, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn utils feed")));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.essentials.fly")) {
            buttons.add(PaperDialogs.toggle(translator, TranslationKey.DIALOG_UTILS_FLY, player.getAllowFlight(), view -> {
                player.performCommand("zn utils fly");
                showActions(translator, plugin, data, player);
            }));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.essentials.workbench")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WORKBENCH, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils workbench")));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.essentials.anvil")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_ANVIL, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils anvil")));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.essentials.enderchest")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_ENDERCHEST, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils enderchest")));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        while (buttons.size() % PaperDialogs.COLUMNS != 0) {
            buttons.add(PaperDialogs.Button.blank());
        }
        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                view -> showMain(translator, plugin, data, player)));
        buttons.add(PaperDialogs.close(translator));
        buttons.add(PaperDialogs.Button.blank());

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_UTILS_ACTIONS),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_UTILS_BODY)),
                List.of(),
                buttons,
                PaperDialogs.COLUMNS);
    }

    static void showKits(Translator translator, ZellysNexus plugin, EssentialsData data, Player player, int page) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String kit : data.kits.keySet()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, kit, "Kit"),
                    view -> player.performCommand("zn utils kit " + kit)));
        }
        int pages = PaperDialogs.pages(entries.size());
        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_UTILS_KITS_TITLE),
                List.of(PaperDialogs.text(translator, entries.isEmpty() ? TranslationKey.DIALOG_UTILS_NO_KITS : TranslationKey.DIALOG_PAGE, Math.min(page, pages - 1) + 1, pages)),
                List.of(),
                PaperDialogs.page(translator, entries, page,
                        new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                                view -> showMain(translator, plugin, data, player)),
                        next -> showKits(translator, plugin, data, player, next)),
                PaperDialogs.COLUMNS);
    }

    static void showServer(Translator translator, ZellysNexus plugin, EssentialsData data, Player player) {
        List<PaperDialogs.Button> buttons = new ArrayList<>();

        if (player.hasPermission("zn.essentials.admin")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TIME_DAY, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils time day")));

            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_TIME_NIGHT, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils time night")));

            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WEATHER_CLEAR, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils weather sun")));

            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_WEATHER_RAIN, DialogPalette.SOFT_BLUE),
                    view -> player.performCommand("zn utils weather rain")));

            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_GAMEMODE_TITLE, DialogPalette.SOFT_BLUE, "Survival"),
                    view -> player.performCommand("zn utils gamemode survival")));

            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_GAMEMODE_TITLE, DialogPalette.SOFT_BLUE, "Creative"),
                    view -> player.performCommand("zn utils gamemode creative")));

            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_UTILS_VANISH, DialogPalette.PASTEL_CORAL, "Toggle"),
                    view -> player.performCommand("zn utils vanish")));
        }

        while (buttons.size() % PaperDialogs.COLUMNS != 0) {
            buttons.add(PaperDialogs.Button.blank());
        }
        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                view -> showMain(translator, plugin, data, player)));
        buttons.add(PaperDialogs.close(translator));
        buttons.add(PaperDialogs.Button.blank());

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_UTILS_SERVER),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_UTILS_BODY)),
                List.of(),
                buttons,
                PaperDialogs.COLUMNS);
    }
}
