/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.menu.MenuModules;
import dev.zellys.nexus.text.Messages;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ConfigEditorDialog {
    private ConfigEditorDialog() {
    }

    private static final int PER_PAGE = 8;
    private static final int COLUMNS = 2;

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE, 0);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        show(plugin, player, backOrigin, 0);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin, int page) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(
            NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG)),
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        boolean anyDisabled = false;
        for (String mod : NexusConfig.MODULE_IDS) {
            File modFile = new File(plugin.getDataFolder(), "modules/" + mod + "/config.yml");
            boolean enabled = modFile.exists()
                ? YamlConfiguration.loadConfiguration(modFile).getBoolean("enabled", false)
                : MenuModules.enabled(plugin, mod);
            if (!enabled) {
                anyDisabled = true;
            }
        }
        final boolean allEnabled = !anyDisabled;

        int totalPages = Math.max(1, (int) Math.ceil(NexusConfig.MODULE_IDS.size() / (double) PER_PAGE));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int from = safePage * PER_PAGE;
        int to = Math.min(from + PER_PAGE, NexusConfig.MODULE_IDS.size());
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
            p -> showModule(plugin, p, "core", backOrigin)
        ));

        actions.add(new DialogButton(
            "apply_recommended",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_APPLY_RECOMMENDED)), NexusDialogStyles.PASTEL_MINT),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_APPLY_RECOMMENDED_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                RecommendedService.apply(plugin, "all", true);
                p.sendMessage(Messages.of(t, TranslationKey.CMD_RECOMMENDED_APPLIED, "all"));
                plugin.reloadConfiguration();
                show(plugin, p, backOrigin, safePage);
            }
        ));

        String toggleLabel = allEnabled
            ? NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_DISABLE))
            : NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_ENABLE));
        actions.add(new DialogButton(
            "toggle_all",
            NexusDialogStyles.toggleButtonLabel(toggleLabel, allEnabled),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                boolean targetState = !allEnabled;
                for (String m : NexusConfig.MODULE_IDS) {
                    File modFile = new File(plugin.getDataFolder(), "modules/" + m + "/config.yml");
                    if (modFile.exists()) {
                        try {
                            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(modFile);
                            cfg.set("enabled", targetState);
                            cfg.save(modFile);
                        } catch (IOException ignored) {}
                    }
                }
                plugin.reloadConfiguration();
                show(plugin, p, backOrigin, safePage);
            }
        ));

        for (String module : pageModules) {
            File modFile = new File(plugin.getDataFolder(), "modules/" + module + "/config.yml");
            boolean enabled = modFile.exists()
                ? YamlConfiguration.loadConfiguration(modFile).getBoolean("enabled", false)
                : MenuModules.enabled(plugin, module);
            final String m = module;
            String friendlyName = t.getModuleTitle(module);
            String tipText = t.getModuleDescription(module);
            if (tipText.isBlank()) {
                tipText = "modules/" + module + "/config.yml";
            }
            actions.add(new DialogButton(
                "mod_" + module,
                NexusDialogStyles.toggleButtonLabel(friendlyName, enabled),
                Component.text(tipText, NexusDialogStyles.DARK_GRAY),
                p -> showModule(plugin, p, m, backOrigin)
            ));
        }

        NexusDialogStyles.padToRowEnd(actions, COLUMNS);

        if (totalPages > 1) {
            if (safePage > 0) {
                actions.add(new DialogButton(
                    "prev",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PREVIOUS)), NexusDialogStyles.SOFT_GRAY),
                    Component.text(String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), safePage, totalPages), NexusDialogStyles.DARK_GRAY),
                    p -> show(plugin, p, backOrigin, safePage - 1)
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
                    p -> show(plugin, p, backOrigin, safePage + 1)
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

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, COLUMNS);
    }

    public static void showModule(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull String module, @NotNull DialogOrigin backOrigin) {
        showModule(plugin, player, module, backOrigin, 0);
    }

    public static void showModule(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull String module, @NotNull DialogOrigin backOrigin, int page) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        String moduleTitle = "core".equalsIgnoreCase(module)
            ? NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_GLOBAL_SETTINGS))
            : NexusDialogStyles.stripColor(t.getModuleTitle(module));
        Component title = Component.text(
            moduleTitle,
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        String relativePath = "core".equalsIgnoreCase(module) ? "config.yml" : "modules/" + module + "/config.yml";
        File file = ensureFile(plugin, relativePath);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);

        try (InputStream stream = plugin.getResource(relativePath)) {
            if (stream != null) {
                try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    yaml.setDefaults(YamlConfiguration.loadConfiguration(reader));
                    yaml.options().copyDefaults(true);
                }
            }
        } catch (IOException ignored) {
        }

        List<String> validKeys = new ArrayList<>();
        for (String key : yaml.getKeys(true)) {
            if (yaml.isConfigurationSection(key) || "config-version".equals(key) || "enabled".equals(key)) {
                continue;
            }
            validKeys.add(key);
        }

        int totalPages = Math.max(1, (int) Math.ceil(validKeys.size() / (double) PER_PAGE));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int from = safePage * PER_PAGE;
        int to = Math.min(from + PER_PAGE, validKeys.size());
        List<String> pageKeys = validKeys.subList(from, to);

        List<DialogBodyEntry> body = new ArrayList<>();
        String moduleDesc = "core".equalsIgnoreCase(module)
            ? NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_GLOBAL_SETTINGS_TIP))
            : NexusDialogStyles.stripColor(t.getModuleDescription(module));
        if (moduleDesc.isBlank()) {
            moduleDesc = relativePath;
        }
        body.add(DialogBodyEntry.text(Component.text(moduleDesc, NexusDialogStyles.SOFT_GRAY)));
        if (totalPages > 1) {
            body.add(DialogBodyEntry.text(Component.text(
                String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), (safePage + 1), totalPages),
                NexusDialogStyles.DARK_GRAY
            )));
        }

        List<DialogButton> actions = new ArrayList<>();

        if (!"core".equalsIgnoreCase(module)) {
            boolean isEnabled = yaml.getBoolean("enabled", false);
            actions.add(new DialogButton(
                "toggle_module_enabled",
                NexusDialogStyles.toggleButtonLabel(moduleTitle, isEnabled),
                Component.text(relativePath, NexusDialogStyles.DARK_GRAY),
                p -> {
                    yaml.set("enabled", !isEnabled);
                    saveYaml(plugin, yaml, file);
                    showModule(plugin, p, module, backOrigin, safePage);
                }
            ));

            actions.add(new DialogButton(
                "reset_defaults",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_APPLY_RECOMMENDED)), NexusDialogStyles.PASTEL_MINT),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_APPLY_RECOMMENDED_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    RecommendedService.apply(plugin, module, true);
                    plugin.reloadConfiguration();
                    showModule(plugin, p, module, backOrigin, safePage);
                }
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
                NexusDialogStyles.toggleButtonLabel(toggleText, allModuleBoolsEnabled),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TOGGLE_ALL_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean target = !allModuleBoolsEnabled;
                    for (String k : moduleBools) {
                        yaml.set(k, target);
                    }
                    saveYaml(plugin, yaml, file);
                    showModule(plugin, p, module, backOrigin, safePage);
                }
            ));
        }

        for (String key : pageKeys) {
            String itemTitle = formatKeyTitle(key);
            if (yaml.isBoolean(key)) {
                boolean cur = yaml.getBoolean(key);
                actions.add(new DialogButton(
                    key,
                    NexusDialogStyles.toggleButtonLabel(itemTitle, cur),
                    buildTooltip(itemTitle, key, cur ? "✔" : "✖", NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_TOGGLE))),
                    p -> {
                        yaml.set(key, !cur);
                        saveYaml(plugin, yaml, file);
                        showModule(plugin, p, module, backOrigin, safePage);
                    }
                ));
            } else if (yaml.isInt(key)) {
                int cur = yaml.getInt(key);
                actions.add(new DialogButton(
                    key,
                    Component.text(itemTitle + ": " + cur, NexusDialogStyles.SOFT_BLUE),
                    buildTooltip(itemTitle, key, String.valueOf(cur), NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_EDIT))),
                    p -> ConfigValueDialog.openInt(plugin, p, key, itemTitle, cur, 0, 0,
                        val -> {
                            yaml.set(key, val);
                            saveYaml(plugin, yaml, file);
                            showModule(plugin, p, module, backOrigin, safePage);
                        },
                        () -> showModule(plugin, p, module, backOrigin, safePage)
                    )
                ));
            } else if (yaml.isDouble(key)) {
                double cur = yaml.getDouble(key);
                actions.add(new DialogButton(
                    key,
                    Component.text(itemTitle + ": " + cur, NexusDialogStyles.SOFT_BLUE),
                    buildTooltip(itemTitle, key, String.valueOf(cur), NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_EDIT))),
                    p -> ConfigValueDialog.openDouble(plugin, p, key, itemTitle, cur, 0, 0,
                        val -> {
                            yaml.set(key, val);
                            saveYaml(plugin, yaml, file);
                            showModule(plugin, p, module, backOrigin, safePage);
                        },
                        () -> showModule(plugin, p, module, backOrigin, safePage)
                    )
                ));
            } else if (yaml.isList(key)) {
                List<String> list = yaml.getStringList(key);
                String rawList = String.join(", ", list);
                actions.add(new DialogButton(
                    key,
                    Component.text(itemTitle + ": " + shortValue(rawList), NexusDialogStyles.PASTEL_GOLD),
                    buildTooltip(itemTitle, key, rawList, NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_EDIT))),
                    p -> ConfigValueDialog.openText(plugin, p, key, itemTitle, rawList,
                        raw -> null,
                        val -> {
                            yaml.set(key, parseList(val));
                            saveYaml(plugin, yaml, file);
                            showModule(plugin, p, module, backOrigin, safePage);
                        },
                        () -> showModule(plugin, p, module, backOrigin, safePage)
                    )
                ));
            } else {
                String cur = yaml.getString(key, "");
                actions.add(new DialogButton(
                    key,
                    Component.text(itemTitle + ": " + shortValue(cur), NexusDialogStyles.SOFT_GRAY),
                    buildTooltip(itemTitle, key, cur, NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_EDIT))),
                    p -> ConfigValueDialog.openText(plugin, p, key, itemTitle, cur,
                        raw -> null,
                        val -> {
                            yaml.set(key, val);
                            saveYaml(plugin, yaml, file);
                            showModule(plugin, p, module, backOrigin, safePage);
                        },
                        () -> showModule(plugin, p, module, backOrigin, safePage)
                    )
                ));
            }
        }

        NexusDialogStyles.padToRowEnd(actions, COLUMNS);

        if (totalPages > 1) {
            if (safePage > 0) {
                actions.add(new DialogButton(
                    "prev",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PREVIOUS)), NexusDialogStyles.SOFT_GRAY),
                    Component.text(String.format(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_PAGE)), safePage, totalPages), NexusDialogStyles.DARK_GRAY),
                    p -> showModule(plugin, p, module, backOrigin, safePage - 1)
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
                    p -> showModule(plugin, p, module, backOrigin, safePage + 1)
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

        DialogButton exit = new DialogButton(
            "back",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_BACK)), NexusDialogStyles.SOFT_GRAY),
            Component.empty(),
            p -> show(plugin, p, backOrigin)
        );

        bridge.showMultiAction(player, title, body, actions, exit, COLUMNS);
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
                } catch (IOException ignored) {
                }
            }
        }
        return file;
    }

    private static void saveYaml(ZellysNexus plugin, YamlConfiguration yaml, File file) {
        try {
            yaml.save(file);
            plugin.reloadConfiguration();
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save config to " + file.getName() + ": " + e.getMessage());
        }
    }

    public static String formatKeyTitle(String key) {
        if (key == null || key.isEmpty()) return "";
        String[] parts = key.split("\\.");
        StringBuilder sb = new StringBuilder();
        for (int p = 0; p < parts.length; p++) {
            if (p > 0) sb.append(" > ");
            String[] words = parts[p].replace('-', '_').split("_");
            for (int w = 0; w < words.length; w++) {
                if (words[w].isEmpty()) continue;
                if (w > 0) sb.append(" ");
                sb.append(Character.toUpperCase(words[w].charAt(0)));
                if (words[w].length() > 1) {
                    sb.append(words[w].substring(1).toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        return sb.toString();
    }

    private static String shortValue(String val) {
        if (val == null) return "";
        return val.length() > 14 ? val.substring(0, 11) + "..." : val;
    }

    private static Component buildTooltip(String title, String key, String valueDetail, String hint) {
        return Component.join(
            net.kyori.adventure.text.JoinConfiguration.newlines(),
            Component.text(title, NexusDialogStyles.SOFT_GRAY),
            Component.text(key, net.kyori.adventure.text.format.TextColor.color(0x666666)),
            Component.text(valueDetail, NexusDialogStyles.PASTEL_GOLD),
            Component.text(hint, NexusDialogStyles.DARK_GRAY)
        );
    }
}
