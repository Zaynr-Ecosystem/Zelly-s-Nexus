/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.clans;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogPager;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class ClanMenu {
    private ClanMenu() {
    }

    public static void show(Translator translator, ClanService service, Player player) {
        show(translator, service, player, null);
    }

    public static void show(Translator translator, ClanService service, Player player, @Nullable Runnable back) {
        ClanService.Clan clan = service.clanOf(player.getUniqueId());
        if (clan == null) {
            showWithoutClan(translator, service, player, back);
            return;
        }

        Runnable self = () -> show(translator, service, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_CLAN_TITLE, clan.name)
                .header(TranslationKey.DIALOG_CLAN_DESCRIPTION, orNone(translator, clan.description))
                .body(DialogBody.plainMessage(Component.text(translator.get(TranslationKey.DIALOG_CLAN_MEMBERS, clan.members.size()), TextColor.color(DialogPalette.TEXT_WHITE))))
                .body(DialogBody.plainMessage(Component.text(translator.get(TranslationKey.DIALOG_CLAN_ALLIES, joined(translator, clan.allies)), TextColor.color(DialogPalette.TEXT_WHITE))))
                .body(DialogBody.plainMessage(Component.text(translator.get(TranslationKey.DIALOG_CLAN_RIVALS, joined(translator, clan.rivals)), TextColor.color(DialogPalette.TEXT_WHITE))))
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBERS_BUTTON, DialogPalette.SOFT_BLUE),
                view -> members(translator, service, player, 0, self)));
        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_HOME, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn clans home")));
        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_STATS, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn clans stats")));

        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_INVITE_BTN, DialogPalette.PASTEL_MINT),
                view -> showInvite(translator, service, player, self)));
        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_SET_HOME_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    player.performCommand("zn clans home-set");
                    show(translator, service, player, back);
                }));
        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_DESC_BTN, DialogPalette.PASTEL_MINT),
                view -> showDescription(translator, service, player, self)));

        screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_CLAN_FF, clan.friendlyFire, view -> {
            player.performCommand("zn clans clanff " + (clan.friendlyFire ? "off" : "on"));
            show(translator, service, player, back);
        }));
        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_REGROUP_BTN, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn clans regroup")));
        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_WAR_BTN, DialogPalette.PASTEL_CORAL),
                view -> showWar(translator, service, player, self)));

        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_LEAVE, DialogPalette.PASTEL_CORAL),
                view -> player.performCommand("zn clans leave")));

        screen.back(back);
        screen.open(player);
    }

    private static void showWithoutClan(Translator translator, ClanService service, Player player, @Nullable Runnable back) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_CLAN_NONE_TITLE)
                .header(TranslationKey.DIALOG_CLAN_NONE)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("name", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_NAME, DialogPalette.SOFT_BLUE)).maxLength(service.maxNameLength()).build());

        String invite = service.pendingInvite(player.getUniqueId());
        if (invite != null) {
            screen.body(DialogBody.plainMessage(Component.text(translator.get(TranslationKey.DIALOG_CLAN_INVITE, invite), TextColor.color(DialogPalette.PASTEL_GOLD))));
            screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_ACCEPT, DialogPalette.PASTEL_MINT), view -> {
                player.performCommand("zn clans accept");
                show(translator, service, player, back);
            }));
        }

        screen.button(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_CREATE, DialogPalette.PASTEL_MINT), view -> {
            String name = Objects.requireNonNullElse(view.getText("name"), "").strip();
            if (!name.isEmpty() && !name.contains(" ")) {
                player.performCommand("zn clans create " + name);
            }
            show(translator, service, player, back);
        }));

        screen.back(back);
        screen.open(player);
    }

    private static void showInvite(Translator translator, ClanService service, Player player, @Nullable Runnable back) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_INVITE_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                    if (!target.isEmpty()) {
                        player.performCommand("zn clans invite " + target);
                    }
                    if (back != null) {
                        back.run();
                    }
                });

        DialogScreen.create(translator, TranslationKey.DIALOG_CLAN_INVITE_BTN)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("target", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_INVITE_INPUT, DialogPalette.SOFT_BLUE)).maxLength(32).build())
                .button(submit)
                .back(back, TranslationKey.DIALOG_CLAN_TITLE)
                .open(player);
    }

    private static void showDescription(Translator translator, ClanService service, Player player, @Nullable Runnable back) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_DESC_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String desc = Objects.requireNonNullElse(view.getText("desc"), "").strip();
                    if (!desc.isEmpty()) {
                        player.performCommand("zn clans description " + desc);
                    }
                    if (back != null) {
                        back.run();
                    }
                });

        DialogScreen.create(translator, TranslationKey.DIALOG_CLAN_DESC_BTN)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("desc", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_DESC_INPUT, DialogPalette.SOFT_BLUE)).maxLength(128).build())
                .button(submit)
                .back(back, TranslationKey.DIALOG_CLAN_TITLE)
                .open(player);
    }

    private static void showWar(Translator translator, ClanService service, Player player, @Nullable Runnable back) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_WAR_BTN, DialogPalette.PASTEL_CORAL),
                view -> {
                    String targetClan = Objects.requireNonNullElse(view.getText("clan"), "").strip();
                    if (!targetClan.isEmpty()) {
                        player.performCommand("zn clans war " + targetClan);
                    }
                    if (back != null) {
                        back.run();
                    }
                });

        DialogScreen.create(translator, TranslationKey.DIALOG_CLAN_WAR_BTN)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("clan", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_NAME, DialogPalette.SOFT_BLUE)).maxLength(32).build())
                .button(submit)
                .back(back, TranslationKey.DIALOG_CLAN_TITLE)
                .open(player);
    }

    static void members(Translator translator, ClanService service, Player player, int page) {
        members(translator, service, player, page, null);
    }

    static void members(Translator translator, ClanService service, Player player, int page, @Nullable Runnable back) {
        ClanService.Clan clan = service.clanOf(player.getUniqueId());
        if (clan == null) {
            show(translator, service, player, back);
            return;
        }
        boolean isOwner = clan.owner.equals(player.getUniqueId().toString());
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String id : clan.members.stream().sorted().toList()) {
            String name = ClanSubcommand.MEMBER_ID.matcher(id).matches()
                    ? Objects.requireNonNullElse(Bukkit.getOfflinePlayer(UUID.fromString(id)).getName(), id)
                    : id;
            String rank = clan.owner.equals(id)
                    ? translator.get(TranslationKey.DIALOG_CLAN_OWNER)
                    : Objects.requireNonNullElse(clan.memberRanks.get(id), translator.get(TranslationKey.STATE_NONE));
            if (isOwner && !clan.owner.equals(id)) {
                entries.add(new PaperDialogs.Button(
                        PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, name, translator.get(TranslationKey.DIALOG_CLAN_KICK_BTN)),
                        view -> {
                            player.performCommand("zn clans kick " + name);
                            members(translator, service, player, page, back);
                        }));
            } else {
                entries.add(PaperDialogs.Button.idle(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, name, rank)));
            }
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_CLAN_MEMBERS_TITLE, clan.name), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                null,
                entries,
                page,
                back,
                TranslationKey.DIALOG_CLAN_TITLE,
                next -> members(translator, service, player, next, back)
        );
    }

    private static String joined(Translator translator, Collection<String> names) {
        return names.isEmpty() ? translator.get(TranslationKey.STATE_NONE) : String.join(", ", names);
    }

    private static String orNone(Translator translator, String value) {
        return value == null || value.isBlank() ? translator.get(TranslationKey.STATE_NONE) : value;
    }
}
