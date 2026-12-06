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
import dev.zellys.nexus.ban.BanAudit;
import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.config.ModulePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Removes stored IP addresses older than {@code privacy.ip-retention-days}. */
public final class IpRetention {
    private static final long FIRST_RUN_TICKS = 20L * 60;
    private static final long PERIOD_TICKS = 20L * 60 * 60 * 24;

    private IpRetention() {
    }

    public static int days(ZellysNexus plugin) {
        return plugin.getConfig().getInt("privacy.ip-retention-days", 90);
    }

    public static void schedule(ZellysNexus plugin) {
        if (plugin.getServer().getGlobalRegionScheduler() != null) {
            plugin.getServer().getGlobalRegionScheduler()
                    .runAtFixedRate(plugin, task -> purge(plugin), FIRST_RUN_TICKS, PERIOD_TICKS);
        }
    }

    /** Returns the number of entries removed, or -1 when addresses are kept forever. */
    public static int purge(ZellysNexus plugin) {
        int days = days(plugin);
        if (days <= 0) {
            return -1;
        }
        Path folder = plugin.getDataFolder().toPath();
        Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);
        int removed = 0;
        try {
            AuthService auth = PlayerEraser.authService(folder);
            if (auth != null) {
                removed += auth.purgeIps(cutoff.getEpochSecond());
            }
            BanService bans = plugin.bans();
            Path banFile = ModulePaths.resolveDataFile(folder, "ban", "ban-audit.yml");
            if (bans == null && Files.isRegularFile(banFile)) {
                bans = new BanService(plugin, plugin.config().ban(), new BanAudit(banFile));
            }
            if (bans != null) {
                // An address that is still banned has to stay: the ban cannot be enforced or lifted without it.
                Set<String> inForce = bans.activeBans().keySet().stream()
                        .map(key -> key.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
                removed += bans.audit().purgeIps(cutoff.toEpochMilli(),
                        target -> inForce.contains(target.toLowerCase(Locale.ROOT)));
            }
            removed += DataScrubber.redactOldIps(ModulePaths.logsDir(folder), LocalDate.now().minusDays(days));
        } catch (IOException | RuntimeException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_PRIVACY_IP_PURGE_FAILED, e.getMessage());
        }
        return removed;
    }
}
