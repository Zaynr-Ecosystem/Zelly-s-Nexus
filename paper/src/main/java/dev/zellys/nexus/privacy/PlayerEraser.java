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

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.auth.AuthWorldManager;
import dev.zellys.nexus.ban.BanAudit;
import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.text.Messages;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Removes everything Nexus stores about one player, online or offline. */
public final class PlayerEraser {
    /** Ticks between the kick and the erase, so the quit handlers have saved before the data goes. */
    private static final long AFTER_KICK_TICKS = 20L;

    private PlayerEraser() {
    }

    public static void erase(ZellysNexus plugin, CommandSender sender, String target) {
        UUID asId = uuid(target);
        Player online = asId != null ? plugin.getServer().getPlayer(asId) : plugin.getServer().getPlayerExact(target);
        if (online == null) {
            run(plugin, sender, target, null);
            return;
        }
        UUID onlineId = online.getUniqueId();
        Messages.send(sender, plugin.translator(), TranslationKey.DATA_STARTED, online.getName());
        dev.zellys.nexus.thread.ThreadRouter.owner(plugin, online, () -> online.kick(
                net.kyori.adventure.text.Component.text(plugin.translator().get(TranslationKey.DATA_KICK))));
        plugin.getServer().getGlobalRegionScheduler()
                .runDelayed(plugin, task -> run(plugin, sender, target, onlineId), AFTER_KICK_TICKS);
    }

    private static void run(ZellysNexus plugin, CommandSender sender, String target, UUID onlineId) {
        Path folder = plugin.getDataFolder().toPath();
        Path data = folder.resolve(ModulePaths.DATA_DIR);
        Path backups = folder.resolve("backups");
        Path logs = ModulePaths.logsDir(folder);

        Set<UUID> ids = new LinkedHashSet<>();
        Set<String> names = new LinkedHashSet<>();
        if (onlineId != null) {
            ids.add(onlineId);
        }
        UUID asId = uuid(target);
        if (asId != null) {
            ids.add(asId);
            String known = plugin.getServer().getOfflinePlayer(asId).getName();
            if (known != null) {
                names.add(known);
            }
        } else {
            names.add(target);
            OfflinePlayer cached = plugin.getServer().getOfflinePlayerIfCached(target);
            if (cached != null) {
                ids.add(cached.getUniqueId());
            }
            // Offline-mode identity, in case the server changed mode since the player joined.
            ids.add(UUID.nameUUIDFromBytes(("OfflinePlayer:" + target).getBytes(StandardCharsets.UTF_8)));
            ids.addAll(DataScrubber.idsByName(data, target));
            ids.addAll(DataScrubber.idsByName(backups, target));
        }
        ErasedPlayer person = new ErasedPlayer(Set.copyOf(ids), Set.copyOf(names));
        String subject = ids.iterator().next().toString();

        if (onlineId == null && !mentioned(List.of(data, backups, logs), person)) {
            plugin.accessAudit().record(sender.getName(), "data-delete", subject, "NOT_FOUND");
            Messages.send(sender, plugin.translator(), TranslationKey.DATA_NOT_FOUND, target);
            return;
        }

        List<String> failures = new ArrayList<>();
        Set<String> ips = new LinkedHashSet<>();
        step(plugin, "auth", failures, () -> {
            AuthService auth = authService(folder);
            if (auth != null) {
                ips.addAll(auth.knownIps(person.ids()));
                auth.forget(person.ids(), person.names());
            }
            AuthWorldManager worlds = AuthModule.worldManager();
            if (worlds != null) {
                person.ids().forEach(worlds::forget);
            }
        });
        failures.addAll(plugin.runPlayerErase(person));
        step(plugin, "clans", failures, () -> {
            Path file = ModulePaths.resolveDataFile(folder, "clans", "clans.yml");
            if (!plugin.moduleRunning("clans") && Files.isRegularFile(file)) {
                new ClanService(new YamlStore(file)).forget(person.ids(), person.names());
            }
        });
        step(plugin, "ban", failures, () -> forgetBans(plugin, folder, person, ips));

        List<Path> stores = new ArrayList<>(List.of(data, backups));
        stores.addAll(DataScrubber.migratedCopies(folder));
        DataScrubber.Result files = DataScrubber.scrub(stores, person.ids(), person.names());
        Set<String> terms = new LinkedHashSet<>(names);
        ids.forEach(id -> terms.add(id.toString()));
        terms.addAll(ips);
        DataScrubber.Result lines = DataScrubber.redactLogs(logs, terms);
        files.failures().forEach(failure -> ConsoleLog.warning(plugin, TranslationKey.CONSOLE_PRIVACY_ERASE_FAILURE, failure));
        lines.failures().forEach(failure -> ConsoleLog.warning(plugin, TranslationKey.CONSOLE_PRIVACY_ERASE_FAILURE, failure));
        failures.addAll(files.failures());
        failures.addAll(lines.failures());

        // The audit keeps the UUID only: proof that the deletion happened, without the name.
        plugin.accessAudit().record(sender.getName(), "data-delete", subject, failures.isEmpty() ? "DELETED" : "INCOMPLETE");
        Messages.send(sender, plugin.translator(), TranslationKey.DATA_ERASED, target, files.filesChanged(),
                files.filesDeleted(), lines.linesRedacted());
        if (!failures.isEmpty()) {
            Messages.send(sender, plugin.translator(), TranslationKey.DATA_INCOMPLETE, target, failures.size());
        }
    }

    /** The running auth service, or one over the stored file when the module is off; null without data. */
    public static AuthService authService(Path folder) {
        AuthService running = AuthModule.service();
        if (running != null) {
            return running;
        }
        Path file = ModulePaths.resolveDataFile(folder, "auth", "auth.yml");
        return Files.isRegularFile(file) ? new AuthService(new YamlStore(file)) : null;
    }

    private static void forgetBans(ZellysNexus plugin, Path folder, ErasedPlayer person, Set<String> ips) {
        BanService bans = plugin.bans();
        if (bans == null) {
            Path file = ModulePaths.resolveDataFile(folder, "ban", "ban-audit.yml");
            if (!Files.isRegularFile(file)) {
                return;
            }
            bans = new BanService(plugin, plugin.config().ban(), new BanAudit(file));
        }
        Set<String> inForce = new LinkedHashSet<>();
        if (plugin.getConfig().getBoolean("privacy.keep-active-bans", true)) {
            bans.activeBans().keySet().forEach(key -> inForce.add(key.toLowerCase(Locale.ROOT)));
        }
        Set<String> targets = new LinkedHashSet<>(person.names());
        person.ids().forEach(id -> targets.add(id.toString()));
        targets.addAll(ips);
        bans.audit().forget(targets, person.names(), target -> inForce.contains(target.toLowerCase(Locale.ROOT)));
    }

    private static void step(ZellysNexus plugin, String name, List<String> failures, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_PRIVACY_ERASE_STEP_FAILED, name, e.getMessage());
            failures.add(name);
        }
    }

    private static boolean mentioned(List<Path> roots, ErasedPlayer person) {
        List<String> terms = new ArrayList<>(person.names());
        person.ids().forEach(id -> terms.add(id.toString()));
        java.util.regex.Pattern pattern = DataScrubber.words(terms);
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(root)) {
                boolean hit = walk.filter(Files::isRegularFile).anyMatch(file -> {
                    String name = file.getFileName().toString();
                    if (person.ids().stream().anyMatch(id -> name.startsWith(id + "."))) {
                        return true;
                    }
                    try {
                        return pattern.matcher(Files.readString(file, StandardCharsets.ISO_8859_1)).find();
                    } catch (java.io.IOException e) {
                        return false;
                    }
                });
                if (hit) {
                    return true;
                }
            } catch (java.io.IOException e) {
                return true;
            }
        }
        return false;
    }

    private static UUID uuid(String value) {
        try {
            return value.length() == 36 ? UUID.fromString(value) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
