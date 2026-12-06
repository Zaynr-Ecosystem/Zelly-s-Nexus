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
package dev.zellys.nexus.screens;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /zn screens}: command parity for the Disconnect Screens menu. */
public final class ScreensCommand implements SubcommandHandler {
    private static final List<String> VERBS = List.of("list", "preview", "edit", "set", "reset", "link", "date", "toggle");

    private final ZellysNexus plugin;

    public ScreensCommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public String permission() {
        return ScreensService.PERMISSION;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (!sender.hasPermission(ScreensService.PERMISSION)) {
            send(sender, TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        if (args.length == 0) {
            if (sender instanceof Player player) {
                ScreensDialog.show(plugin, player, DialogOrigin.NONE);
            } else {
                list(sender);
            }
            return;
        }
        String verb = args[0].toLowerCase(Locale.ROOT);
        String[] rest = Arrays.copyOfRange(args, 1, args.length);
        switch (verb) {
            case "list" -> list(sender);
            case "preview", "edit", "set", "reset" -> screen(sender, verb, rest);
            case "link" -> link(sender, rest);
            case "date" -> date(sender, String.join(" ", rest));
            case "toggle" -> toggle(sender, rest);
            default -> send(sender, TranslationKey.SCREENS_USAGE);
        }
    }

    private void screen(CommandSender sender, String verb, String[] args) {
        if (args.length == 0) {
            send(sender, TranslationKey.SCREENS_USAGE);
            return;
        }
        ScreenKind kind = ScreenKind.byId(args[0]);
        if (kind == null) {
            send(sender, TranslationKey.SCREENS_UNKNOWN, args[0],
                    String.join(", ", Stream.of(ScreenKind.values()).map(ScreenKind::id).toList()));
            return;
        }
        ScreensService screens = plugin.screens();
        String name = plugin.translator().get(kind.title());
        switch (verb) {
            case "preview" -> {
                if (sender instanceof Player player) {
                    ScreensDialog.showPreview(plugin, player, kind, DialogOrigin.NONE);
                } else {
                    send(sender, TranslationKey.SCREENS_PREVIEW_TITLE, name);
                    sender.sendMessage(screens.preview(kind, sender.getName()));
                }
            }
            case "edit" -> {
                if (sender instanceof Player player) {
                    ScreensDialog.showEditor(plugin, player, kind, DialogOrigin.NONE);
                } else {
                    send(sender, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            case "set" -> {
                String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                if (text.isBlank()) {
                    send(sender, TranslationKey.SCREENS_USAGE);
                } else if (screens.setTemplate(kind, text)) {
                    send(sender, TranslationKey.SCREENS_SAVED, name);
                } else {
                    send(sender, TranslationKey.SCREENS_TOO_LONG, ScreensService.MAX_LINES, ScreensService.MAX_LENGTH);
                }
            }
            default -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("-y")) {
                    screens.reset(kind);
                    send(sender, TranslationKey.SCREENS_RESET, name);
                } else {
                    String command = "/zn screens reset " + kind.id() + " -y";
                    send(sender, TranslationKey.SCREENS_RESET_CONFIRM, name);
                    sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.SCREENS_RESET_CLICK)
                            .clickEvent(ClickEvent.runCommand(command)));
                }
            }
        }
    }

    private void list(CommandSender sender) {
        Translator t = plugin.translator();
        send(sender, TranslationKey.SCREENS_LIST_HEADER);
        for (ScreenKind kind : ScreenKind.values()) {
            send(sender, TranslationKey.SCREENS_LIST_ENTRY, kind.id(), t.get(kind.title()),
                    t.get(plugin.screens().isCustom(kind) ? TranslationKey.SCREENS_CUSTOM : TranslationKey.SCREENS_DEFAULT));
        }
    }

    private void link(CommandSender sender, String[] args) {
        String link = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        if (args.length != 2 || !ScreenSettings.LINKS.contains(link)) {
            send(sender, TranslationKey.SCREENS_USAGE);
            return;
        }
        plugin.screens().setLink(link, args[1]);
        String saved = plugin.screens().settings().link(link);
        if (saved.isBlank()) {
            send(sender, TranslationKey.SCREENS_LINK_CLEARED, link);
        } else {
            send(sender, TranslationKey.SCREENS_LINK_SET, link, saved);
        }
    }

    private void date(CommandSender sender, String pattern) {
        if (pattern.isBlank()) {
            send(sender, TranslationKey.SCREENS_USAGE);
        } else if (plugin.screens().setDateFormat(pattern)) {
            send(sender, TranslationKey.SCREENS_DATE_SET, pattern);
        } else {
            send(sender, TranslationKey.SCREENS_DATE_INVALID, pattern);
        }
    }

    private void toggle(CommandSender sender, String[] args) {
        String name = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        boolean maintenance = name.equals("maintenance");
        String state = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (!maintenance && !name.equals("enabled") || !List.of("", "on", "off").contains(state)) {
            send(sender, TranslationKey.SCREENS_USAGE);
            return;
        }
        ScreensService screens = plugin.screens();
        boolean current = maintenance ? screens.settings().maintenanceMode() : screens.settings().enabled();
        boolean target = state.isEmpty() ? !current : state.equals("on");
        if (maintenance) {
            screens.setMaintenanceMode(target);
        } else {
            screens.setEnabled(target);
        }
        send(sender, target ? TranslationKey.SCREENS_TOGGLE_ON : TranslationKey.SCREENS_TOGGLE_OFF,
                plugin.translator().get(maintenance ? TranslationKey.MENU_SCREENS_MAINTENANCE : TranslationKey.MENU_SCREENS_ENABLED));
    }

    private void send(CommandSender sender, TranslationKey key, Object... args) {
        Messages.send(sender, plugin.translator(), key, args);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return matching(VERBS.stream(), args.length == 0 ? "" : args[0]);
        }
        String verb = args[0].toLowerCase(Locale.ROOT);
        Stream<String> options = switch (verb) {
            case "preview", "edit", "set", "reset" -> args.length == 2
                    ? Stream.of(ScreenKind.values()).map(ScreenKind::id) : Stream.empty();
            case "link" -> args.length == 2 ? ScreenSettings.LINKS.stream()
                    : args.length == 3 ? Stream.of("clear", "https://") : Stream.empty();
            case "toggle" -> args.length == 2 ? Stream.of("enabled", "maintenance")
                    : args.length == 3 ? Stream.of("on", "off") : Stream.empty();
            default -> Stream.empty();
        };
        return matching(options, args[args.length - 1]);
    }

    private static List<String> matching(Stream<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.filter(option -> option.startsWith(prefix)).toList();
    }
}
