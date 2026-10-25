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
package dev.zellys.nexus.antibot;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.dialog.DialogPager;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class AntibotMenu {
    private AntibotMenu() {
    }

    public static void show(Translator translator, AntibotService service, Player player) {
        show(translator, service, player, null);
    }

    public static void show(Translator translator, AntibotService service, Player player, @Nullable Runnable back) {
        Runnable self = () -> show(translator, service, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_ANTIBOT_TITLE)
                .header(TranslationKey.DIALOG_ANTIBOT_STATUS_BODY,
                        service.connectionRate(), service.blockedCount(), service.isPanic() ? translator.get(TranslationKey.STATE_ENABLED) : translator.get(TranslationKey.STATE_DISABLED))
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("ip", PaperDialogs.label(translator, TranslationKey.DIALOG_ANTIBOT_IP_INPUT, DialogPalette.SOFT_BLUE)).maxLength(45).build());

        screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_ANTIBOT_PANIC_TOGGLE, service.isPanic(), view -> {
            if (allowed(translator, player)) {
                service.setPanic(!service.isPanic());
            }
            show(translator, service, player, back);
        }));

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ANTIBOT_BLOCKED_TITLE, DialogPalette.SOFT_BLUE),
                view -> showBlocked(translator, service, player, 0, self)));

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ANTIBOT_ADD_IP_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String ip = Objects.requireNonNullElse(view.getText("ip"), "").strip();
                    if (!ip.isEmpty() && allowed(translator, player)) {
                        service.block(ip);
                    }
                    show(translator, service, player, back);
                }));

        screen.back(back);
        screen.open(player);
    }

    private static boolean allowed(Translator translator, Player player) {
        SubcommandHandler command = AntibotModule.getCommand();
        if (command != null && command.canUse(player)) {
            return true;
        }
        player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
        return false;
    }

    public static void showBlocked(Translator translator, AntibotService service, Player player, int page) {
        showBlocked(translator, service, player, page, null);
    }

    public static void showBlocked(Translator translator, AntibotService service, Player player, int page, @Nullable Runnable back) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String ip : service.blocked()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.PASTEL_CORAL, ip, translator.get(TranslationKey.DIALOG_ANTIBOT_UNBLOCK_BTN)),
                    view -> {
                        if (allowed(translator, player)) {
                            service.unblock(ip);
                        }
                        showBlocked(translator, service, player, page, back);
                    }));
        }

        DialogPager.show(
                player,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_ANTIBOT_BLOCKED_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                null,
                TranslationKey.ANTIBOT_LIST_EMPTY,
                entries,
                page,
                back,
                TranslationKey.DIALOG_ANTIBOT_TITLE,
                next -> showBlocked(translator, service, player, next, back)
        );
    }
}
