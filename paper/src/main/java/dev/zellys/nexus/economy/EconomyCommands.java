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
package dev.zellys.nexus.economy;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class EconomyCommands {
    public static final String PERM_BALANCE = "zn.economy.balance";
    public static final String PERM_BALANCE_OTHERS = "zn.economy.balance.others";
    public static final String PERM_PAY = "zn.economy.pay";
    public static final String PERM_TOP = "zn.economy.baltop";
    public static final String PERM_ADMIN = "zn.economy.admin";
    private static final List<String> ECO_ACTIONS = List.of("give", "take", "set");

    private final ZellysNexus plugin;
    private final EconomyService service;

    public EconomyCommands(ZellysNexus plugin, EconomyService service) {
        this.plugin = plugin;
        this.service = service;
    }

    private String lang() {
        return plugin.translator().activeLanguage();
    }

    private String money(BigDecimal amount) {
        return service.format(amount, lang());
    }

    private void send(CommandSender to, TranslationKey key, Object... args) {
        Messages.send(to, plugin.translator(), key, args);
    }

    private UUID resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            service.createAccount(online.getUniqueId(), online.getName());
            return online.getUniqueId();
        }
        UUID known = service.findByName(name);
        if (known != null) {
            return known;
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached != null && service.hasAccount(cached.getUniqueId()) ? cached.getUniqueId() : null;
    }

    private Collection<String> names(String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return Bukkit.getOnlinePlayers().stream().map(Player::getName)
            .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(p)).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private String display(UUID id) {
        String name = service.nameOf(id);
        return name != null ? name : id.toString();
    }

    private boolean report(CommandSender sender, EconomyService.Result result, String target) {
        switch (result) {
            case OK -> { return true; }
            case INSUFFICIENT -> send(sender, TranslationKey.ECONOMY_INSUFFICIENT);
            case MAX_BALANCE -> send(sender, TranslationKey.ECONOMY_MAX_BALANCE);
            case NO_ACCOUNT -> send(sender, TranslationKey.ECONOMY_NO_ACCOUNT, target);
            default -> send(sender, TranslationKey.ECONOMY_INVALID_AMOUNT, target);
        }
        return false;
    }

    public SubcommandHandler balance() {
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                CommandSender sender = source.getSender();
                if (args.length > 0 && sender.hasPermission(PERM_BALANCE_OTHERS)) {
                    UUID id = resolve(args[0]);
                    if (id == null) {
                        send(sender, TranslationKey.ECONOMY_NO_ACCOUNT, args[0]);
                        return;
                    }
                    send(sender, TranslationKey.ECONOMY_BALANCE_OTHER, display(id), money(service.balance(id)));
                    return;
                }
                if (!(sender instanceof Player player)) {
                    send(sender, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                if (dev.zellys.nexus.OnlinePlayers.listed(player)) {
                    service.createAccount(player.getUniqueId(), player.getName());
                }
                send(player, TranslationKey.ECONOMY_BALANCE, money(service.balance(player.getUniqueId())));
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return args.length == 1 && source.getSender().hasPermission(PERM_BALANCE_OTHERS) ? names(args[0]) : List.of();
            }

            @Override
            public String permission() {
                return PERM_BALANCE;
            }
        };
    }

    public SubcommandHandler pay() {
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                if (!(source.getSender() instanceof Player player)) {
                    send(source.getSender(), TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                if (args.length < 2) {
                    send(player, TranslationKey.ECONOMY_USAGE_PAY);
                    return;
                }
                pay(player, args[0], args[1]);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return args.length == 1 ? names(args[0]) : List.of();
            }

            @Override
            public String permission() {
                return PERM_PAY;
            }

            @Override
            public boolean allowConsole() {
                return false;
            }
        };
    }

    public void pay(Player player, String targetName, String rawAmount) {
        BigDecimal amount = service.parseAmount(rawAmount);
        if (amount == null) {
            send(player, TranslationKey.ECONOMY_INVALID_AMOUNT, rawAmount);
            return;
        }
        if (amount.compareTo(service.settings().minPay()) < 0) {
            send(player, TranslationKey.ECONOMY_MIN_PAY, money(service.settings().minPay()));
            return;
        }
        if (dev.zellys.nexus.OnlinePlayers.listed(player)) {
            service.createAccount(player.getUniqueId(), player.getName());
        }
        UUID target = resolve(targetName);
        if (target == null) {
            send(player, TranslationKey.ECONOMY_NO_ACCOUNT, targetName);
            return;
        }
        if (target.equals(player.getUniqueId())) {
            send(player, TranslationKey.ECONOMY_SELF);
            return;
        }
        if (!service.acceptsPay(target)) {
            send(player, TranslationKey.ECONOMY_PAY_REFUSED, display(target));
            return;
        }
        if (!report(player, service.transfer(player.getUniqueId(), target, amount), targetName)) {
            return;
        }
        EconomyModule.markDirty();
        send(player, TranslationKey.ECONOMY_PAID, money(amount), display(target));
        Player receiver = Bukkit.getPlayer(target);
        if (receiver != null) {
            send(receiver, TranslationKey.ECONOMY_RECEIVED, money(amount), player.getName());
        }
    }

    public SubcommandHandler payToggle() {
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                if (!(source.getSender() instanceof Player player)) {
                    send(source.getSender(), TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                Boolean wanted = args.length == 0 ? null : switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
                    case "on" -> Boolean.TRUE;
                    case "off" -> Boolean.FALSE;
                    default -> null;
                };
                if (args.length > 0 && wanted == null) {
                    send(player, TranslationKey.ECONOMY_USAGE_PAYTOGGLE);
                    return;
                }
                togglePay(player, wanted);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return args.length == 1 ? SubcommandHandler.matching(List.of("on", "off"), args, 0) : List.of();
            }

            @Override
            public String permission() {
                return PERM_PAY;
            }

            @Override
            public boolean allowConsole() {
                return false;
            }
        };
    }

    public void togglePay(Player player, Boolean wanted) {
        boolean accepts = wanted != null ? wanted : !service.acceptsPay(player.getUniqueId());
        service.setAcceptsPay(player.getUniqueId(), accepts);
        EconomyModule.markDirty();
        send(player, accepts ? TranslationKey.ECONOMY_PAY_ON : TranslationKey.ECONOMY_PAY_OFF);
    }

    public SubcommandHandler baltop() {
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                CommandSender sender = source.getSender();
                List<Map.Entry<UUID, BigDecimal>> top = service.top();
                if (top.isEmpty()) {
                    send(sender, TranslationKey.ECONOMY_TOP_EMPTY);
                    return;
                }
                int size = service.settings().topSize();
                int pages = (top.size() + size - 1) / size;
                int page = 1;
                if (args.length > 0) {
                    try {
                        page = Integer.parseInt(args[0]);
                    } catch (NumberFormatException ignored) {
                        page = 1;
                    }
                }
                page = Math.max(1, Math.min(pages, page));
                send(sender, TranslationKey.ECONOMY_TOP_HEADER, page, pages);
                for (int i = (page - 1) * size; i < Math.min(top.size(), page * size); i++) {
                    send(sender, TranslationKey.ECONOMY_TOP_LINE, i + 1, display(top.get(i).getKey()), money(top.get(i).getValue()));
                }
            }

            @Override
            public String permission() {
                return PERM_TOP;
            }
        };
    }

    public SubcommandHandler eco() {
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                CommandSender sender = source.getSender();
                if (args.length < 3 || !ECO_ACTIONS.contains(args[0].toLowerCase(Locale.ROOT))) {
                    send(sender, TranslationKey.ECONOMY_USAGE_ECO);
                    return;
                }
                UUID id = resolve(args[1]);
                if (id == null) {
                    send(sender, TranslationKey.ECONOMY_NO_ACCOUNT, args[1]);
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                BigDecimal amount = "set".equals(action) ? nonNegative(args[2]) : service.parseAmount(args[2]);
                if (amount == null) {
                    send(sender, TranslationKey.ECONOMY_INVALID_AMOUNT, args[2]);
                    return;
                }
                EconomyService.Result result = switch (action) {
                    case "give" -> service.deposit(id, amount);
                    case "take" -> service.withdraw(id, amount);
                    default -> service.set(id, amount);
                };
                if (report(sender, result, args[1])) {
                    EconomyModule.markDirty();
                    send(sender, TranslationKey.ECONOMY_ADMIN_DONE, display(id), money(service.balance(id)));
                }
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                if (args.length == 1) {
                    return ECO_ACTIONS.stream().filter(a -> a.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
                }
                return args.length == 2 ? names(args[1]) : List.of();
            }

            @Override
            public String permission() {
                return PERM_ADMIN;
            }
        };
    }

    private BigDecimal nonNegative(String raw) {
        BigDecimal value = EconomyService.parse(raw);
        if (value == null || value.signum() < 0) {
            return null;
        }
        return value.setScale(service.settings().decimals(), java.math.RoundingMode.DOWN);
    }

    public SubcommandHandler menu() {
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                if (source.getSender() instanceof Player player) {
                    EconomyDialog.show(plugin, player, service, EconomyCommands.this);
                } else {
                    send(source.getSender(), TranslationKey.CMD_PLAYER_ONLY);
                }
            }

            @Override
            public String permission() {
                return PERM_BALANCE;
            }

            @Override
            public boolean allowConsole() {
                return false;
            }
        };
    }

    /** Verbs grouped under {@code /zn economy}. The old root forms keep working but are hidden from tab and help. */
    public static final List<String> VERBS = List.of("balance", "pay", "paytoggle", "baltop", "eco");

    /** {@code /zn economy [balance|pay|paytoggle|baltop|eco|help]}; bare opens the economy menu. */
    public SubcommandHandler root() {
        final Map<String, SubcommandHandler> subs = new java.util.LinkedHashMap<>();
        subs.put("balance", balance());
        subs.put("pay", pay());
        subs.put("paytoggle", payToggle());
        subs.put("baltop", baltop());
        subs.put("eco", eco());
        final SubcommandHandler menu = menu();
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                if (args.length == 0) {
                    menu.execute(source, args);
                    return;
                }
                String verb = args[0].toLowerCase(Locale.ROOT);
                if (verb.equals("help")) {
                    help(source.getSender());
                    return;
                }
                // "give", "take" and "set" work directly under /zn economy; "eco" stays as their short alias.
                boolean action = ECO_ACTIONS.contains(verb);
                SubcommandHandler sub = subs.get(action ? "eco" : verb);
                if (sub == null) {
                    help(source.getSender());
                    return;
                }
                if (!sub.canUse(source.getSender())) {
                    send(source.getSender(), TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (!sub.allowConsole() && !(source.getSender() instanceof Player)) {
                    send(source.getSender(), TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                sub.execute(source, action ? args : java.util.Arrays.copyOfRange(args, 1, args.length));
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                if (args.length <= 1) {
                    String prefix = args.length == 1 ? args[0].toLowerCase(Locale.ROOT) : "";
                    java.util.List<String> out = new java.util.ArrayList<>();
                    for (Map.Entry<String, SubcommandHandler> e : subs.entrySet()) {
                        if (e.getValue().canUse(source.getSender())) {
                            for (String shown : e.getKey().equals("eco") ? ECO_ACTIONS : List.of(e.getKey())) {
                                if (shown.startsWith(prefix)) {
                                    out.add(shown);
                                }
                            }
                        }
                    }
                    if ("help".startsWith(prefix)) {
                        out.add("help");
                    }
                    return out;
                }
                String verb = args[0].toLowerCase(Locale.ROOT);
                boolean action = ECO_ACTIONS.contains(verb);
                SubcommandHandler sub = subs.get(action ? "eco" : verb);
                return sub == null || !sub.canUse(source.getSender()) ? List.of()
                        : sub.suggest(source, action ? args : java.util.Arrays.copyOfRange(args, 1, args.length));
            }

            @Override
            public String permission() {
                return PERM_BALANCE;
            }
        };
    }

    private void help(CommandSender to) {
        var t = plugin.translator();
        to.sendMessage(dev.zellys.nexus.text.Messages.prefixed(
                net.kyori.adventure.text.Component.text(t.getHelp("economy_help_title"), net.kyori.adventure.text.format.TextColor.color(0xF2F2F2))));
        for (String verb : VERBS) {
            String usage = t.getHelp("economy_usage_" + verb);
            if (!usage.isBlank()) {
                to.sendMessage(net.kyori.adventure.text.Component.text(" " + usage, net.kyori.adventure.text.format.TextColor.color(0x8FEDB7)));
            }
        }
    }
}
