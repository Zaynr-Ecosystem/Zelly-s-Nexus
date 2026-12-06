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
package dev.zellys.nexus.servercontrol;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ServerControlSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final ServerControlService service;

    public ServerControlSubcommand(ZellysNexus plugin, ServerControlService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        Translator t = plugin.translator();

        if (args.length == 0) {
            if (sender instanceof Player player) {
                openMenu(player);
            } else {
                Messages.send(sender, t, TranslationKey.SERVERCONTROL_STATUS, service.state().name(), service.remainingSeconds());
            }
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "menu" -> {
                if (sender instanceof Player player) {
                    openMenu(player);
                } else {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            case "stop" -> {
                int seconds = parseSeconds(args, 1, service.defaultDelaySeconds());
                String reason = parseReason(args, 2, t.get(TranslationKey.SERVERCONTROL_DEFAULT_REASON));
                boolean started = service.startCountdown(false, seconds, reason, sender);
                if (started) {
                    Messages.send(sender, t, TranslationKey.SERVERCONTROL_STOPPING, seconds, reason);
                } else {
                    Messages.send(sender, t, TranslationKey.SERVERCONTROL_ALREADY_ACTIVE, service.remainingSeconds());
                }
            }
            case "restart" -> {
                int seconds = parseSeconds(args, 1, service.defaultDelaySeconds());
                String reason = parseReason(args, 2, t.get(TranslationKey.SERVERCONTROL_DEFAULT_RESTART_REASON));
                boolean started = service.startCountdown(true, seconds, reason, sender);
                if (started) {
                    Messages.send(sender, t, TranslationKey.SERVERCONTROL_RESTARTING, seconds, reason);
                } else {
                    Messages.send(sender, t, TranslationKey.SERVERCONTROL_ALREADY_ACTIVE, service.remainingSeconds());
                }
            }
            case "cancel" -> {
                boolean cancelled = service.cancelCountdown();
                if (cancelled) {
                    Messages.send(sender, t, TranslationKey.SERVERCONTROL_CANCELLED);
                } else {
                    Messages.send(sender, t, TranslationKey.SERVERCONTROL_NO_COUNTDOWN);
                }
            }
            case "status" -> {
                String text = service.isCountdownActive()
                        ? t.get(TranslationKey.SERVERCONTROL_STATUS, service.state().name(), service.remainingSeconds())
                        : t.get(TranslationKey.SERVERCONTROL_STATUS_IDLE);
                sender.sendMessage(text);
            }
            default -> Messages.send(sender, t, TranslationKey.CMD_UNKNOWN_SUB, sub);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            return SubcommandHandler.matching(List.of("stop", "restart", "cancel", "status", "menu"), args, 0);
        }
        if (args.length == 2 && ("stop".equalsIgnoreCase(args[0]) || "restart".equalsIgnoreCase(args[0]))) {
            return SubcommandHandler.matching(List.of("10", "30", "60", "120"), args, 1);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.admin.owner";
    }

    private void openMenu(Player player) {
        ServerControlDialog.show(plugin, player, service, DialogOrigin.NONE);
    }

    private int parseSeconds(String[] args, int index, int fallback) {
        if (args.length > index) {
            try {
                return Math.max(1, Integer.parseInt(args[index]));
            } catch (NumberFormatException e) { return fallback; }
        }
        return fallback;
    }

    private String parseReason(String[] args, int startIndex, String fallback) {
        if (args.length > startIndex) {
            StringBuilder sb = new StringBuilder();
            for (int i = startIndex; i < args.length; i++) {
                if (!sb.isEmpty()) sb.append(" ");
                sb.append(args[i]);
            }
            return sb.toString();
        }
        return fallback;
    }
}
