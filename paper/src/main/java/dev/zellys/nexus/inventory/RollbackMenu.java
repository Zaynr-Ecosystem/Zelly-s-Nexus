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
package dev.zellys.nexus.inventory;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;

final class RollbackMenu {
    private RollbackMenu() {
    }

    static void show(Translator translator, Player viewer, int page) {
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
                        show(translator, viewer, page);
                    }));
        }
        int pages = PaperDialogs.pages(entries.size());
        PaperDialogs.open(viewer,
                PaperDialogs.title(translator, TranslationKey.DIALOG_ROLLBACK_TITLE),
                List.of(PaperDialogs.text(translator, entries.isEmpty() ? TranslationKey.DIALOG_ROLLBACK_EMPTY : TranslationKey.DIALOG_ROLLBACK_HINT),
                        PaperDialogs.text(translator, TranslationKey.DIALOG_PAGE, Math.min(page, pages - 1) + 1, pages)),
                List.of(),
                PaperDialogs.page(translator, entries, page, PaperDialogs.close(translator), next -> show(translator, viewer, next)),
                PaperDialogs.COLUMNS);
    }
}
