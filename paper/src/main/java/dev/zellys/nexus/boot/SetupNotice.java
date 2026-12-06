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
package dev.zellys.nexus.boot;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.setup.SetupState;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.audience.Audience;

public final class SetupNotice {
    private static final String RULE = "-".repeat(48);
    private static final String RECOMMENDED_COMMAND = "/zn recommended all";
    private static final String MODULES_COMMAND = "/zn modules";
    private static final String DOCS_URL = "https://zaynr-ecosystem.github.io/ftc/";
    private static volatile boolean pending;
    private static volatile int disabledModules;

    private SetupNotice() {
    }

    public static void refresh(ZellysNexus plugin) {
        List<String> disabled = RecommendedService.disabledModulesAll(plugin);
        disabledModules = disabled.size();
        SetupState state = SetupState.load(plugin);
        if (!state.exists()) {
            // A server that had no first-start marker was running before the guide existed: nothing to show.
            state.markCompleted();
        }
        pending = RecommendedService.setupPending(plugin);
    }

    /** An admin has looked at the modules (/zn modules or its screen): the first-start guide is done. */
    public static void markSeen(ZellysNexus plugin) {
        SetupState.load(plugin).markCompleted();
        refresh(plugin);
    }

    public static boolean pending() {
        return pending;
    }

    public static int disabledModules() {
        return disabledModules;
    }

    private static boolean isGuardPresent(ZellysNexus plugin) {
        if (plugin == null) {
            return org.bukkit.Bukkit.getPluginManager().getPlugin("ZellysGuard") != null;
        }
        return plugin.getServer().getPluginManager().getPlugin("ZellysGuard") != null;
    }

    public static void printBanner(ZellysNexus plugin) {
        if (!pending) {
            return;
        }
        SetupState state = SetupState.load(plugin);
        if (state.consoleBannerShown()) {
            return;
        }
        state.markConsoleBannerShown();
        // Console sender renders Adventure colours terminal-aware (same route as BlockProt Reloaded's banner).
        sendGuide(plugin.getServer().getConsoleSender(), plugin.translator(), plugin);
    }

    public static void sendGuide(Audience player, Translator translator) {
        sendGuide(player, translator, null);
    }

    public static void sendGuide(Audience player, Translator translator, ZellysNexus plugin) {
        player.sendMessage(rule());
        if (isGuardPresent(plugin)) {
            player.sendMessage(Component.text("   " + translator.get(TranslationKey.SETUP_GUIDE_TITLE_ECOSYSTEM),
                    TextColor.color(DialogPalette.PASTEL_GOLD), TextDecoration.BOLD));
            player.sendMessage(step(translator, 1, TranslationKey.SETUP_GUIDE_STEP_1_ECOSYSTEM, NexusConfig.MODULE_IDS.size()));
            player.sendMessage(step(translator, 2, TranslationKey.SETUP_GUIDE_STEP_2_ECOSYSTEM));
            player.sendMessage(Component.empty()
                    .append(number(3))
                    .append(Component.text(translator.get(TranslationKey.SETUP_GUIDE_STEP_3), TextColor.color(DialogPalette.TEXT_WHITE)))
                    .append(Component.space())
                    .append(Component.text(RECOMMENDED_COMMAND, TextColor.color(DialogPalette.PASTEL_MINT))
                            .clickEvent(ClickEvent.runCommand(RECOMMENDED_COMMAND))
                            .hoverEvent(HoverEvent.showText(Component.text(
                                    translator.get(TranslationKey.SETUP_GUIDE_CLICK), TextColor.color(DialogPalette.HINT_GRAY)))))
                    .append(Component.text(" & ", TextColor.color(DialogPalette.TEXT_WHITE)))
                    .append(Component.text("/zg recommended all", TextColor.color(DialogPalette.PASTEL_MINT))
                            .clickEvent(ClickEvent.runCommand("/zg recommended all"))
                            .hoverEvent(HoverEvent.showText(Component.text(
                                    translator.get(TranslationKey.SETUP_GUIDE_CLICK), TextColor.color(DialogPalette.HINT_GRAY))))));
            player.sendMessage(linkStep(translator, 4, TranslationKey.SETUP_GUIDE_STEP_4, DOCS_URL));
        } else {
            player.sendMessage(Component.text("   " + translator.get(TranslationKey.SETUP_GUIDE_TITLE),
                    TextColor.color(DialogPalette.PASTEL_GOLD), TextDecoration.BOLD));
            player.sendMessage(step(translator, 1, TranslationKey.SETUP_GUIDE_STEP_1, NexusConfig.MODULE_IDS.size()));
            player.sendMessage(step(translator, 2, TranslationKey.SETUP_GUIDE_STEP_2));
            player.sendMessage(commandStep(translator, 3, TranslationKey.SETUP_GUIDE_STEP_MODULES, MODULES_COMMAND));
            player.sendMessage(linkStep(translator, 4, TranslationKey.SETUP_GUIDE_STEP_4, DOCS_URL));
        }
        player.sendMessage(rule());
    }

    private static Component rule() {
        return Component.text(RULE, TextColor.color(DialogPalette.HINT_GRAY));
    }

    private static Component step(Translator translator, int number, TranslationKey key, Object... args) {
        return Component.empty()
                .append(number(number))
                .append(Component.text(translator.get(key, args), TextColor.color(DialogPalette.TEXT_WHITE)));
    }

    private static Component commandStep(Translator translator, int number, TranslationKey key, String command) {
        return Component.empty()
                .append(number(number))
                .append(Component.text(translator.get(key), TextColor.color(DialogPalette.TEXT_WHITE)))
                .append(Component.space())
                .append(Component.text(command, TextColor.color(DialogPalette.PASTEL_MINT))
                        .clickEvent(ClickEvent.runCommand(command))
                        .hoverEvent(HoverEvent.showText(Component.text(
                                translator.get(TranslationKey.SETUP_GUIDE_CLICK), TextColor.color(DialogPalette.HINT_GRAY)))));
    }

    private static Component linkStep(Translator translator, int number, TranslationKey key, String url) {
        return Component.empty()
                .append(number(number))
                .append(Component.text(translator.get(key), TextColor.color(DialogPalette.TEXT_WHITE)))
                .append(Component.space())
                .append(Component.text(url, TextColor.color(DialogPalette.PASTEL_MINT))
                        .clickEvent(ClickEvent.openUrl(url))
                        .hoverEvent(HoverEvent.showText(Component.text(
                                translator.get(TranslationKey.SETUP_GUIDE_OPEN), TextColor.color(DialogPalette.HINT_GRAY)))));
    }

    private static Component number(int number) {
        return Component.text("   " + number + ". ", TextColor.color(DialogPalette.PASTEL_GOLD));
    }
}
