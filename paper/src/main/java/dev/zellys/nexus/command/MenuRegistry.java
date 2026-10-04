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
package dev.zellys.nexus.command;

import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

public final class MenuRegistry {
    public record MenuEntry(
            String id,
            TranslationKey label,
            TranslationKey tooltip,
            int accent,
            Predicate<? super Player> visible,
            int order,
            BiConsumer<Player, Runnable> opener
    ) {}

    private final List<MenuEntry> entries = new ArrayList<>();

    public void register(MenuEntry entry) {
        entries.removeIf(e -> e.id().equalsIgnoreCase(entry.id()));
        entries.add(entry);
    }

    public List<MenuEntry> entries() {
        return entries.stream()
                .sorted(Comparator.comparingInt(MenuEntry::order))
                .toList();
    }
}
