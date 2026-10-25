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
package dev.zellys.nexus.inventory;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogPager;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class RollbackMenu {
    private RollbackMenu() {
    }

    public static void show(Translator translator, Player viewer, int page) {
        show(translator, viewer, page, null);
    }

    public static void show(Translator translator, Player viewer, int page, @Nullable Runnable back) {
        List<Map.Entry<String, DeathBackup.Snapshot>> online = new ArrayList<>();
        for (Map.Entry<UUID, DeathBackup.Snapshot> backup : List.copyOf(DeathBackup.BACKUPS.entrySet())) {
            Player owner = viewer.getServer().getPlayer(backup.getKey());
            if (owner != null) {
                online.add(Map.entry(owner.getName(), backup.getValue()));
            }
        }
        online.sort(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER));
        List<PaperDialogs.Button> entries = new ArrayList<>();
        for (Map.Entry<String, DeathBackup.Snapshot> backup : online) {
            String name = backup.getKey();
            long items = Arrays.stream(backup.getValue().contents()).filter(stack -> stack != null && !stack.getType().isAir()).count();
            entries.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_ROLLBACK_ENTRY, DialogPalette.TEXT_WHITE, name, items),
                    view -> {
                        viewer.performCommand("zn inventory rollback " + name);
                        show(translator, viewer, page, back);
                    }));
        }

        DialogPager.show(
                viewer,
                translator,
                Component.text(translator.get(TranslationKey.DIALOG_ROLLBACK_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE)),
                entries.isEmpty() ? null : TranslationKey.DIALOG_ROLLBACK_HINT,
                TranslationKey.DIALOG_ROLLBACK_EMPTY,
                entries,
                page,
                back,
                TranslationKey.DIALOG_INV_TITLE,
                next -> show(translator, viewer, next, back)
        );
    }
}
