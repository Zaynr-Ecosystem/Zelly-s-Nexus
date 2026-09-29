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
package dev.zellys.nexus.antibot;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.entity.Player;

public final class AntibotMenu {
    private AntibotMenu() {
    }

    public static void show(Translator translator, AntibotService service, Player player) {
        List<PaperDialogs.Button> buttons = new ArrayList<>();

        buttons.add(PaperDialogs.toggle(translator, TranslationKey.DIALOG_ANTIBOT_PANIC_TOGGLE, service.isPanic(), view -> {
            service.setPanic(!service.isPanic());
            show(translator, service, player);
        }));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ANTIBOT_BLOCKED_TITLE, DialogPalette.SOFT_BLUE),
                view -> showBlocked(translator, service, player, 0)));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ANTIBOT_ADD_IP_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String ip = Objects.requireNonNullElse(view.getText("ip"), "").strip();
                    if (!ip.isEmpty()) {
                        service.block(ip);
                    }
                    show(translator, service, player);
                }));

        buttons.add(PaperDialogs.Button.blank());
        buttons.add(PaperDialogs.close(translator));
        buttons.add(PaperDialogs.Button.blank());

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_ANTIBOT_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_ANTIBOT_STATUS_BODY,
                        service.connectionRate(), service.blockedCount(), service.isPanic() ? translator.get(TranslationKey.STATE_ENABLED) : translator.get(TranslationKey.STATE_DISABLED))),
                List.of(DialogInput.text("ip", PaperDialogs.label(translator, TranslationKey.DIALOG_ANTIBOT_IP_INPUT, DialogPalette.SOFT_BLUE)).maxLength(45).build()),
                buttons,
                PaperDialogs.COLUMNS);
    }

    public static void showBlocked(Translator translator, AntibotService service, Player player, int page) {
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (String ip : service.blocked()) {
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_CLAN_MEMBER, DialogPalette.PASTEL_CORAL, ip, translator.get(TranslationKey.DIALOG_ANTIBOT_UNBLOCK_BTN)),
                    view -> {
                        service.unblock(ip);
                        showBlocked(translator, service, player, page);
                    }));
        }

        int pages = PaperDialogs.pages(entries.size());
        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_ANTIBOT_BLOCKED_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_PAGE, Math.min(page, pages - 1) + 1, pages)),
                List.of(),
                PaperDialogs.page(translator, entries, page,
                        new PaperDialogs.Button(PaperDialogs.label(translator, TranslationKey.DIALOG_BACK, DialogPalette.TEXT_WHITE),
                                view -> show(translator, service, player)),
                        next -> showBlocked(translator, service, player, next)),
                PaperDialogs.COLUMNS);
    }
}
