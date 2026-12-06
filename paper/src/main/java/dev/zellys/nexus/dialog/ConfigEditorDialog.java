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

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.menu.MenuModules;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.text.Messages;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import java.util.function.IntFunction;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.HashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ConfigEditorDialog {
    private ConfigEditorDialog() {
    }

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int COLUMNS = 2;
    private static final int SEARCH_WIDTH = 300;
    private static final int QUERY_LENGTH = 64;
    private static final int SLIDER_LIMIT = 1000;
    /** The slider reaches this many times the current or default value, so a 300 s option can still be raised to 3000. */
    private static final int SLIDER_HEADROOM = 10;
    /** Settings that accept only these values: the form offers them as a choice. */
    static final Map<String, List<String>> CHOICES = Map.of(
        "core.language", List.of("en", "es"),
        "core.guide.mode", List.of("chat", "dialog", "book"),
        "chat.channels.default-channel", List.of("local", "global"),
        "auth.premium.name-protection", List.of("password", "kick"),
        "core.console_control", List.of("full", "toggles", "off"));

    private static int pageSize(ZellysNexus plugin) {
        return Math.max(2, Math.min(48, DialogWidth.setting(plugin, "dialog.page_size", DEFAULT_PAGE_SIZE)));
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE, 0);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable DialogOrigin backOrigin) {
        show(plugin, player, backOrigin, 0);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable DialogOrigin backOrigin, int page) {
        if (!requireAdmin(plugin, player)) {
            return;
        }
        DialogNavigation.forget(player);
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }
        DialogOrigin safeOrigin = backOrigin != null ? backOrigin : DialogOrigin.NONE;

        Translator t = plugin.translator();
        Component title = Component.text(
            NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG)) + " \u00b7 Nexus",
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        boolean anyDisabled = false;
        for (String mod : NexusConfig.MODULE_IDS) {
            File modFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), mod);
            boolean enabled = modFile.exists()
                ? YamlConfiguration.loadConfiguration(modFile).getBoolean("enabled", false)
                : MenuModules.enabled(plugin, mod);
            if (!enabled) {
                anyDisabled = true;
            }
        }
        final boolean allEnabled = !anyDisabled;

        // Search, global settings, apply recommended and enable all; Recent when there is something to show.
        int perPage = DialogChrome.fullRows(pageSize(plugin), ConfigSearch.recent(player.getUniqueId()).isEmpty() ? 4 : 5);
        int totalPages = Math.max(1, (int) Math.ceil(NexusConfig.MODULE_IDS.size() / (double) perPage));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int from = safePage * perPage;
        int to = Math.min(from + perPage, NexusConfig.MODULE_IDS.size());
        List<String> pageModules = NexusConfig.MODULE_IDS.subList(from, to);

        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG_TIP)), NexusDialogStyles.SOFT_GRAY)));
        if (totalPages > 1) {
            body.add(DialogBodyEntry.text(Component.text(
                String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), (safePage + 1), totalPages),
                NexusDialogStyles.DARK_GRAY
            )));
        }

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "cat_core",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_GLOBAL_SETTINGS)), NexusDialogStyles.PASTEL_GOLD),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_GLOBAL_SETTINGS_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                DialogNavigation.cameFrom(p, "module:core", () -> show(plugin, p, safeOrigin, safePage));
                showModule(plugin, p, "core", safeOrigin);
            }
        ));

        actions.add(new DialogButton(
            "apply_recommended",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_APPLY_RECOMMENDED)), NexusDialogStyles.PASTEL_MINT),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_APPLY_RECOMMENDED_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                if (!requireAdmin(plugin, p)) {
                    return;
                }
                confirmBulk(plugin, p, NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_APPLY_RECOMMENDED)), () -> {
                    RecommendedService.apply(plugin, "all", true);
                    Messages.send(p, t, TranslationKey.CMD_RECOMMENDED_APPLIED, dev.zellys.nexus.command.RecommendedCommand.targetName(t, "all"));
                    plugin.reloadConfiguration();
                    show(plugin, p, safeOrigin, safePage);
                }, () -> show(plugin, p, safeOrigin, safePage));
            }
        ));

        boolean cb = plugin.config() != null && plugin.config().colorblindDefault();
        String toggleLabel = allEnabled
            ? NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_DISABLE))
            : NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_ENABLE));
        actions.add(new DialogButton(
            "toggle_all",
            Component.text(toggleLabel, allEnabled ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.PASTEL_MINT),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                if (!requireAdmin(plugin, p)) {
                    return;
                }
                if (!allEnabled) {
                    SetupDialog.showEnableAll(plugin, p, () -> show(plugin, p, safeOrigin, safePage));
                    return;
                }
                confirmBulk(plugin, p, toggleLabel, () -> {
                    boolean targetState = false;
                    for (String m : NexusConfig.MODULE_IDS) {
                        File modFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), m);
                        if (modFile.exists()) {
                            try {
                                YamlConfiguration cfg = YamlConfiguration.loadConfiguration(modFile);
                                cfg.set("enabled", targetState);
                                cfg.save(modFile);
                            } catch (IOException e) { ConsoleLog.warning(plugin, TranslationKey.CONSOLE_CONFIG_SAVE_FAILED, modFile.getName(), e.getMessage()); }
                        }
                    }
                        plugin.reloadConfiguration();
                    show(plugin, p, safeOrigin, safePage);
                }, () -> show(plugin, p, safeOrigin, safePage));
            }
        ));

        for (String module : pageModules) {
            File modFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), module);
            boolean enabled = modFile.exists()
                ? YamlConfiguration.loadConfiguration(modFile).getBoolean("enabled", false)
                : MenuModules.enabled(plugin, module);
            final String m = module;
            String friendlyName = t.getModuleTitle(module);
            String tipText = t.getModuleDescription(module);
            if (tipText.isBlank()) {
                tipText = t.get(TranslationKey.DIALOG_CLICK_TO_OPEN);
            }
            actions.add(new DialogButton(
                "mod_" + module,
                NexusDialogStyles.toggleButtonLabel(friendlyName, enabled, cb),
                Component.text(tipText, NexusDialogStyles.DARK_GRAY),
                p -> {
                    DialogNavigation.cameFrom(p, "module:" + m, () -> show(plugin, p, safeOrigin, safePage));
                    showModule(plugin, p, m, safeOrigin);
                }
            ));
        }

        if (totalPages > 1) {
            if (safePage > 0) {
                actions.add(new DialogButton(
                    "prev",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PREVIOUS)), NexusDialogStyles.SOFT_GRAY),
                    Component.text(String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), safePage, totalPages), NexusDialogStyles.DARK_GRAY),
                    p -> show(plugin, p, safeOrigin, safePage - 1)
                ));
            } else {
                actions.add(new DialogButton(
                    "prev_disabled",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PREVIOUS)), NexusDialogStyles.DARK_GRAY),
                    Component.empty(),
                    p -> {}
                ));
            }

            if (safePage < totalPages - 1) {
                actions.add(new DialogButton(
                    "next",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_NEXT)), NexusDialogStyles.SOFT_GRAY),
                    Component.text(String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), safePage + 2, totalPages), NexusDialogStyles.DARK_GRAY),
                    p -> show(plugin, p, safeOrigin, safePage + 1)
                ));
            } else {
                actions.add(new DialogButton(
                    "next_disabled",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_NEXT)), NexusDialogStyles.DARK_GRAY),
                    Component.empty(),
                    p -> {}
                ));
            }
        }

        DialogButton exit = DialogNavigation.backButton(plugin, safeOrigin, p -> {
            if (safeOrigin == DialogOrigin.ADMIN_MENU) {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            } else if (safeOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });
        if (safePage > 0) {
            // Past the first page, Back returns to the previous page.
            exit = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> show(plugin, p, safeOrigin, safePage - 1));
        }

        if (!ConfigSearch.recent(player.getUniqueId()).isEmpty()) {
            actions.add(0, new DialogButton(
                "config_recent",
                Component.text(t.get(TranslationKey.DIALOG_SEARCH_RECENT), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.DIALOG_SEARCH_RECENT_TIP), NexusDialogStyles.DARK_GRAY),
                p -> showSearch(plugin, p, "", 0, safeOrigin)
            ));
        }

        showSearchBox(plugin, player, bridge, title, body, "", actions, exit, safeOrigin);
        refreshWhenChanged(player, () -> show(plugin, player, safeOrigin, safePage));
    }

    /** An open mod screen redraws itself when settings change elsewhere; vanilla cannot tell whether it is open. */
    private static void refreshWhenChanged(Player player, Runnable redraw) {
        dev.zellys.nexus.dialog.impl.ClientModDialogBridge.liveRefresh(player.getUniqueId(), redraw);
    }

    private static void showSearchBox(ZellysNexus plugin, Player player, DialogBridge bridge, Component title,
            List<DialogBodyEntry> body, String query, List<DialogButton> actions, DialogButton exit, DialogOrigin origin) {
        Translator t = plugin.translator();
        DialogTextField field = new DialogTextField("config_search",
            Component.text(t.get(TranslationKey.DIALOG_SEARCH_FIELD), NamedTextColor.WHITE), query, QUERY_LENGTH,
            SEARCH_WIDTH, t.get(TranslationKey.DIALOG_SEARCH_BUTTON));
        Map<String, YamlConfiguration> loaded = new HashMap<>();
        List<LiveResult> live = new ArrayList<>();
        if (DialogBridgeFactory.unwrap(bridge) instanceof dev.zellys.nexus.dialog.impl.ClientModDialogBridge) {
            for (ConfigSearch.Option option : options(plugin, loaded)) {
                live.add(new LiveResult(resultButton(plugin, loaded, option, () -> showSearch(plugin, player, "", 0, origin)),
                    ConfigSearch.haystack(option)));
            }
        }
        bridge.showLiveSearch(player, title, body, field, actions, live,
            new LiveSearchOptions(minChars(plugin), searchPageSize(plugin), t.get(TranslationKey.DIALOG_SEARCH_EMPTY)),
            exit, COLUMNS, typed -> showSearch(plugin, player, typed, 0, origin));
    }

    private static int minChars(ZellysNexus plugin) {
        return Math.max(1, DialogWidth.setting(plugin, "config_search.min_chars", 2));
    }

    private static int searchPageSize(ZellysNexus plugin) {
        return Math.max(2, Math.min(48, DialogWidth.setting(plugin, "config_search.page_size", DEFAULT_PAGE_SIZE)));
    }

    /** Every editable setting of config.yml and the module files, in menu order. */
    public static @NotNull List<ConfigSearch.Option> options(@NotNull ZellysNexus plugin, @NotNull Map<String, YamlConfiguration> loaded) {
        List<ConfigSearch.Option> all = new ArrayList<>();
        List<String> modules = new ArrayList<>();
        modules.add("core");
        modules.addAll(NexusConfig.MODULE_IDS);
        for (String module : modules) {
            YamlConfiguration yaml = loaded.computeIfAbsent(module, m -> load(plugin, m));
            for (String key : editableKeys(yaml)) {
                all.add(new ConfigSearch.Option(module, key));
            }
            if (!"core".equals(module)) {
                all.add(new ConfigSearch.Option(module, "enabled"));
            }
        }
        return all;
    }

    /** Console form of {@code /zn config search}: "module.key" and its current value. */
    public static @NotNull List<Map.Entry<String, String>> searchValues(@NotNull ZellysNexus plugin, @NotNull String query) {
        Map<String, YamlConfiguration> loaded = new HashMap<>();
        return ConfigSearch.filter(options(plugin, loaded), query).stream()
            .map(o -> Map.entry(o.id(), String.valueOf(loaded.get(o.module()).get(o.key()))))
            .toList();
    }

    public static void showSearch(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull String query, int page,
            @Nullable DialogOrigin backOrigin) {
        if (!requireAdmin(plugin, player)) {
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        DialogOrigin origin = backOrigin != null ? backOrigin : DialogOrigin.NONE;
        Translator t = plugin.translator();
        String typed = query.trim();
        Map<String, YamlConfiguration> loaded = new HashMap<>();
        List<ConfigSearch.Option> all = options(plugin, loaded);
        List<ConfigSearch.Option> found;
        List<DialogBodyEntry> body = new ArrayList<>();
        if (typed.isEmpty()) {
            found = ConfigSearch.recent(player.getUniqueId()).stream().filter(all::contains).toList();
            body.add(line(t.get(found.isEmpty() ? TranslationKey.DIALOG_SEARCH_NO_RECENT : TranslationKey.DIALOG_SEARCH_RECENT)));
            body.add(line(t.get(TranslationKey.DIALOG_SEARCH_HINT)));
        } else if (typed.length() < minChars(plugin)) {
            found = List.of();
            body.add(line(t.get(TranslationKey.DIALOG_SEARCH_SHORT, minChars(plugin))));
        } else {
            found = ConfigSearch.filter(all, typed);
            body.add(line(found.isEmpty() ? t.get(TranslationKey.DIALOG_SEARCH_EMPTY)
                : t.get(TranslationKey.DIALOG_SEARCH_COUNT, found.size(), typed)));
        }
        int perPage = DialogChrome.fullRows(searchPageSize(plugin), 1);
        int totalPages = Math.max(1, (found.size() + perPage - 1) / perPage);
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        if (totalPages > 1) {
            body.add(line(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE, safePage + 1, totalPages))));
        }
        List<DialogButton> actions = new ArrayList<>();
        Runnable again = () -> showSearch(plugin, player, typed, safePage, origin);
        for (ConfigSearch.Option option : found.subList(safePage * perPage, Math.min(found.size(), (safePage + 1) * perPage))) {
            actions.add(resultButton(plugin, loaded, option, again));
        }
        if (totalPages > 1) {
            addPaging(t, actions, safePage, totalPages, target -> p -> showSearch(plugin, p, typed, target, origin));
        }
        Component title = Component.text(t.get(TranslationKey.DIALOG_SEARCH_TITLE), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
        DialogButton exit = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> show(plugin, p, origin));
        if (safePage > 0) {
            // Past the first page, Back returns to the previous page.
            exit = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> showSearch(plugin, p, typed, safePage - 1, origin));
        }
        showSearchBox(plugin, player, bridge, title, body, typed, actions, exit, origin);
        refreshWhenChanged(player, again);
    }

    private static DialogBodyEntry line(String text) {
        return DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(text), NexusDialogStyles.SOFT_GRAY));
    }

    private static void addPaging(Translator t, List<DialogButton> actions, int page, int totalPages,
            IntFunction<DialogButton.DialogClickHandler> open) {
        actions.add(pageButton(t, "prev", TranslationKey.DIALOG_PREVIOUS, page - 1, totalPages, page > 0, open));
        actions.add(pageButton(t, "next", TranslationKey.DIALOG_NEXT, page + 1, totalPages, page < totalPages - 1, open));
    }

    private static DialogButton pageButton(Translator t, String id, TranslationKey label, int target, int totalPages,
            boolean available, IntFunction<DialogButton.DialogClickHandler> open) {
        Component text = Component.text(NexusDialogStyles.stripColor(t.get(label)),
            available ? NexusDialogStyles.SOFT_GRAY : NexusDialogStyles.DARK_GRAY);
        if (!available) {
            return new DialogButton(id + "_disabled", text, Component.empty(), p -> {});
        }
        return new DialogButton(id, text,
            Component.text(String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), target + 1, totalPages),
                NexusDialogStyles.DARK_GRAY),
            open.apply(target));
    }

    private static DialogButton resultButton(ZellysNexus plugin, Map<String, YamlConfiguration> loaded,
            ConfigSearch.Option option, Runnable again) {
        Translator t = plugin.translator();
        String module = "core".equals(option.module())
            ? t.get(TranslationKey.DIALOG_GLOBAL_SETTINGS) : t.getModuleTitle(option.module());
        String title = "enabled".equals(option.key()) ? NexusDialogStyles.stripColor(module) : leafTitle(t.getConfigTitle(option.key()));
        return optionButton(plugin, option.module(), loaded.get(option.module()), option.key(), title,
            NexusDialogStyles.stripColor(module), again);
    }

    private static void confirmBulk(ZellysNexus plugin, Player player, String what, Runnable run, Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        bridge.showConfirmation(player,
            Component.text(what, NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
            List.of(Component.text(t.get(TranslationKey.DIALOG_CONFIRM_BULK, what), NexusDialogStyles.SOFT_GRAY)),
            new DialogButton("confirm_yes", Component.text(t.get(TranslationKey.DIALOG_CONFIRM_YES), NexusDialogStyles.PASTEL_MINT), null, p -> run.run()),
            new DialogButton("confirm_no", Component.text(t.get(TranslationKey.DIALOG_CONFIRM_NO), NexusDialogStyles.SOFT_GRAY), null, p -> back.run()));
    }

    public static void showModule(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull String module, @Nullable DialogOrigin backOrigin) {
        showModule(plugin, player, module, backOrigin, 0);
    }

    public static void showModule(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull String module, @Nullable DialogOrigin backOrigin, int page) {
        if (!requireAdmin(plugin, player)) {
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }
        DialogOrigin safeOrigin = backOrigin != null ? backOrigin : DialogOrigin.NONE;

        Translator t = plugin.translator();
        String moduleTitle = "core".equalsIgnoreCase(module)
            ? NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_GLOBAL_SETTINGS))
            : NexusDialogStyles.stripColor(t.getModuleTitle(module));
        Component title = Component.text(
            moduleTitle + " \u00b7 Nexus",
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        File file = ensureFile(plugin, path(module));
        YamlConfiguration yaml = load(plugin, module);
        List<String> validKeys = editableKeys(yaml);

        boolean core = "core".equalsIgnoreCase(module);
        int bulk = (core ? 0 : 3) + (validKeys.stream().anyMatch(yaml::isBoolean) ? 1 : 0);
        List<Boolean> inForm = validKeys.stream().map(key -> formField(plugin, module, yaml, key, "") != null).toList();
        List<ModulePage> pages = modulePages(inForm, pageSize(plugin), bulk);
        int totalPages = pages.size();
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        ModulePage shown = pages.get(safePage);
        List<String> pageKeys = validKeys.subList(shown.from(), shown.to());
        Runnable again = () -> showModule(plugin, player, module, safeOrigin, safePage);

        List<DialogBodyEntry> body = new ArrayList<>();
        String moduleDesc = "core".equalsIgnoreCase(module)
            ? NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_GLOBAL_SETTINGS_TIP))
            : NexusDialogStyles.stripColor(t.getModuleDescription(module));
        if (moduleDesc.isBlank()) {
            moduleDesc = moduleTitle;
        }
        body.add(DialogBodyEntry.text(Component.text(moduleDesc, NexusDialogStyles.SOFT_GRAY)));
        if (totalPages > 1) {
            body.add(DialogBodyEntry.text(Component.text(
                String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), (safePage + 1), totalPages),
                NexusDialogStyles.DARK_GRAY
            )));
        }

        List<DialogButton> actions = new ArrayList<>();

        boolean cb = plugin.config() != null && plugin.config().colorblindDefault();
        actions.add(sectionLabel(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_SECTION_ACTIONS)), "actions"));
        if (!"core".equalsIgnoreCase(module)) {
            boolean isEnabled = yaml.getBoolean("enabled", false);
            actions.add(new DialogButton(
                "toggle_module_enabled",
                NexusDialogStyles.toggleButtonLabel(moduleTitle, isEnabled, cb),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_TOGGLE)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (!requireAdmin(plugin, p)) {
                        return;
                    }
                    apply(plugin, p, module, Map.of("enabled", !isEnabled));
                    showModule(plugin, p, module, safeOrigin, safePage);
                }
            ));

            actions.add(new DialogButton(
                "module_help",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_MODULE_HELP)), NexusDialogStyles.PASTEL_BLUE),
                Component.text(moduleDesc, NexusDialogStyles.DARK_GRAY),
                p -> showModuleHelp(plugin, p, module, () -> showModule(plugin, p, module, safeOrigin, safePage))
            ));
        }

        List<String> moduleBools = new ArrayList<>();
        boolean anyModuleBoolDisabled = false;
        for (String k : validKeys) {
            if (yaml.isBoolean(k)) {
                moduleBools.add(k);
                if (!yaml.getBoolean(k)) {
                    anyModuleBoolDisabled = true;
                }
            }
        }
        final boolean allModuleBoolsEnabled = !anyModuleBoolDisabled;
        if (!moduleBools.isEmpty()) {
            String toggleText = allModuleBoolsEnabled
                ? NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_DISABLE))
                : NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_ENABLE));
            actions.add(new DialogButton(
                "toggle_module_bools",
                Component.text(toggleText, allModuleBoolsEnabled ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.PASTEL_MINT),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (!requireAdmin(plugin, p)) {
                        return;
                    }
                    boolean target = !allModuleBoolsEnabled;
                    confirmBulk(plugin, p, toggleText, () -> {
                        Map<String, Object> changes = new LinkedHashMap<>();
                        for (String k : moduleBools) {
                            changes.put(k, target);
                        }
                        apply(plugin, p, module, changes);
                        showModule(plugin, p, module, safeOrigin, safePage);
                    }, () -> showModule(plugin, p, module, safeOrigin, safePage));
                }
            ));
        }

        actions.add(sectionLabel(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_SECTION_OPTIONS)), "options"));
        for (String key : pageKeys) {
            actions.add(optionButton(plugin, module, yaml, key, leafTitle(t.getConfigTitle(key)), null, again));
        }

        if (shown.form()) {
            List<String> formKeys = pageKeys.stream()
                .filter(key -> formField(plugin, module, yaml, key, "") != null).toList();
            actions.add(new DialogButton(
                "form_edit",
                Component.text(t.get(TranslationKey.DIALOG_FORM_EDIT), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.DIALOG_FORM_EDIT_TIP), NexusDialogStyles.DARK_GRAY),
                p -> showForm(plugin, p, module, formKeys, title, again)
            ));
        }

        if (totalPages > 1) {
            if (safePage > 0) {
                actions.add(new DialogButton(
                    "prev",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PREVIOUS)), NexusDialogStyles.SOFT_GRAY),
                    Component.text(String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), safePage, totalPages), NexusDialogStyles.DARK_GRAY),
                    p -> showModule(plugin, p, module, safeOrigin, safePage - 1)
                ));
            } else {
                actions.add(new DialogButton(
                    "prev_disabled",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PREVIOUS)), NexusDialogStyles.DARK_GRAY),
                    Component.empty(),
                    p -> {}
                ));
            }

            if (safePage < totalPages - 1) {
                actions.add(new DialogButton(
                    "next",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_NEXT)), NexusDialogStyles.SOFT_GRAY),
                    Component.text(String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), safePage + 2, totalPages), NexusDialogStyles.DARK_GRAY),
                    p -> showModule(plugin, p, module, safeOrigin, safePage + 1)
                ));
            } else {
                actions.add(new DialogButton(
                    "next_disabled",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_NEXT)), NexusDialogStyles.DARK_GRAY),
                    Component.empty(),
                    p -> {}
                ));
            }
        }

        DialogButton exit = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU,
            DialogNavigation.returning("module:" + module, p -> show(plugin, p, safeOrigin)));
        if (safePage > 0) {
            // Past the first page, Back returns to the previous page.
            exit = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> showModule(plugin, p, module, safeOrigin, safePage - 1));
        }

        bridge.showMultiAction(player, title, body, actions, exit, COLUMNS);
        refreshWhenChanged(player, again);
    }

    /** "What is this?": what the module does, its command and an example, from the same texts as /zn <module> help. */
    private static void showModuleHelp(ZellysNexus plugin, Player player, String module, Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(line(NexusDialogStyles.stripColor(t.getModuleDescription(module))));
        for (String[] part : new String[][] {{"", "cmd_"}, {"module_help_usage", "usage_"}, {"module_help_example", "example_"}}) {
            String text = t.getHelp(part[1] + module);
            if (!text.isBlank()) {
                body.add(line(part[0].isEmpty() ? text : t.getHelp(part[0]) + " " + text));
            }
        }
        bridge.showMultiAction(player, Component.text(t.getModuleTitle(module), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD),
            body, List.of(),
            DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> back.run()), 1);
    }

    /** One page of a module's settings; {@code form} when it offers "Edit this page". */
    record ModulePage(int from, int to, boolean form) {
    }

    /** Splits the settings so every page but the last fills its rows, counting the form button where it shows. */
    static List<ModulePage> modulePages(List<Boolean> inForm, int wanted, int bulk) {
        List<ModulePage> pages = new ArrayList<>();
        int from = 0;
        do {
            int to = Math.min(inForm.size(), from + DialogChrome.fullRows(wanted, bulk + 1));
            boolean form = inForm.subList(from, to).stream().filter(Boolean::booleanValue).count() > 1;
            if (!form) {
                to = Math.min(inForm.size(), from + DialogChrome.fullRows(wanted, bulk));
            }
            pages.add(new ModulePage(from, to, form));
            from = to;
        } while (from < inForm.size());
        return pages;
    }

    private static String path(String module) {
        return "core".equalsIgnoreCase(module) ? "config.yml" : "modules/" + dev.zellys.nexus.common.boot.ModuleGroups.of(module).key() + "/" + module + "/config.yml";
    }

    /** The module file as it is on disk now, with the shipped defaults behind it. */
    public static YamlConfiguration load(ZellysNexus plugin, String module) {
        String relativePath = path(module);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(ensureFile(plugin, relativePath));
        try (InputStream stream = plugin.getResource(relativePath)) {
            if (stream != null) {
                try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    yaml.setDefaults(YamlConfiguration.loadConfiguration(reader));
                    yaml.options().copyDefaults(true);
                }
            }
        } catch (IOException e) { ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_CONFIG_IO_SKIPPED, e.getMessage()); }
        return yaml;
    }

    public static List<String> editableKeys(YamlConfiguration yaml) {
        List<String> keys = new ArrayList<>();
        for (String key : yaml.getKeys(true)) {
            // Multi-line screen texts have their own editor (Admin hub > Disconnect Screens).
            if (yaml.isConfigurationSection(key) || "config-version".equals(key) || "enabled".equals(key)
                    || key.startsWith("screens.templates.") || key.equals("clientmod.profile")) {
                continue;
            }
            keys.add(key);
        }
        return keys;
    }

    /** The values a setting accepts when it is a closed list; null for free values. */
    public static @Nullable List<String> choices(String module, String key) {
        return CHOICES.get(module + "." + key);
    }

    /** Saves settings of one module and applies them to the running server. */
    public static void write(ZellysNexus plugin, String module, Map<String, Object> changes) {
        YamlConfiguration yaml = load(plugin, module);
        changes.forEach(yaml::set);
        saveYaml(plugin, yaml, ensureFile(plugin, path(module)));
    }

    /** Writes the changes over the file as it is now and applies them to the running server. */
    private static void apply(ZellysNexus plugin, Player player, String module, Map<String, Object> changes) {
        if (changes.isEmpty()) {
            return;
        }
        YamlConfiguration yaml = load(plugin, module);
        int remembered = DialogWidth.setting(plugin, "config_search.recent_size", 6);
        changes.forEach((key, value) -> {
            yaml.set(key, value);
            ConfigSearch.remember(player.getUniqueId(), new ConfigSearch.Option(module, key), remembered);
        });
        saveYaml(plugin, yaml, ensureFile(plugin, path(module)));
    }

    /** The button of one setting: switches flip in place, the others open their editor; both come back through {@code again}. */
    private static DialogButton optionButton(ZellysNexus plugin, String module, YamlConfiguration yaml, String key,
            String itemTitle, @Nullable String moduleName, Runnable again) {
        Translator t = plugin.translator();
        boolean cb = plugin.config() != null && plugin.config().colorblindDefault();
        String id = moduleName == null ? key : "result_" + module + "." + key;
        String extraTip = joinTip(t.getConfigSection(key), t.getConfigUnitHint(key));
        if (moduleName != null) {
            extraTip = joinTip(moduleName, extraTip);
        }
        if (yaml.isBoolean(key)) {
            boolean cur = yaml.getBoolean(key);
            return new DialogButton(
                id,
                fitted(plugin, NexusDialogStyles.toggleButtonLabel(itemTitle, cur, cb), itemTitle, cur ? "✔" : "✖"),
                buildTooltip(itemTitle, extraTip, cur ? "✔" : "✖", NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_TOGGLE))),
                p -> {
                    if (!requireAdmin(plugin, p)) {
                        return;
                    }
                    apply(plugin, p, module, Map.of(key, !cur));
                    again.run();
                });
        }
        Component label;
        String raw;
        if (yaml.isInt(key) || yaml.isLong(key) || yaml.isDouble(key)) {
            raw = String.valueOf(yaml.get(key));
            label = fitted(plugin, valueLabel(itemTitle, Component.text(raw, NexusDialogStyles.numberColor())),
                itemTitle, t.get(TranslationKey.DIALOG_VALUE_LONG));
        } else if (yaml.isList(key)) {
            List<String> list = yaml.getStringList(key);
            raw = String.join(", ", list);
            label = fitted(plugin, valueLabel(itemTitle, Component.text(orEmpty(t, raw), NexusDialogStyles.textColor())),
                itemTitle, t.get(TranslationKey.DIALOG_VALUE_ENTRIES, list.size()));
        } else {
            raw = yaml.getString(key, "");
            label = fitted(plugin, valueLabel(itemTitle, valuePreview(t, raw)), itemTitle, t.get(TranslationKey.DIALOG_VALUE_LONG));
        }
        Object value = yaml.get(key);
        boolean list = yaml.isList(key);
        return new DialogButton(
            id,
            label,
            buildTooltip(itemTitle, extraTip, raw, NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_EDIT))),
            p -> {
                if (!requireAdmin(plugin, p)) {
                    return;
                }
                java.util.function.Consumer<Object> save = changed -> {
                    if (!requireAdmin(plugin, p)) {
                        return;
                    }
                    apply(plugin, p, module, Map.of(key, changed));
                    again.run();
                };
                List<String> choices = CHOICES.get(module + "." + key);
                if (choices != null) {
                    ConfigValueDialog.openChoice(plugin, p, key, itemTitle, raw, choices, save::accept, again);
                } else if (value instanceof Integer number) {
                    ConfigValueDialog.openInt(plugin, p, key, itemTitle, number, 0, 0, save::accept, again);
                } else if (value instanceof Long || value instanceof Double) {
                    ConfigValueDialog.openDouble(plugin, p, key, itemTitle, ((Number) value).doubleValue(), 0, 0,
                        changed -> save.accept(value instanceof Long ? (Object) Math.round(changed) : changed), again);
                } else {
                    ConfigValueDialog.openText(plugin, p, key, itemTitle, raw, text -> null,
                        text -> save.accept(list ? parseList(text) : text), again);
                }
            });
    }

    private static Component valueLabel(String title, Component value) {
        return Component.text(title + ": ", NamedTextColor.WHITE).append(value);
    }

    /** The form input of a switch, a choice or a small whole number; null for settings with their own editor. */
    static @Nullable DialogFormField formField(ZellysNexus plugin, String module, YamlConfiguration yaml, String key, String label) {
        Component name = Component.text(label, NamedTextColor.WHITE);
        String input = key.replaceAll("[^a-zA-Z0-9_]", "_");
        List<String> choices = CHOICES.get(module + "." + key);
        if (choices != null && choices.contains(yaml.getString(key))) {
            return new DialogFormField.Dropdown(input, name, choices.stream()
                .map(choice -> new DialogFormField.Option(choice, Component.text(choice))).toList(), yaml.getString(key));
        }
        if (yaml.isBoolean(key)) {
            return new DialogFormField.Toggle(input, name, yaml.getBoolean(key));
        }
        if (yaml.isInt(key) && Math.abs((long) yaml.getInt(key)) <= SLIDER_LIMIT) {
            int current = yaml.getInt(key);
            int fallback = yaml.getDefaults() != null ? yaml.getDefaults().getInt(key, current) : current;
            int max = Math.max(100, SLIDER_HEADROOM * Math.max(Math.abs(current), Math.abs(fallback)));
            return new DialogFormField.Slider(input, name, Math.min(0, Math.min(current, fallback)), max, 1, current);
        }
        return null;
    }

    /** One form with only the settings of a module whose key starts with the given prefix. */
    public static void showSection(ZellysNexus plugin, Player player, String module, String prefix, Component title, Runnable back) {
        List<String> keys = editableKeys(load(plugin, module)).stream().filter(key -> key.startsWith(prefix)).toList();
        showForm(plugin, player, module, keys, title, back);
    }

    private static void showForm(ZellysNexus plugin, Player player, String module, List<String> keys, Component title, Runnable back) {
        if (!requireAdmin(plugin, player)) {
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        YamlConfiguration yaml = load(plugin, module);
        Map<String, DialogFormField> fields = new LinkedHashMap<>();
        for (String key : keys) {
            DialogFormField field = formField(plugin, module, yaml, key, leafTitle(t.getConfigTitle(key)));
            if (field != null) {
                fields.put(key, field);
            }
        }
        bridge.showForm(player, title, List.of(line(t.get(TranslationKey.DIALOG_FORM_BODY))), List.copyOf(fields.values()),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_SAVE)), NexusDialogStyles.PASTEL_MINT),
            values -> {
                if (!requireAdmin(plugin, player)) {
                    return;
                }
                Map<String, Object> changes = new LinkedHashMap<>();
                fields.forEach((key, field) -> {
                    Object now = switch (field) {
                        case DialogFormField.Toggle toggle -> values.toggle(toggle.key());
                        case DialogFormField.Slider slider -> Math.round(values.number(slider.key()));
                        case DialogFormField.Dropdown dropdown -> values.choice(dropdown.key());
                        case DialogFormField.Text text -> values.text(text.key());
                    };
                    Object before = switch (field) {
                        case DialogFormField.Toggle toggle -> toggle.initial();
                        case DialogFormField.Slider slider -> Math.round(slider.initial());
                        case DialogFormField.Dropdown dropdown -> dropdown.initialId();
                        case DialogFormField.Text text -> text.initial();
                    };
                    if (!java.util.Objects.equals(now, before)) {
                        changes.put(key, now);
                    }
                });
                apply(plugin, player, module, changes);
                back.run();
            },
            new DialogButton("cancel",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_BACK)), NexusDialogStyles.SOFT_GRAY),
                Component.empty(), p -> back.run()));
    }

    private static DialogButton sectionLabel(String text, String id) {
        return new DialogButton("section_" + id, Component.text(text, NexusDialogStyles.PASTEL_GOLD), Component.empty(), p -> {});
    }

    private static String leafTitle(String full) {
        int i = full.lastIndexOf(" - ");
        return i < 0 ? full : full.substring(i + 3);
    }

    private static List<String> parseList(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return List.of();
        }
        String[] parts = raw.split(",");
        List<String> list = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list;
    }

    private static File ensureFile(ZellysNexus plugin, String relativePath) {
        File file = new File(plugin.getDataFolder(), relativePath);
        if (!file.exists()) {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            if (plugin.getResource(relativePath) != null) {
                plugin.saveResource(relativePath, false);
            } else {
                try {
                    file.createNewFile();
                } catch (IOException e) { ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_CONFIG_IO_SKIPPED, e.getMessage()); }
            }
        }
        return file;
    }

    private static boolean requireAdmin(ZellysNexus plugin, Player player) {
        if (PermissionTiers.admin(player)) {
            return true;
        }
        Messages.send(player, plugin.translator(), TranslationKey.CMD_NO_PERMISSION);
        return false;
    }

    private static void saveYaml(ZellysNexus plugin, YamlConfiguration yaml, File file) {
        try {
            yaml.save(file);
            plugin.reloadConfiguration();
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_CONFIG_SAVE_FAILED, file.getName(), e.getMessage());
        }
    }

    public static String formatKeyTitle(String key) {
        return ConfigValueText.formatKeyTitle(key);
    }

    static Component valuePreview(Translator t, String value) {
        return ConfigValueText.valuePreview(t, value);
    }

    private static String orEmpty(Translator t, String value) {
        return value.isEmpty() ? t.get(TranslationKey.DIALOG_VALUE_EMPTY) : value;
    }

    /** A value too long for a button moves to the tooltip: the label says so instead of being cut. */
    private static Component fitted(ZellysNexus plugin, Component label, String title, String shorter) {
        int maxRow = DialogWidth.maxRow(plugin);
        if (DialogWidth.fits(label, maxRow)) {
            return label;
        }
        Component moved = Component.text(title + ": ", NexusDialogStyles.SOFT_GRAY)
            .append(Component.text(shorter, NexusDialogStyles.textColor()));
        // A long setting name leaves no room for the hint either: the name alone, the value in the tooltip.
        return DialogWidth.fits(moved, maxRow) ? moved : Component.text(title, NexusDialogStyles.SOFT_GRAY);
    }

    private static String joinTip(String a, String b) {
        return a.isEmpty() ? b : b.isEmpty() ? a : a + " | " + b;
    }

    private static Component buildTooltip(String title, String extra, String valueDetail, String hint) {
        return Component.join(
            net.kyori.adventure.text.JoinConfiguration.newlines(),
            Component.text(title, NexusDialogStyles.SOFT_GRAY),
            Component.text(extra.isEmpty() ? " " : extra, NexusDialogStyles.DARK_GRAY),
            Component.text(valueDetail.isEmpty() ? "-" : valueDetail, NexusDialogStyles.PASTEL_GOLD),
            Component.text(hint, NexusDialogStyles.DARK_GRAY)
        );
    }
}
