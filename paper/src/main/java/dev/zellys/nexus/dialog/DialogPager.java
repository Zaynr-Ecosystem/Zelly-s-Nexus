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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.List;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class DialogPager {
    public static final int PAGE_SIZE = 9;
    public static final int COLUMNS = 3;

    private DialogPager() {
    }

    public static int calculatePages(int totalItems, int pageSize) {
        return Math.max(1, (totalItems + pageSize - 1) / pageSize);
    }

    public static int clampPage(int page, int totalPages) {
        return Math.clamp(page, 0, Math.max(0, totalPages - 1));
    }

    public static <T> List<T> slice(List<T> items, int page, int pageSize) {
        if (items.isEmpty()) {
            return List.of();
        }
        int totalPages = calculatePages(items.size(), pageSize);
        int current = clampPage(page, totalPages);
        int from = current * pageSize;
        int to = Math.min(items.size(), from + pageSize);
        return items.subList(from, to);
    }

    public static void show(
            Player player,
            Translator translator,
            Component title,
            @Nullable TranslationKey headerKey,
            @Nullable TranslationKey emptyKey,
            List<PaperDialogs.Button> items,
            int page,
            @Nullable Runnable back,
            @Nullable TranslationKey returnTo,
            IntConsumer onPageChange
    ) {
        show(player, translator, title, headerKey, emptyKey, items, page, back, returnTo, List.of(), onPageChange);
    }

    public static void show(
            Player player,
            Translator translator,
            Component title,
            @Nullable TranslationKey headerKey,
            @Nullable TranslationKey emptyKey,
            List<PaperDialogs.Button> items,
            int page,
            @Nullable Runnable back,
            @Nullable TranslationKey returnTo,
            List<? extends DialogInput> inputs,
            IntConsumer onPageChange
    ) {
        int totalPages = calculatePages(items.size(), PAGE_SIZE);
        int current = clampPage(page, totalPages);

        DialogScreen screen = DialogScreen.create(translator, title).columns(COLUMNS);

        if (items.isEmpty() && emptyKey != null) {
            screen.header(emptyKey);
        } else if (headerKey != null) {
            screen.header(headerKey);
        }
        screen.hint(TranslationKey.DIALOG_PAGE, current + 1, totalPages);

        for (DialogInput input : inputs) {
            screen.input(input);
        }

        List<PaperDialogs.Button> pageSlice = slice(items, current, PAGE_SIZE);
        for (PaperDialogs.Button btn : pageSlice) {
            screen.button(btn);
        }

        if (current > 0) {
            screen.button(new PaperDialogs.Button(
                    Component.text(translator.get(TranslationKey.DIALOG_PREVIOUS), TextColor.color(DialogPalette.SOFT_BLUE)),
                    view -> onPageChange.accept(current - 1)
            ));
        } else {
            screen.button(PaperDialogs.Button.idle(
                    Component.text(translator.get(TranslationKey.DIALOG_PREVIOUS), TextColor.color(DialogPalette.TEXT_GRAY))
            ));
        }

        screen.button(PaperDialogs.Button.idle(Component.text(String.format(translator.get(TranslationKey.DIALOG_PAGE), current + 1, totalPages), TextColor.color(DialogPalette.TEXT_GRAY))));

        if (current < totalPages - 1) {
            screen.button(new PaperDialogs.Button(
                    Component.text(translator.get(TranslationKey.DIALOG_NEXT), TextColor.color(DialogPalette.SOFT_BLUE)),
                    view -> onPageChange.accept(current + 1)
            ));
        } else {
            screen.button(PaperDialogs.Button.idle(
                    Component.text(translator.get(TranslationKey.DIALOG_NEXT), TextColor.color(DialogPalette.TEXT_GRAY))
            ));
        }

        screen.back(back, returnTo);
        screen.open(player);
    }
}
