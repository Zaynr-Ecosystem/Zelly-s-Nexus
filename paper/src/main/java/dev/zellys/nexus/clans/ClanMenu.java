/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

final class ClanMenu {
    private static final int NAME_LENGTH = 32;

    private ClanMenu() {
    }

    static void show(Translator translator, ClanService service, Player player) {
        ClanService.Clan clan = service.clanOf(player.getUniqueId());
        if (clan == null) {
            showWithoutClan(translator, service, player);
            return;
        }
        List<DialogBody> body = List.of(
                PaperDialogs.text(translator, TranslationKey.DIALOG_CLAN_DESCRIPTION, orNone(translator, clan.description)),
                PaperDialogs.text(translator, TranslationKey.DIALOG_CLAN_MEMBERS, clan.members.size()),
                PaperDialogs.text(translator, TranslationKey.DIALOG_CLAN_ALLIES, joined(translator, clan.allies)),
                PaperDialogs.text(translator, TranslationKey.DIALOG_CLAN_RIVALS, joined(translator, clan.rivals)));

        List<PaperDialogs.Button> buttons = new ArrayList<>();
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBERS_BUTTON, DialogPalette.SOFT_BLUE),
                view -> members(translator, service, player, 0)));
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_HOME, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn clans home")));
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_STATS, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn clans stats")));

        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_INVITE_BTN, DialogPalette.PASTEL_MINT),
                view -> showInvite(translator, service, player)));
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_SET_HOME_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    player.performCommand("zn clans home-set");
                    show(translator, service, player);
                }));
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_DESC_BTN, DialogPalette.PASTEL_MINT),
                view -> showDescription(translator, service, player)));

        buttons.add(PaperDialogs.toggle(translator, TranslationKey.DIALOG_CLAN_FF, clan.friendlyFire, view -> {
            player.performCommand("zn clans clanff " + (clan.friendlyFire ? "off" : "on"));
            show(translator, service, player);
        }));
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_REGROUP_BTN, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn clans regroup")));
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_WAR_BTN, DialogPalette.PASTEL_CORAL),
                view -> showWar(translator, service, player)));

        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_LEAVE, DialogPalette.PASTEL_CORAL),
                view -> player.performCommand("zn clans leave")));
        buttons.add(PaperDialogs.Button.blank());
        buttons.add(PaperDialogs.close(translator));

        PaperDialogs.open(player, PaperDialogs.title(translator, TranslationKey.DIALOG_CLAN_TITLE, clan.name),
                body, List.of(), buttons, PaperDialogs.COLUMNS);
    }

    private static void showWithoutClan(Translator translator, ClanService service, Player player) {
        List<DialogBody> body = new ArrayList<>();
        body.add(PaperDialogs.text(translator, TranslationKey.DIALOG_CLAN_NONE));
        List<PaperDialogs.Button> buttons = new ArrayList<>();
        String invite = service.pendingInvite(player.getUniqueId());
        if (invite != null) {
            body.add(PaperDialogs.text(translator, TranslationKey.DIALOG_CLAN_INVITE, invite));
            buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_ACCEPT, DialogPalette.PASTEL_MINT), view -> {
                player.performCommand("zn clans accept");
                show(translator, service, player);
            }));
        }
        buttons.add(new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_CREATE, DialogPalette.PASTEL_MINT), view -> {
            String name = Objects.requireNonNullElse(view.getText("name"), "").strip();
            if (!name.isEmpty() && !name.contains(" ")) {
                player.performCommand("zn clans create " + name);
            }
            show(translator, service, player);
        }));
        buttons.add(PaperDialogs.close(translator));
        PaperDialogs.open(player, PaperDialogs.title(translator, TranslationKey.DIALOG_CLAN_NONE_TITLE), body,
                List.of(DialogInput.text("name", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_NAME, DialogPalette.SOFT_BLUE))
                        .maxLength(NAME_LENGTH).build()),
                buttons, buttons.size());
    }

    private static void showInvite(Translator translator, ClanService service, Player player) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_INVITE_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                    if (!target.isEmpty()) {
                        player.performCommand("zn clans invite " + target);
                    }
                    show(translator, service, player);
                });

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_CLAN_INVITE_BTN),
                List.of(),
                List.of(DialogInput.text("target", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_INVITE_INPUT, DialogPalette.SOFT_BLUE)).maxLength(32).build()),
                List.of(submit, PaperDialogs.close(translator)),
                2);
    }

    private static void showDescription(Translator translator, ClanService service, Player player) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_DESC_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String desc = Objects.requireNonNullElse(view.getText("desc"), "").strip();
                    if (!desc.isEmpty()) {
                        player.performCommand("zn clans description " + desc);
                    }
                    show(translator, service, player);
                });

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_CLAN_DESC_BTN),
                List.of(),
                List.of(DialogInput.text("desc", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_DESC_INPUT, DialogPalette.SOFT_BLUE)).maxLength(128).build()),
                List.of(submit, PaperDialogs.close(translator)),
                2);
    }

    private static void showWar(Translator translator, ClanService service, Player player) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_WAR_BTN, DialogPalette.PASTEL_CORAL),
                view -> {
                    String targetClan = Objects.requireNonNullElse(view.getText("clan"), "").strip();
                    if (!targetClan.isEmpty()) {
                        player.performCommand("zn clans war " + targetClan);
                    }
                    show(translator, service, player);
                });

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_CLAN_WAR_BTN),
                List.of(),
                List.of(DialogInput.text("clan", PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_NAME, DialogPalette.SOFT_BLUE)).maxLength(32).build()),
                List.of(submit, PaperDialogs.close(translator)),
                2);
    }

    static void members(Translator translator, ClanService service, Player player, int page) {
        ClanService.Clan clan = service.clanOf(player.getUniqueId());
        if (clan == null) {
            show(translator, service, player);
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
                            members(translator, service, player, page);
                        }));
            } else {
                entries.add(PaperDialogs.Button.idle(PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.TEXT_WHITE, name, rank)));
            }
        }
        int pages = PaperDialogs.pages(entries.size());
        PaperDialogs.open(player, PaperDialogs.title(translator, TranslationKey.DIALOG_CLAN_MEMBERS_TITLE, clan.name),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_PAGE, Math.min(page, pages - 1) + 1, pages)),
                List.of(),
                PaperDialogs.page(translator, entries, page,
                        new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                                view -> show(translator, service, player)),
                        next -> members(translator, service, player, next)),
                PaperDialogs.COLUMNS);
    }

    private static String joined(Translator translator, Collection<String> names) {
        return names.isEmpty() ? translator.get(TranslationKey.STATE_NONE) : String.join(", ", names);
    }

    private static String orNone(Translator translator, String value) {
        return value == null || value.isBlank() ? translator.get(TranslationKey.STATE_NONE) : value;
    }
}
