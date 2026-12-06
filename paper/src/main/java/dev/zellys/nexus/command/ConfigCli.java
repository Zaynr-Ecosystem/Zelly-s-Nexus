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
package dev.zellys.nexus.command;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.dialog.ConfigEditorDialog;
import dev.zellys.nexus.text.Messages;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * {@code /zn config modules|enable|disable|get|set}: module control without any menu, for the console
 * (when nobody can join) and for admins who type. {@code console_control} limits what the console may do.
 */
final class ConfigCli {
    static final Set<String> VERBS = Set.of("modules", "enable", "disable", "get", "set");

    private ConfigCli() {
    }

    /** full: everything. toggles: list, enable, disable and get. off: nothing. */
    static boolean allowed(String level, String verb) {
        String mode = level == null ? "full" : level.trim().toLowerCase(Locale.ROOT);
        if (mode.equals("off")) {
            return false;
        }
        return !mode.equals("toggles") || !verb.equals("set");
    }

    /** The typed value for a setting of the same kind as {@code current}; null when the text does not fit. */
    static Object parse(Object current, String raw) {
        String text = raw.trim();
        try {
            if (current instanceof Boolean) {
                return switch (text.toLowerCase(Locale.ROOT)) {
                    case "true", "on" -> true;
                    case "false", "off" -> false;
                    default -> null;
                };
            }
            if (current instanceof Integer) {
                return Integer.valueOf(text);
            }
            if (current instanceof Long) {
                return Long.valueOf(text);
            }
            if (current instanceof Number) {
                double number = Double.parseDouble(text);
                return Double.isFinite(number) ? number : null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        if (current instanceof List<?>) {
            return text.equals("[]") ? List.of()
                    : Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        }
        return text;
    }

    static void run(ZellysNexus plugin, CommandSender sender, String[] args) {
        Translator t = plugin.translator();
        String verb = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (!VERBS.contains(verb) || (args.length < 2 && !verb.equals("modules"))
                || (verb.equals("set") && args.length < 4)) {
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_USAGE);
            return;
        }
        if (!(sender instanceof Player)
                && !allowed(ConfigEditorDialog.load(plugin, "core").getString("console_control"), verb)) {
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_BLOCKED);
            return;
        }
        if (verb.equals("modules")) {
            for (String id : NexusConfig.MODULE_IDS) {
                boolean on = ConfigEditorDialog.load(plugin, id).getBoolean("enabled", false);
                Messages.send(sender, t, TranslationKey.CONFIG_CLI_MODULE, id, state(t, on));
            }
            return;
        }
        String module = args[1].toLowerCase(Locale.ROOT);
        boolean core = module.equals("core") && (verb.equals("get") || verb.equals("set"));
        if (!core && !NexusConfig.MODULE_IDS.contains(module)) {
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_UNKNOWN_MODULE, args[1]);
            return;
        }
        if (verb.equals("enable") || verb.equals("disable")) {
            boolean on = verb.equals("enable");
            ConfigEditorDialog.write(plugin, module, Map.of("enabled", on));
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_TOGGLED, module, state(t, on));
            return;
        }
        YamlConfiguration yaml = ConfigEditorDialog.load(plugin, module);
        List<String> keys = ConfigEditorDialog.editableKeys(yaml);
        if (keys.isEmpty() && (verb.equals("get") || verb.equals("set"))) {
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_NO_KEYS, module, module);
            return;
        }
        if (verb.equals("get") && args.length == 2) {
            keys.forEach(key -> Messages.send(sender, t, TranslationKey.CONFIG_CLI_VALUE, module, key, String.valueOf(yaml.get(key))));
            return;
        }
        String key = args[2];
        if (!keys.contains(key)) {
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_UNKNOWN_KEY, module, key, module);
            return;
        }
        if (verb.equals("get")) {
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_VALUE, module, key, String.valueOf(yaml.get(key)));
            return;
        }
        String raw = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        List<String> choices = ConfigEditorDialog.choices(module, key);
        Object value = parse(yaml.get(key), raw);
        if (value == null || (choices != null && !choices.contains(String.valueOf(value)))) {
            String expected = choices != null ? String.join(", ", choices) : String.valueOf(yaml.get(key));
            Messages.send(sender, t, TranslationKey.CONFIG_CLI_BAD_VALUE, raw, key, expected);
            return;
        }
        ConfigEditorDialog.write(plugin, module, Map.of(key, value));
        Messages.send(sender, t, TranslationKey.CONFIG_CLI_SAVED, module, key, String.valueOf(value));
    }

    private static String state(Translator t, boolean on) {
        return t.get(on ? TranslationKey.CONFIG_CLI_ON : TranslationKey.CONFIG_CLI_OFF);
    }
}
