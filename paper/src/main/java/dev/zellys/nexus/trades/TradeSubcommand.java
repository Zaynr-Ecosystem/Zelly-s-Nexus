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
package dev.zellys.nexus.trades;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /zn trade}: the command twin of every trade menu button. */
final class TradeSubcommand implements SubcommandHandler {
    private static final List<String> ACTIONS = List.of(
            "accept", "deny", "cancel", "toggle", "menu", "add", "remove", "money", "ready", "confirm");

    private final TradeService service;

    TradeSubcommand(TradeService service) {
        this.service = service;
    }

    @Override
    public String permission() {
        return TradeService.PERM_USE;
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return sender.hasPermission(TradeService.PERM_USE) || sender.hasPermission(TradeService.PERM_ADMIN);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        String action = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        if (action.equals("log")) {
            log(sender);
            return;
        }
        if (!(sender instanceof Player player)) {
            Messages.send(sender, service.plugin().translator(), TranslationKey.TRADE_USAGE);
            return;
        }
        if (action.equals("menu")) {
            TradeDialog.show(service, player);
            return;
        }
        if (!player.hasPermission(TradeService.PERM_USE)) {
            service.say(player, TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        switch (action) {
            case "accept" -> service.accept(player, null);
            case "deny" -> service.deny(player, null);
            case "cancel" -> service.cancel(player);
            case "toggle" -> service.toggle(player);
            case "add" -> {
                int amount = args.length > 1 ? number(args[1]) : 0;
                if (amount < 0) {
                    service.say(player, TranslationKey.ECONOMY_INVALID_AMOUNT, args[1]);
                } else {
                    service.offer(player, player.getInventory().getHeldItemSlot(), amount);
                }
            }
            case "remove" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("all")) {
                    service.withdrawAll(player);
                } else {
                    service.withdraw(player, player.getInventory().getHeldItemSlot());
                }
            }
            case "money" -> {
                if (args.length < 2) {
                    service.say(player, TranslationKey.TRADE_USAGE);
                } else {
                    service.money(player, args[1]);
                }
            }
            case "ready", "confirm" -> {
                // A typed command refers to the offers as they are now.
                TradeSession<?> session = service.session(player);
                int revision = session == null ? 0 : session.revision();
                if (action.equals("confirm")) {
                    service.confirm(player, revision);
                } else {
                    service.ready(player, revision, args.length < 2 || !args[1].equalsIgnoreCase("off"));
                }
            }
            default -> service.request(player, args[0]);
        }
    }

    /** A positive whole number, or -1. */
    private static int number(String raw) {
        try {
            int value = Integer.parseInt(raw);
            return value > 0 ? value : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void log(CommandSender sender) {
        if (!sender.hasPermission(TradeService.PERM_ADMIN)) {
            Messages.send(sender, service.plugin().translator(), TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        if (sender instanceof Player player) {
            TradeDialog.log(service, player);
            return;
        }
        try {
            List<String> lines = TradeLog.tail(service.logFile(), service.settings().logViewLines());
            if (lines.isEmpty()) {
                Messages.send(sender, service.plugin().translator(), TranslationKey.TRADE_LOG_EMPTY);
            }
            lines.forEach(sender::sendPlainMessage);
        } catch (IOException e) {
            ConsoleLog.warning(service.plugin(), TranslationKey.CONSOLE_TRADES_LOG_READ_FAILED, e.getMessage());
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length <= 1) {
            List<String> out = new ArrayList<>(ACTIONS);
            if (sender.hasPermission(TradeService.PERM_ADMIN)) {
                out.add("log");
            }
            if (sender instanceof Player player) {
                service.nearby(player).forEach(other -> out.add(other.getName()));
            }
            String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            return out.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "remove" -> List.of("all");
            case "ready" -> List.of("off");
            default -> List.of();
        };
    }
}
