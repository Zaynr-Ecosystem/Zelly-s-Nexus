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
package dev.zellys.nexus.clans;

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogChrome;
import dev.zellys.nexus.dialog.DialogFormField;
import dev.zellys.nexus.dialog.DialogFormValues;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogUnavailable;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ClanMenu {
    private static final int MEMBER_BUTTONS_PER_PAGE = 18;
    private static final String FIELD_TARGET = "target";
    private static final String FIELD_CLAN = "clan";
    private static final String FIELD_DESC = "desc";
    private static final String FIELD_NAME = "name";

    private ClanMenu() {
    }

    public static void show(@Nullable ZellysNexus plugin, @NotNull ClanService service, @NotNull Player player, @Nullable Runnable back) {
        DialogBridge bridge = plugin != null ? DialogBridgeFactory.getBridge(plugin, player) : null;
        if (bridge == null) {
            if (plugin != null) {
                DialogUnavailable.notify(plugin, player);
            }
            return;
        }
        ClanService.Clan clan = service.clanOf(player.getUniqueId());
        if (clan == null) {
            showWithoutClan(plugin, bridge, service, player, back);
            return;
        }
        Translator t = plugin.translator();
        Runnable self = () -> show(plugin, service, player, back);
        List<DialogBodyEntry> body = List.of(
                DialogChrome.breadcrumb(t, TranslationKey.DIALOG_ROOT_CLANS),
                DialogChrome.icon(Material.WHITE_BANNER, t.get(TranslationKey.DIALOG_CLAN_DESCRIPTION, orNone(t, clan.description))),
                text(t.get(TranslationKey.DIALOG_CLAN_MEMBERS, clan.members.size()), NexusDialogStyles.PASTEL_GOLD),
                text(t.get(TranslationKey.DIALOG_CLAN_ALLIES, joined(t, clan.allies)), NexusDialogStyles.SOFT_GRAY),
                text(t.get(TranslationKey.DIALOG_CLAN_RIVALS, joined(t, clan.rivals)), NexusDialogStyles.SOFT_GRAY));

        List<DialogButton> actions = new ArrayList<>();
        actions.add(button("members", t, TranslationKey.DIALOG_CLAN_MEMBERS_BUTTON, TranslationKey.DIALOG_CLAN_MEMBERS_DESC, NexusDialogStyles.SOFT_BLUE,
                p -> members(plugin, service, p, 0, self)));
        boolean leader = service.isLeader(clan, player.getUniqueId());
        actions.add(button("home", t, TranslationKey.DIALOG_CLAN_HOME, TranslationKey.DIALOG_CLAN_HOME_DESC, NexusDialogStyles.SOFT_BLUE,
                p -> run(bridge, p, "zn clans home")));
        actions.add(button("stats", t, TranslationKey.DIALOG_CLAN_STATS, TranslationKey.DIALOG_CLAN_STATS_DESC, NexusDialogStyles.SOFT_BLUE,
                p -> run(bridge, p, "zn clans stats")));
        if (leader) {
            actions.add(button("invite", t, TranslationKey.DIALOG_CLAN_INVITE_BTN, TranslationKey.DIALOG_CLAN_INVITE_DESC, NexusDialogStyles.PASTEL_MINT,
                    p -> showInvite(plugin, bridge, service, p, self)));
            actions.add(button("set_home", t, TranslationKey.DIALOG_CLAN_SET_HOME_BTN, TranslationKey.DIALOG_CLAN_SET_HOME_DESC, NexusDialogStyles.PASTEL_MINT,
                    p -> {
                        p.performCommand("zn clans home-set");
                        self.run();
                    }));
            actions.add(button("description", t, TranslationKey.DIALOG_CLAN_DESC_BTN, TranslationKey.DIALOG_CLAN_DESC_BTN_DESC, NexusDialogStyles.PASTEL_MINT,
                    p -> showDescription(plugin, bridge, clan, p, self)));
            actions.add(new DialogButton("clan_color",
                    Component.text(t.get(TranslationKey.CLAN_COLOR_BTN), ClanColors.of(clan)),
                    Component.text(t.get(TranslationKey.CLAN_COLOR_BTN_DESC), NexusDialogStyles.DARK_GRAY),
                    p -> showColor(plugin, service, p, self)));
            String ffState = t.get(clan.friendlyFire ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_DISABLED);
            actions.add(new DialogButton("ff",
                    Component.text(t.get(TranslationKey.DIALOG_CLAN_FF, ffState), clan.friendlyFire ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_CORAL),
                    Component.text(t.get(TranslationKey.DIALOG_CLAN_FF_DESC), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        p.performCommand("zn clans clanff " + (clan.friendlyFire ? "off" : "on"));
                        self.run();
                    }));
        }
        actions.add(button("regroup", t, TranslationKey.DIALOG_CLAN_REGROUP_BTN, TranslationKey.DIALOG_CLAN_REGROUP_DESC, NexusDialogStyles.SOFT_BLUE,
                p -> run(bridge, p, "zn clans regroup")));
        // The owner cannot leave their clan: they get Disband in the same place.
        boolean owns = clan.owner.equals(player.getUniqueId().toString());
        actions.add(button(owns ? "disband" : "leave", t,
                owns ? TranslationKey.DIALOG_CLAN_DISBAND : TranslationKey.DIALOG_CLAN_LEAVE,
                owns ? TranslationKey.DIALOG_CLAN_DISBAND_DESC : TranslationKey.DIALOG_CLAN_LEAVE_DESC, NexusDialogStyles.PASTEL_CORAL,
                p -> showLeaveConfirm(plugin, bridge, clan, p, self, owns)));

        Component title = Component.text(t.get(TranslationKey.DIALOG_CLAN_TITLE, clan.name), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        bridge.showMultiAction(player, title, body, DialogChrome.withSettings(plugin, player, "clans", actions, () -> show(plugin, service, player, back)), exit(plugin, bridge, back), 2);
    }

    private static void showWithoutClan(ZellysNexus plugin, DialogBridge bridge, ClanService service, Player player, @Nullable Runnable back) {
        Translator t = plugin.translator();
        Runnable self = () -> show(plugin, service, player, back);
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogChrome.breadcrumb(t, TranslationKey.DIALOG_ROOT_CLANS));
        body.add(DialogChrome.icon(Material.WHITE_BANNER, t.get(TranslationKey.DIALOG_CLAN_NONE)));
        List<DialogButton> actions = new ArrayList<>();
        String invite = service.pendingInvite(player.getUniqueId());
        if (invite != null) {
            body.add(text(t.get(TranslationKey.DIALOG_CLAN_INVITE, invite), NexusDialogStyles.PASTEL_GOLD));
            actions.add(button("accept", t, TranslationKey.DIALOG_CLAN_ACCEPT, TranslationKey.DIALOG_CLAN_ACCEPT_DESC, NexusDialogStyles.PASTEL_MINT,
                    p -> {
                        p.performCommand("zn clans accept");
                        self.run();
                    }));
        }
        actions.add(button("create", t, TranslationKey.DIALOG_CLAN_CREATE, TranslationKey.DIALOG_CLAN_CREATE_DESC, NexusDialogStyles.PASTEL_MINT,
                p -> bridge.showForm(p,
                        Component.text(t.get(TranslationKey.DIALOG_CLAN_CREATE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD),
                        List.of(DialogChrome.breadcrumb(t, TranslationKey.DIALOG_ROOT_CLANS),
                                DialogChrome.icon(Material.WHITE_BANNER, t.get(TranslationKey.DIALOG_CLAN_CREATE_HINT))),
                        List.of(new DialogFormField.Text(FIELD_NAME, Component.text(t.get(TranslationKey.DIALOG_CLAN_NAME)), "", service.maxNameLength())),
                        Component.text(t.get(TranslationKey.DIALOG_CLAN_CREATE), NexusDialogStyles.PASTEL_MINT),
                        values -> {
                            String command = createCommand(values);
                            if (!command.isEmpty()) {
                                p.performCommand(command);
                            }
                            self.run();
                        },
                        backTo(plugin, self))));
        Component title = Component.text(t.get(TranslationKey.DIALOG_CLAN_NONE_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        bridge.showMultiAction(player, title, body, actions, exit(plugin, bridge, back), 2);
    }

    /** The 16 colour palette: the body shows the current tag, each button previews its colour; hex is optional. */
    public static void showColor(@NotNull ZellysNexus plugin, @NotNull ClanService service, @NotNull Player player,
                                 @Nullable Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        ClanService.Clan clan = service.clanOf(player.getUniqueId());
        if (clan == null || !service.isLeader(clan, player.getUniqueId())) {
            Messages.send(player, t, clan == null ? TranslationKey.CLAN_NOT_MEMBER : TranslationKey.CLAN_NOT_LEADER);
            return;
        }
        Runnable self = () -> showColor(plugin, service, player, back);
        List<DialogButton> actions = new ArrayList<>();
        for (String name : ClanColors.NAMES) {
            net.kyori.adventure.text.format.TextColor color = ClanColors.parse(name);
            String label = (name.equals(clan.color) ? "\u2714 " : "") + t.getRaw("clan.color.name." + name);
            actions.add(new DialogButton("color_" + name, Component.text(label, color),
                    preview(clan, player, color),
                    p -> {
                        p.performCommand("zn clans color " + name);
                        self.run();
                    }));
        }
        actions.add(button("color_hex", t, TranslationKey.CLAN_COLOR_HEX_BTN, TranslationKey.CLAN_COLOR_HEX_FIELD, ClanColors.of(clan),
                p -> bridge.showForm(p,
                        Component.text(t.get(TranslationKey.CLAN_COLOR_HEX_BTN), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD),
                        List.of(),
                        List.of(new DialogFormField.Text("hex", Component.text(t.get(TranslationKey.CLAN_COLOR_HEX_FIELD)),
                                clan.color.startsWith("#") ? clan.color : "#", 7)),
                        Component.text(t.get(TranslationKey.SOCIAL_SUBMIT), NexusDialogStyles.PASTEL_MINT),
                        values -> {
                            String hex = values.text("hex").trim().replaceAll("[^#0-9A-Fa-f]", "");
                            p.performCommand("zn clans color " + (hex.isEmpty() ? "#" : hex));
                            self.run();
                        },
                        backTo(plugin, self))));
        actions.add(button("color_default", t, TranslationKey.CLAN_COLOR_DEFAULT_BTN, TranslationKey.CLAN_COLOR_BTN_DESC, NexusDialogStyles.SOFT_GRAY,
                p -> {
                    p.performCommand("zn clans color default");
                    self.run();
                }));
        List<DialogBodyEntry> body = List.of(
                text(t.get(TranslationKey.CLAN_COLOR_BODY), NexusDialogStyles.SOFT_GRAY),
                DialogBodyEntry.text(preview(clan, player, ClanColors.of(clan))));
        Component title = Component.text(t.get(TranslationKey.CLAN_COLOR_BTN), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        bridge.showMultiAction(player, title, body, actions, exit(plugin, bridge, back), 2);
    }

    private static Component preview(ClanService.Clan clan, Player player, net.kyori.adventure.text.format.TextColor color) {
        return ClanColors.tag("tab.tablist.clan-tag-format", clan.name, color)
                .append(Component.text(player.getName(), net.kyori.adventure.text.format.NamedTextColor.WHITE));
    }

    private static void showInvite(ZellysNexus plugin, DialogBridge bridge, ClanService service, Player player, Runnable back) {
        Translator t = plugin.translator();
        Set<String> inClan = new java.util.HashSet<>();
        List<String> online = new ArrayList<>();
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            online.add(other.getName());
            if (service.clanOf(other.getUniqueId()) != null) {
                inClan.add(other.getName());
            }
        }
        List<String> candidates = inviteCandidates(online, player.getName(), inClan);
        if (candidates.isEmpty()) {
            Messages.send(player, t, TranslationKey.DIALOG_CLAN_INVITE_NOBODY);
            back.run();
            return;
        }
        bridge.showForm(player,
                Component.text(t.get(TranslationKey.DIALOG_CLAN_INVITE_BTN), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD),
                List.of(DialogChrome.breadcrumb(t, TranslationKey.DIALOG_ROOT_CLANS)),
                List.of(dropdown(FIELD_TARGET, t.get(TranslationKey.DIALOG_CLAN_INVITE_INPUT), candidates)),
                Component.text(t.get(TranslationKey.DIALOG_CLAN_INVITE_BTN), NexusDialogStyles.PASTEL_MINT),
                values -> {
                    player.performCommand(inviteCommand(values));
                    back.run();
                },
                backTo(plugin, back));
    }

    private static void showDescription(ZellysNexus plugin, DialogBridge bridge, ClanService.Clan clan, Player player, Runnable back) {
        Translator t = plugin.translator();
        bridge.showForm(player,
                Component.text(t.get(TranslationKey.DIALOG_CLAN_DESC_BTN), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD),
                List.of(DialogChrome.breadcrumb(t, TranslationKey.DIALOG_ROOT_CLANS)),
                List.of(new DialogFormField.Text(FIELD_DESC, Component.text(t.get(TranslationKey.DIALOG_CLAN_DESC_INPUT)),
                        Objects.requireNonNullElse(clan.description, ""), 128)),
                Component.text(t.get(TranslationKey.DIALOG_CLAN_DESC_BTN), NexusDialogStyles.PASTEL_MINT),
                values -> {
                    String command = descriptionCommand(values);
                    if (!command.isEmpty()) {
                        player.performCommand(command);
                    }
                    back.run();
                },
                backTo(plugin, back));
    }

    private static void showLeaveConfirm(ZellysNexus plugin, DialogBridge bridge, ClanService.Clan clan, Player player, Runnable back, boolean disband) {
        Translator t = plugin.translator();
        AtomicBoolean fired = new AtomicBoolean(false);
        DialogButton confirm = new DialogButton(disband ? "confirm_disband" : "confirm_leave",
                Component.text(t.get(disband ? TranslationKey.DIALOG_CLAN_DISBAND_CONFIRM_BTN : TranslationKey.DIALOG_CLAN_LEAVE_CONFIRM_BTN), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.DIALOG_CLAN_CONFIRM_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (fired.compareAndSet(false, true)) {
                        run(bridge, p, disband ? "zn clans disband" : "zn clans leave");
                    }
                });
        bridge.showConfirmation(player,
                Component.text(t.get(disband ? TranslationKey.DIALOG_CLAN_DISBAND : TranslationKey.DIALOG_CLAN_LEAVE), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                List.of(Component.text(t.get(disband ? TranslationKey.DIALOG_CLAN_DISBAND_CONFIRM_BODY : TranslationKey.DIALOG_CLAN_LEAVE_CONFIRM_BODY, clan.name), NexusDialogStyles.SOFT_GRAY)),
                confirm,
                backTo(plugin, back));
    }

    private static void showKickConfirm(ZellysNexus plugin, DialogBridge bridge, String name, Player player, Runnable back) {
        Translator t = plugin.translator();
        AtomicBoolean fired = new AtomicBoolean(false);
        DialogButton confirm = new DialogButton("confirm_kick",
                Component.text(t.get(TranslationKey.DIALOG_CLAN_KICK_CONFIRM_BTN), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.DIALOG_CLAN_CONFIRM_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (fired.compareAndSet(false, true)) {
                        p.performCommand("zn clans kick " + name);
                        back.run();
                    }
                });
        bridge.showConfirmation(player,
                Component.text(t.get(TranslationKey.DIALOG_CLAN_KICK_BTN), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                List.of(Component.text(t.get(TranslationKey.DIALOG_CLAN_KICK_CONFIRM, name), NexusDialogStyles.SOFT_GRAY)),
                confirm,
                backTo(plugin, back));
    }

    public static void members(@NotNull ZellysNexus plugin, @NotNull ClanService service, @NotNull Player player, int page, @Nullable Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        ClanService.Clan clan = service.clanOf(player.getUniqueId());
        if (clan == null) {
            show(plugin, service, player, back);
            return;
        }
        Translator t = plugin.translator();
        boolean isOwner = service.isLeader(clan, player.getUniqueId());
        List<String> ids = clan.members.stream().sorted().toList();
        List<DialogButton> actions = new ArrayList<>();
        List<DialogButton> alone = new ArrayList<>();
        for (String id : ids) {
            String name = ClanSubcommand.MEMBER_ID.matcher(id).matches()
                    ? Objects.requireNonNullElse(Bukkit.getOfflinePlayer(UUID.fromString(id)).getName(), id)
                    : id;
            if (isOwner && !clan.owner.equals(id)) {
                actions.add(new DialogButton("kick_" + name,
                        Component.text(t.get(TranslationKey.DIALOG_CLAN_MEMBER, name, t.get(TranslationKey.DIALOG_CLAN_KICK_BTN)), NexusDialogStyles.PASTEL_CORAL),
                        Component.text(t.get(TranslationKey.DIALOG_CLAN_KICK_DESC), NexusDialogStyles.DARK_GRAY),
                        p -> showKickConfirm(plugin, bridge, name, p, () -> members(plugin, service, p, page, back))));
                boolean muted = clan.muted.contains(id);
                actions.add(button((muted ? "unmute_" : "mute_") + name, t,
                        muted ? TranslationKey.DIALOG_CLAN_UNMUTE_BTN : TranslationKey.DIALOG_CLAN_MUTE_BTN,
                        TranslationKey.DIALOG_CLAN_MUTE_DESC, muted ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_GOLD,
                        name, p -> {
                            p.performCommand((muted ? "zn clans unmute " : "zn clans mute ") + name);
                            members(plugin, service, p, page, back);
                        }));
            } else {
                String rank = clan.owner.equals(id)
                        ? t.get(TranslationKey.DIALOG_CLAN_OWNER)
                        : Objects.requireNonNullElse(clan.memberRanks.get(id), t.get(TranslationKey.STATE_NONE));
                alone.add(new DialogButton("member_" + name,
                        Component.text(t.get(TranslationKey.DIALOG_CLAN_MEMBER, name, rank), NexusDialogStyles.SOFT_GRAY),
                        Component.text(t.get(TranslationKey.DIALOG_CLAN_MEMBER_DESC), NexusDialogStyles.DARK_GRAY), null));
            }
        }
        // Kick and Mute stay in pairs because the single buttons come last.
        actions.addAll(alone);
        int pages = Math.max(1, (actions.size() + MEMBER_BUTTONS_PER_PAGE - 1) / MEMBER_BUTTONS_PER_PAGE);
        int current = Math.max(0, Math.min(page, pages - 1));
        actions = new ArrayList<>(actions.subList(current * MEMBER_BUTTONS_PER_PAGE,
                Math.min(actions.size(), (current + 1) * MEMBER_BUTTONS_PER_PAGE)));
        if (pages > 1) {
            actions.add(current > 0
                    ? button("prev", t, TranslationKey.DIALOG_PREVIOUS, TranslationKey.DIALOG_PREVIOUS_TIP, NexusDialogStyles.SOFT_BLUE,
                            p -> members(plugin, service, p, current - 1, back))
                    : button("prev_disabled", t, TranslationKey.DIALOG_PREVIOUS, null, NexusDialogStyles.DARK_GRAY, p -> { }));
            actions.add(current < pages - 1
                    ? button("next", t, TranslationKey.DIALOG_NEXT, TranslationKey.DIALOG_NEXT_TIP, NexusDialogStyles.SOFT_BLUE,
                            p -> members(plugin, service, p, current + 1, back))
                    : button("next_disabled", t, TranslationKey.DIALOG_NEXT, null, NexusDialogStyles.DARK_GRAY, p -> { }));
        }
        List<DialogBodyEntry> body = List.of(text(t.get(TranslationKey.DIALOG_PAGE, current + 1, pages), NexusDialogStyles.SOFT_GRAY));
        Component title = Component.text(t.get(TranslationKey.DIALOG_CLAN_MEMBERS_TITLE, clan.name), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        bridge.showMultiAction(player, title, body, actions, exit(plugin, bridge,
                current > 0 ? () -> members(plugin, service, player, current - 1, back) : back), 2);
    }

    public static @NotNull List<String> inviteCandidates(@NotNull Collection<String> online, @NotNull String self, @NotNull Set<String> inClan) {
        return online.stream()
                .filter(name -> !name.equalsIgnoreCase(self) && !inClan.contains(name))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    public static @NotNull String inviteCommand(@NotNull DialogFormValues values) {
        return "zn clans invite " + values.choice(FIELD_TARGET);
    }

    public static @NotNull String descriptionCommand(@NotNull DialogFormValues values) {
        String desc = values.text(FIELD_DESC).strip();
        return desc.isEmpty() ? "" : "zn clans description " + desc;
    }

    public static @NotNull String createCommand(@NotNull DialogFormValues values) {
        String name = values.text(FIELD_NAME).strip();
        return name.isEmpty() || name.contains(" ") ? "" : "zn clans create " + name;
    }

    private static DialogFormField.Dropdown dropdown(String key, String label, List<String> names) {
        return new DialogFormField.Dropdown(key, Component.text(label),
                names.stream().map(name -> new DialogFormField.Option(name, Component.text(name))).toList(),
                names.get(0));
    }

    private static DialogButton button(String id, Translator t, TranslationKey label, @Nullable TranslationKey tip, TextColor color,
            DialogButton.DialogClickHandler handler) {
        return new DialogButton(id,
                Component.text(t.get(label), color),
                tip != null ? Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY) : null,
                handler);
    }

    private static DialogButton button(String id, Translator t, TranslationKey label, TranslationKey tip, TextColor color,
            Object argument, DialogButton.DialogClickHandler handler) {
        return new DialogButton(id,
                Component.text(t.get(label, argument), color),
                Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY),
                handler);
    }

    private static DialogButton exit(ZellysNexus plugin, DialogBridge bridge, @Nullable Runnable back) {
        return DialogNavigation.backButton(plugin, back != null ? DialogOrigin.ROOT_MENU : DialogOrigin.NONE, p -> {
            if (back != null) {
                back.run();
            } else {
                bridge.closeDialog(p);
            }
        });
    }

    private static DialogButton backTo(ZellysNexus plugin, Runnable back) {
        return DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run());
    }

    private static void run(DialogBridge bridge, Player player, String command) {
        bridge.closeDialog(player);
        player.performCommand(command);
    }

    private static DialogBodyEntry text(String value, TextColor color) {
        return DialogBodyEntry.text(Component.text(value, color));
    }

    private static String joined(Translator translator, Collection<String> names) {
        return names.isEmpty() ? translator.get(TranslationKey.STATE_NONE) : String.join(", ", names);
    }

    private static String orNone(Translator translator, String value) {
        return value == null || value.isBlank() ? translator.get(TranslationKey.STATE_NONE) : value;
    }
}
