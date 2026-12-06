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

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.config.ModulePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;

/**
 * The daily clean-up of stored data, driven by {@code privacy.*} and {@code logs.retention-days}.
 * Every limit is in days and {@code 0} keeps that kind of data forever.
 */
public final class Retention {
    private static final long FIRST_RUN_TICKS = 20L * 60;
    private static final long PERIOD_TICKS = 20L * 60 * 60 * 24;

    /** What one run removed. */
    public record Counts(int ips, int loginHistory, int banHistory, int auditFiles, int logFiles) {
        public int total() {
            return ips + loginHistory + banHistory + auditFiles + logFiles;
        }
    }

    private Retention() {
    }

    public static int days(@NotNull ZellysNexus plugin, @NotNull String key, int fallback) {
        return Math.max(0, plugin.getConfig().getInt(key, fallback));
    }

    public static void schedule(@NotNull ZellysNexus plugin) {
        if (plugin.getServer().getGlobalRegionScheduler() != null) {
            plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                Counts counts = purge(plugin);
                if (counts.total() > 0) {
                    plugin.getLogger().info(String.format(plugin.translator().get(
                            dev.zellys.nexus.common.translation.TranslationKey.DATA_PURGED), counts.ips(), counts.loginHistory(),
                            counts.banHistory(), counts.auditFiles(), counts.logFiles()));
                }
            }, FIRST_RUN_TICKS, PERIOD_TICKS);
        }
    }

    /** Runs every clean-up once and returns what was removed. */
    public static @NotNull Counts purge(@NotNull ZellysNexus plugin) {
        Path folder = plugin.getDataFolder().toPath();
        LocalDate today = LocalDate.now();
        int ips = Math.max(0, IpRetention.purge(plugin));
        int history = 0;
        int bans = 0;
        try {
            int loginDays = days(plugin, "privacy.login-history-days", 90);
            AuthService auth = loginDays > 0 ? PlayerEraser.authService(folder) : null;
            if (auth != null) {
                history = auth.purgeLoginHistory(Instant.now().minus(loginDays, ChronoUnit.DAYS).getEpochSecond());
            }
            int banDays = days(plugin, "privacy.ban-history-days", 0);
            BanService service = plugin.bans();
            if (banDays > 0 && service != null) {
                Set<String> inForce = service.activeBans().keySet().stream()
                        .map(key -> key.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
                bans = service.audit().purgeHistory(Instant.now().minus(banDays, ChronoUnit.DAYS).toEpochMilli(),
                        target -> inForce.contains(target.toLowerCase(Locale.ROOT)));
            }
        } catch (RuntimeException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_PRIVACY_HISTORY_PURGE_FAILED, e.getMessage());
        }
        int auditDays = days(plugin, "privacy.audit-days", 365);
        Path logs = ModulePaths.logsDir(folder);
        int audit = pruneFiles(logs, "pii-audit-", ".log", auditDays, today)
                + pruneFiles(logs.resolve("audit"), "auth-access-", ".log", auditDays, today);
        int plain = pruneFiles(logs, "nexus-", ".log", days(plugin, "logs.retention-days", 14), today);
        return new Counts(ips, history, bans, audit, plain);
    }

    /** Deletes {@code <prefix><yyyy-MM-dd><suffix>} files dated more than {@code days} ago; returns how many. */
    public static int pruneFiles(@NotNull Path dir, @NotNull String prefix, @NotNull String suffix, int days,
                                 @NotNull LocalDate today) {
        if (days <= 0 || !Files.isDirectory(dir)) {
            return 0;
        }
        int deleted = 0;
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                String name = file.getFileName().toString();
                if (!name.startsWith(prefix) || !name.endsWith(suffix) || name.length() <= prefix.length() + suffix.length()) {
                    continue;
                }
                try {
                    LocalDate date = LocalDate.parse(name.substring(prefix.length(), name.length() - suffix.length()));
                    if (date.isBefore(today.minusDays(days)) && Files.deleteIfExists(file)) {
                        deleted++;
                    }
                } catch (DateTimeParseException ignored) {
                    continue;
                }
            }
        } catch (IOException e) {
            return deleted;
        }
        return deleted;
    }
}
