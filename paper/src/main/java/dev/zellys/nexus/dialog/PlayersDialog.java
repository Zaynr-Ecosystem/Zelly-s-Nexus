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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.menu.MenuModules;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitModule;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * The players section: the online list, then everything the viewer may do with one player. Every button
 * runs the matching command, so its permission and checks stay in one place.
 */
public final class PlayersDialog {
    static final int PAGE_SIZE = 18;
    private static final String FIELD_TEXT = "text";
    private static final String FIELD_DURATION = "duration";

    /**
     * One thing to do with the target: button id, command permission, command prefix, labels. Order is the
     * button order: everyday actions, then staff actions, destructive ones last.
     */
    enum Action {
        MSG("msg", "msg", "zn toolkit msg %s", TranslationKey.PLAYERS_MSG),
        TPA("tpa", "tpa", "zn toolkit tpa %s", TranslationKey.PLAYERS_TPA),
        INFO("info", "whois", "zn toolkit whois %s", TranslationKey.PLAYERS_INFO),
        SEEN("seen", "seen", "zn toolkit seen %s", TranslationKey.PLAYERS_INFO),
        INVITE("invite", "invite", "zn clans invite %s", TranslationKey.PLAYERS_INVITE),
        TP("tp", "tp", "zn toolkit tp %s", TranslationKey.PLAYERS_TP),
        INVENTORY("inventory", "see", "zn inventory see %s", TranslationKey.PLAYERS_INVENTORY),
        MUTE("mute", "mute", "zn toolkit mute %s", TranslationKey.PLAYERS_MUTE),
        UNMUTE("unmute", "unmute", "zn toolkit unmute %s", TranslationKey.PLAYERS_UNMUTE),
        // "remove" in the id draws them as destructive and places them last.
        KICK("kick_remove", "kick", "zn toolkit kick %s", TranslationKey.PLAYERS_KICK),
        BAN("ban_remove", "ban", "zn ban %s", TranslationKey.PLAYERS_BAN);

        final String id;
        final String node;
        private final String command;
        final TranslationKey label;

        Action(String id, String node, String command, TranslationKey label) {
            this.id = id;
            this.node = node;
            this.command = command;
            this.label = label;
        }

        String command(String target) {
            return String.format(command, target);
        }
    }

    private PlayersDialog() {
    }

    /** What the viewer may do: {@code allowed} per action, one info button, and mute or unmute by the target's state. */
    static @NotNull List<Action> actions(@NotNull Predicate<Action> allowed, boolean muted) {
        List<Action> result = new ArrayList<>();
        for (Action action : Action.values()) {
            if ((action == Action.MUTE && muted) || (action == Action.UNMUTE && !muted)
                    || (action == Action.SEEN && result.contains(Action.INFO))) {
                continue;
            }
            if (allowed.test(action)) {
                result.add(action);
            }
        }
        return result;
    }

    /** The online players the viewer can see, by name. */
    private static List<Player> others(ZellysNexus plugin, Player viewer) {
        return plugin.getServer().getOnlinePlayers().stream()
                .filter(other -> !other.getUniqueId().equals(viewer.getUniqueId()) && viewer.canSee(other))
                .map(Player.class::cast)
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin origin) {
        show(plugin, player, 0, origin);
    }

    private static void show(ZellysNexus plugin, Player player, int page, DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        List<Player> online = others(plugin, player);
        int pages = Math.max(1, (online.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.max(0, Math.min(page, pages - 1));
        List<DialogButton> buttons = new ArrayList<>();
        for (int i = current * PAGE_SIZE; i < Math.min(online.size(), (current + 1) * PAGE_SIZE); i++) {
            String name = online.get(i).getName();
            buttons.add(new DialogButton("player_" + i,
                    Component.text(name, NexusDialogStyles.PASTEL_BLUE),
                    Component.text(t.get(TranslationKey.PLAYERS_OPEN_TIP, "/zn players " + name), NexusDialogStyles.DARK_GRAY),
                    p -> showTarget(plugin, p, name, () -> show(plugin, p, current, origin))));
        }
        if (pages > 1) {
            buttons.add(current > 0
                    ? button(t, "prev", TranslationKey.DIALOG_PREVIOUS, TranslationKey.DIALOG_PREVIOUS_TIP, NexusDialogStyles.SOFT_BLUE,
                            p -> show(plugin, p, current - 1, origin))
                    : button(t, "prev_disabled", TranslationKey.DIALOG_PREVIOUS, TranslationKey.DIALOG_PREVIOUS_TIP, NexusDialogStyles.DARK_GRAY, p -> { }));
            buttons.add(current < pages - 1
                    ? button(t, "next", TranslationKey.DIALOG_NEXT, TranslationKey.DIALOG_NEXT_TIP, NexusDialogStyles.SOFT_BLUE,
                            p -> show(plugin, p, current + 1, origin))
                    : button(t, "next_disabled", TranslationKey.DIALOG_NEXT, TranslationKey.DIALOG_NEXT_TIP, NexusDialogStyles.DARK_GRAY, p -> { }));
        }
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogChrome.breadcrumb(t, TranslationKey.PLAYERS_TITLE));
        body.add(DialogChrome.icon(Material.PLAYER_HEAD, online.isEmpty()
                ? t.get(TranslationKey.PLAYERS_EMPTY)
                : t.get(TranslationKey.PLAYERS_BODY, online.size())));
        DialogButton exit = DialogNavigation.backButton(plugin, origin, p -> {
            if (origin == DialogOrigin.ADMIN_MENU) {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            } else if (origin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });
        bridge.showMultiAction(player, title(t.get(TranslationKey.PLAYERS_TITLE)), body, buttons, exit, 3);
    }

    public static void showTarget(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull String name, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        Player target = plugin.getServer().getPlayerExact(name);
        if (target == null || !player.canSee(target)) {
            Messages.send(player, t, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        String exact = target.getName();
        Runnable self = () -> showTarget(plugin, player, exact, back);
        List<DialogButton> buttons = new ArrayList<>();
        for (Action action : actions(a -> allowed(plugin, player, target, a), muted(target))) {
            TextColor color = action == Action.KICK || action == Action.BAN
                    ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.SOFT_BLUE;
            buttons.add(new DialogButton(action.id,
                    Component.text(t.get(action.label), color),
                    Component.text(t.get(TranslationKey.PLAYERS_COMMAND_TIP, "/" + action.command(exact)), NexusDialogStyles.DARK_GRAY),
                    p -> run(plugin, bridge, p, exact, action, self)));
        }
        List<DialogBodyEntry> body = List.of(
                DialogChrome.breadcrumb(t, TranslationKey.PLAYERS_TITLE),
                DialogChrome.icon(Material.PLAYER_HEAD, t.get(buttons.isEmpty()
                        ? TranslationKey.PLAYERS_NO_ACTIONS : TranslationKey.PLAYERS_TARGET_BODY, exact)));
        DialogButton exit = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run());
        bridge.showMultiAction(player, title(exact), body, buttons, exit, 2);
    }

    private static void run(ZellysNexus plugin, DialogBridge bridge, Player player, String target, Action action, Runnable self) {
        Translator t = plugin.translator();
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> self.run());
        switch (action) {
            case MSG -> bridge.showForm(player, title(t.get(action.label)), List.of(),
                    List.of(new DialogFormField.Text(FIELD_TEXT, Component.text(t.get(TranslationKey.SOCIAL_FIELD_MESSAGE)), "", 200)),
                    Component.text(t.get(TranslationKey.SOCIAL_SUBMIT), NexusDialogStyles.PASTEL_MINT),
                    values -> {
                        String text = SocialDialog.clean(values.text(FIELD_TEXT));
                        if (!text.isEmpty()) {
                            player.performCommand(action.command(target) + " " + text);
                        }
                        self.run();
                    }, back);
            case KICK, BAN -> {
                List<DialogFormField> fields = new ArrayList<>();
                if (action == Action.BAN) {
                    fields.add(new DialogFormField.Text(FIELD_DURATION, Component.text(t.get(TranslationKey.PLAYERS_DURATION)), "", 10));
                }
                fields.add(new DialogFormField.Text(FIELD_TEXT, Component.text(t.get(TranslationKey.PLAYERS_REASON)), "", 120));
                bridge.showForm(player, title(t.get(action.label)), List.of(), fields,
                        Component.text(t.get(action.label), NexusDialogStyles.PASTEL_CORAL),
                        values -> {
                            String command = command(action, target,
                                    action == Action.BAN ? values.text(FIELD_DURATION) : "", values.text(FIELD_TEXT));
                            bridge.showConfirmation(player, title(t.get(action.label)),
                                    List.of(Component.text(t.get(TranslationKey.PLAYERS_CONFIRM, "/" + command), NexusDialogStyles.SOFT_GRAY)),
                                    new DialogButton("confirm_" + action.id,
                                            Component.text(t.get(action.label), NexusDialogStyles.PASTEL_CORAL),
                                            Component.text(t.get(TranslationKey.DIALOG_CONFIRM_IRREVERSIBLE), NexusDialogStyles.DARK_GRAY),
                                            DialogActionGuard.onceClick("players:" + action.id, p -> {
                                                bridge.closeDialog(p);
                                                p.performCommand(command);
                                            })),
                                    back);
                        }, back);
            }
            case MUTE, UNMUTE -> {
                player.performCommand(action.command(target));
                self.run();
            }
            default -> {
                bridge.closeDialog(player);
                player.performCommand(action.command(target));
            }
        }
    }

    /** The command with the optional duration and reason, stripped of anything that could start another one. */
    static @NotNull String command(@NotNull Action action, @NotNull String target, @NotNull String duration, @NotNull String reason) {
        String command = action.command(target);
        for (String part : new String[] {SocialDialog.clean(duration), SocialDialog.clean(reason)}) {
            if (!part.isEmpty()) {
                command += " " + part;
            }
        }
        return command;
    }

    private static boolean allowed(ZellysNexus plugin, Player viewer, Player target, Action action) {
        return switch (action) {
            case INVITE -> {
                ClanService clans = MenuModules.enabled(plugin, "clans") ? plugin.clans() : null;
                ClanService.Clan own = clans == null ? null : clans.clanOf(viewer.getUniqueId());
                yield own != null && clans.isLeader(own, viewer.getUniqueId()) && clans.clanOf(target.getUniqueId()) == null;
            }
            case INVENTORY -> MenuModules.enabled(plugin, "inventory") && InventoryDialog.canUse(viewer, action.node);
            case BAN -> MenuModules.enabled(plugin, "ban") && toolkit(plugin, viewer, action);
            default -> toolkit(plugin, viewer, action);
        };
    }

    private static boolean toolkit(ZellysNexus plugin, Player viewer, Action action) {
        return MenuModules.enabled(plugin, "toolkit") && ToolkitDialog.canUse(viewer, action.node);
    }

    private static boolean muted(Player target) {
        List<DomainCommands> domains = ToolkitModule.activeDomains();
        return domains != null && !domains.isEmpty() && domains.get(0).data().muted.contains(target.getUniqueId());
    }

    private static DialogButton button(Translator t, String id, TranslationKey label, TranslationKey tip, TextColor color,
                                       DialogButton.DialogClickHandler handler) {
        return new DialogButton(id, Component.text(t.get(label), color), Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY), handler);
    }

    private static Component title(String text) {
        return Component.text(text, NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD);
    }
}
