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
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /zn mydata}: a player sees, exports and deletes their own data. The command only ever works on the
 * sender, so one player cannot read another's records.
 */
public final class MyDataSubcommand implements SubcommandHandler {
    public static final String PERMISSION = "zn.mydata";

    private final ZellysNexus plugin;
    private final Map<UUID, Long> lastExport = new ConcurrentHashMap<>();

    public MyDataSubcommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator t = plugin.translator();
        CommandSender sender = source.getSender();
        if (!(sender instanceof Player player)) {
            Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
            return;
        }
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "" -> {
                if (plugin.dialogs().useDialogs()) {
                    dev.zellys.nexus.dialog.MyDataDialog.show(plugin, player);
                } else {
                    summary(player);
                }
            }
            case "view" -> summary(player);
            case "export" -> export(player);
            case "delete" -> delete(player, args.length > 1 ? args[1] : "");
            default -> Messages.send(player, t, TranslationKey.MYDATA_USAGE);
        }
    }

    private Set<UUID> ids(Player player) {
        return Set.of(player.getUniqueId());
    }

    private Path dataFolder() {
        return plugin.getDataFolder().toPath().resolve(ModulePaths.DATA_DIR);
    }

    private AuthService auth() {
        return PlayerEraser.authService(plugin.getDataFolder().toPath());
    }

    /** Chat summary of what is stored: the account, the last address (masked) and every store holding records. */
    public void summary(Player player) {
        Translator t = plugin.translator();
        AuthService auth = auth();
        boolean account = auth != null && auth.hasAccount(player.getUniqueId());
        String address = "-";
        int history = 0;
        if (auth != null) {
            address = auth.knownIps(ids(player)).stream().findFirst().map(DataExporter::maskIps).orElse("-");
            history = auth.getLogs(player.getUniqueId()).size();
        }
        Messages.send(player, t, TranslationKey.MYDATA_HEADER);
        Messages.send(player, t, TranslationKey.MYDATA_SUMMARY, player.getName(),
                t.get(account ? TranslationKey.MYDATA_YES : TranslationKey.MYDATA_NO), address, history);
        Map<String, Map<String, Object>> stores = DataExporter.collect(plugin.getDataFolder().toPath(), List.of(dataFolder()), ids(player));
        if (stores.isEmpty()) {
            Messages.send(player, t, TranslationKey.MYDATA_NONE);
        }
        stores.forEach((file, found) -> Messages.send(player, t, TranslationKey.MYDATA_STORE, file, found.size()));
        Messages.send(player, t, TranslationKey.MYDATA_FOOTER);
    }

    /** Writes {@code data/exports/<uuid>-<date>.yml} with the player's own records. */
    public void export(Player player) {
        Translator t = plugin.translator();
        if (!plugin.getConfig().getBoolean("mydata.export-enabled", true)) {
            Messages.send(player, t, TranslationKey.MYDATA_EXPORT_OFF);
            return;
        }
        long wait = Math.max(0, plugin.getConfig().getLong("mydata.export-cooldown-seconds", 60L));
        long now = System.currentTimeMillis();
        Long last = lastExport.get(player.getUniqueId());
        if (last != null && now - last < wait * 1000L) {
            Messages.send(player, t, TranslationKey.MYDATA_EXPORT_WAIT, (wait * 1000L - (now - last) + 999) / 1000L);
            return;
        }
        lastExport.put(player.getUniqueId(), now);
        try {
            Path file = write(player.getUniqueId(), player.getName());
            plugin.accessAudit().record(player.getName(), "mydata-export", player.getUniqueId().toString(), "OK");
            Messages.send(player, t, TranslationKey.MYDATA_EXPORT_DONE, plugin.getDataFolder().toPath().relativize(file)
                    .toString().replace(java.io.File.separatorChar, '/'));
        } catch (IOException | RuntimeException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_PRIVACY_EXPORT_FAILED, e.getMessage());
            Messages.send(player, t, TranslationKey.MYDATA_EXPORT_FAILED);
        }
    }

    /** The export file for one player; the content never reaches a log. */
    Path write(UUID id, String name) throws IOException {
        Path folder = plugin.getDataFolder().toPath();
        Map<String, Map<String, Object>> stores = DataExporter.collect(folder, List.of(dataFolder()), Set.of(id));
        AuthService auth = auth();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("generated", LocalDateTime.now().withNano(0).toString());
        out.put("player", name);
        out.put("uuid", id.toString());
        out.put("account", auth != null && auth.hasAccount(id));
        if (auth != null) {
            out.put("login-history", auth.getLogs(id).stream().map(DataExporter::maskIps).toList());
        }
        out.put("notes", "Your own records only. Passwords, codes and keys are never included; addresses are shortened.");
        out.put("stores", stores);
        Path dir = dataFolder().resolve(DataExporter.EXPORTS_DIR);
        Files.createDirectories(dir);
        Path file = dir.resolve(id + "-" + LocalDate.now() + ".yml");
        new YamlStore(file).save(out);
        return file;
    }

    /** Deletes the player's data. An account holder types the password; everyone else types {@code confirm}. */
    public void delete(Player player, String argument) {
        Translator t = plugin.translator();
        AuthService auth = auth();
        boolean account = auth != null && auth.hasAccount(player.getUniqueId());
        if (argument.isBlank()) {
            Messages.send(player, t, account ? TranslationKey.MYDATA_DELETE_PASSWORD : TranslationKey.MYDATA_DELETE_CONFIRM);
            return;
        }
        if (!account) {
            if (!argument.equalsIgnoreCase("confirm")) {
                Messages.send(player, t, TranslationKey.MYDATA_DELETE_CONFIRM);
                return;
            }
            erase(player);
            return;
        }
        AuthModule.runAsyncAuth(plugin.getServer(), player, () -> auth.verifyPassword(player.getUniqueId(), argument), result -> {
            switch (result) {
                case OK -> erase(player);
                case LOCKED_OUT -> Messages.send(player, t, TranslationKey.AUTH_TOO_MANY_ATTEMPTS,
                        auth.security().checkLock(player.getUniqueId(), AuthModule.address(player)).remainingSeconds());
                default -> Messages.send(player, t, TranslationKey.AUTH_WRONG_PASSWORD);
            }
        });
    }

    private void erase(Player player) {
        plugin.accessAudit().record(player.getName(), "mydata-delete", player.getUniqueId().toString(), "REQUESTED");
        PlayerEraser.erase(plugin, player, player.getUniqueId().toString());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1
                ? SubcommandHandler.matching(List.of("view", "export", "delete"), args.length == 0 ? new String[] {""} : args, 0)
                : List.of();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return false;
    }
}
