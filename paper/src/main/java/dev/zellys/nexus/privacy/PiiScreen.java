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
package dev.zellys.nexus.privacy;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** The personal data filter every Nexus free-text input passes through (config: {@code privacy.pii.*}). */
public final class PiiScreen {
    public static final String BYPASS_PERMISSION = "zn.privacy.bypass";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public enum Mode {
        WARN, MASK, BLOCK;

        public static Mode parse(String value, Mode fallback) {
            try {
                return valueOf(value == null ? fallback.name() : value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException unknown) {
                return fallback;
            }
        }
    }

    public enum Action { PASS, WARNED, MASKED, BLOCKED }

    /** {@code text} is what to use: the original, or the masked text. */
    public record Outcome(Action action, String text) {}

    public record Settings(boolean enabled, boolean warn, Mode textMode, Mode chatMode, PiiDetector.Options options) {
        public static Settings read(ConfigurationSection config) {
            ConfigurationSection s = config == null ? null : config.getConfigurationSection("privacy.pii");
            if (s == null) {
                return new Settings(true, true, Mode.MASK, Mode.WARN, PiiDetector.Options.ALL);
            }
            return new Settings(s.getBoolean("enabled", true), s.getBoolean("warn", true),
                    Mode.parse(s.getString("text-mode"), Mode.MASK), Mode.parse(s.getString("chat-mode"), Mode.WARN),
                    new PiiDetector.Options(s.getBoolean("detect-email", true), s.getBoolean("detect-phone", true),
                            s.getBoolean("detect-card", true), s.getBoolean("detect-address", true),
                            s.getInt("min-phone-digits", 7)));
        }
    }

    private PiiScreen() {}

    public static Settings settings(ZellysNexus plugin) {
        return Settings.read(plugin.getConfig());
    }

    /** Dialog, form and command text. */
    public static Outcome screenText(ZellysNexus plugin, Player player, String text) {
        return screen(plugin, player, text, false, PiiDetector.scan(text, settings(plugin).options()));
    }

    /** Applies the configured mode to a scan that was already made (the chat listener scans across messages). */
    public static Outcome screen(ZellysNexus plugin, Player player, String text, boolean chat, PiiDetector.Result result) {
        Settings settings = settings(plugin);
        if (!settings.enabled() || player.hasPermission(BYPASS_PERMISSION) || !result.found()) {
            return new Outcome(Action.PASS, text);
        }
        audit(plugin, player, chat ? "chat" : "text", result);
        Mode mode = chat ? settings.chatMode() : settings.textMode();
        return switch (mode) {
            case WARN -> {
                Messages.send(player, plugin.translator(), TranslationKey.PII_WARNED);
                yield new Outcome(Action.WARNED, text);
            }
            case MASK -> {
                Messages.send(player, plugin.translator(), TranslationKey.PII_MASKED);
                yield new Outcome(Action.MASKED, result.masked());
            }
            case BLOCK -> {
                Messages.send(player, plugin.translator(), TranslationKey.PII_BLOCKED);
                yield new Outcome(Action.BLOCKED, text);
            }
        };
    }

    /** The warning line text for input dialogs, or null when {@code privacy.pii.warn} (or the filter) is off. */
    public static String warningLine(ZellysNexus plugin) {
        Settings settings = settings(plugin);
        return settings.enabled() && settings.warn() ? plugin.translator().get(TranslationKey.PII_WARNING) : null;
    }

    /** The audit text: player, place, kinds and count only. */
    static String auditLine(LocalDateTime now, String player, String where, PiiDetector.Result result) {
        return STAMP.format(now) + " player=" + player + " where=" + where
                + " kinds=" + result.kinds().stream().map(Enum::name).sorted().collect(Collectors.joining(","))
                + " count=" + result.count() + System.lineSeparator();
    }

    /** One line per hit: who, where, the kinds and how many. The text that matched is never written anywhere. */
    private static void audit(ZellysNexus plugin, Player player, String where, PiiDetector.Result result) {
        String line = auditLine(LocalDateTime.now(), player.getName(), where, result);
        Path dir = plugin.getDataFolder().toPath().resolve("logs");
        try {
            synchronized (PiiScreen.class) {
                Files.createDirectories(dir);
                Files.writeString(dir.resolve("pii-audit-" + LocalDate.now() + ".log"), line, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
        } catch (IOException ignored) {
            // The filter still works when the audit file cannot be written.
        }
    }
}
