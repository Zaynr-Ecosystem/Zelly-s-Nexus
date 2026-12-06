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
package dev.zellys.nexus.tab;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.text.TextFormat;
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class HudService {
    public record View(boolean enabled, String title, List<String> lines) {
    }

    public record Bar(boolean enabled, String text, BossBar.Color color, BossBar.Overlay overlay, float progress) {
    }

    public record Settings(int intervalTicks, View sidebar, Map<String, View> sidebarWorlds, Bar bar, Map<String, Bar> barWorlds) {
        public static Settings load(@Nullable File file) {
            YamlConfiguration yaml = file != null && file.isFile() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
            View sidebar = view(yaml.getConfigurationSection("scoreboard"), new View(false, "<gold><bold>Zelly's Nexus</bold></gold>", List.of()));
            Map<String, View> sidebarWorlds = new HashMap<>();
            ConfigurationSection sw = yaml.getConfigurationSection("scoreboard.worlds");
            if (sw != null) {
                for (String world : sw.getKeys(false)) {
                    sidebarWorlds.put(world.toLowerCase(Locale.ROOT), view(sw.getConfigurationSection(world), sidebar));
                }
            }
            Bar bar = bar(yaml.getConfigurationSection("bossbar.persistent"), new Bar(false, "", BossBar.Color.BLUE, BossBar.Overlay.PROGRESS, 1f));
            Map<String, Bar> barWorlds = new HashMap<>();
            ConfigurationSection bw = yaml.getConfigurationSection("bossbar.persistent.worlds");
            if (bw != null) {
                for (String world : bw.getKeys(false)) {
                    barWorlds.put(world.toLowerCase(Locale.ROOT), bar(bw.getConfigurationSection(world), bar));
                }
            }
            return new Settings(Math.max(10, yaml.getInt("scoreboard.update-interval-ticks", 20)), sidebar, Map.copyOf(sidebarWorlds), bar, Map.copyOf(barWorlds));
        }

        private static View view(@Nullable ConfigurationSection sec, View parent) {
            if (sec == null) {
                return parent;
            }
            List<String> lines = sec.isList("lines") ? sec.getStringList("lines") : parent.lines();
            return new View(sec.getBoolean("enabled", parent.enabled()), sec.getString("title", parent.title()),
                List.copyOf(lines.subList(0, Math.min(15, lines.size()))));
        }

        private static Bar bar(@Nullable ConfigurationSection sec, Bar parent) {
            if (sec == null) {
                return parent;
            }
            return new Bar(sec.getBoolean("enabled", parent.enabled()), sec.getString("text", parent.text()),
                enumOf(BossBar.Color.class, sec.getString("color"), parent.color()),
                enumOf(BossBar.Overlay.class, sec.getString("overlay"), parent.overlay()),
                (float) Math.max(0, Math.min(1, sec.getDouble("progress", parent.progress()))));
        }

        private static <E extends Enum<E>> E enumOf(Class<E> type, @Nullable String raw, E fallback) {
            if (raw == null) {
                return fallback;
            }
            try {
                return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return fallback;
            }
        }

        public View sidebarFor(String world) {
            return sidebarWorlds.getOrDefault(world.toLowerCase(Locale.ROOT), sidebar);
        }

        public Bar barFor(String world) {
            return barWorlds.getOrDefault(world.toLowerCase(Locale.ROOT), bar);
        }
    }

    private static final String OBJECTIVE = "zn_sidebar";
    private static final String ENTRIES = "0123456789abcdef";

    private final ZellysNexus plugin;
    private final NamespacedKey hiddenKey;
    private final Map<UUID, Scoreboard> boards = new ConcurrentHashMap<>();
    private final Map<UUID, BossBar> bars = new ConcurrentHashMap<>();
    private volatile Settings settings;
    private ScheduledTask task;

    public HudService(ZellysNexus plugin, Settings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.hiddenKey = new NamespacedKey(plugin, "sidebar_hidden");
    }

    public static boolean sidebarSupported() {
        return !ThreadRouter.REGIONIZED;
    }

    public synchronized void start(Settings updated) {
        stop();
        this.settings = updated;
        task = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                player.getScheduler().run(plugin, st -> apply(player), null);
            }
        }, 20L, settings.intervalTicks());
    }

    public synchronized void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void shutdown() {
        stop();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            remove(player);
        }
    }

    public boolean isHidden(Player player) {
        return player.getPersistentDataContainer().has(hiddenKey, PersistentDataType.BYTE);
    }

    public boolean toggle(Player player) {
        if (player.getPersistentDataContainer() == null) {
            return false;
        }
        if (isHidden(player)) {
            player.getPersistentDataContainer().remove(hiddenKey);
        } else {
            player.getPersistentDataContainer().set(hiddenKey, PersistentDataType.BYTE, (byte) 1);
        }
        apply(player);
        return !isHidden(player);
    }

    public void remove(Player player) {
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) {
            player.hideBossBar(bar);
        }
        if (boards.remove(player.getUniqueId()) != null && sidebarSupported()) {
            player.setScoreboard(plugin.getServer().getScoreboardManager().getMainScoreboard());
        }
    }

    public void apply(Player player) {
        if (!player.isOnline() || !dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
            return;
        }
        String world = player.getWorld().getName();
        applyBar(player, settings.barFor(world));
        if (sidebarSupported()) {
            applySidebar(player, settings.sidebarFor(world));
        }
    }

    private void applyBar(Player player, Bar config) {
        BossBar current = bars.get(player.getUniqueId());
        if (!config.enabled()) {
            if (current != null) {
                player.hideBossBar(current);
                bars.remove(player.getUniqueId());
            }
            return;
        }
        net.kyori.adventure.text.Component name = TextFormat.parse(HudPlaceholders.apply(plugin, player, config.text()));
        if (current == null) {
            current = BossBar.bossBar(name, config.progress(), config.color(), config.overlay());
            bars.put(player.getUniqueId(), current);
            player.showBossBar(current);
        } else {
            current.name(name).progress(config.progress()).color(config.color()).overlay(config.overlay());
        }
    }

    private void applySidebar(Player player, View view) {
        Scoreboard main = plugin.getServer().getScoreboardManager().getMainScoreboard();
        if (!view.enabled() || view.lines().isEmpty() || isHidden(player)) {
            if (boards.remove(player.getUniqueId()) != null) {
                player.setScoreboard(main);
            }
            return;
        }
        Scoreboard board = boards.computeIfAbsent(player.getUniqueId(), k -> plugin.getServer().getScoreboardManager().getNewScoreboard());
        Objective objective = board.getObjective(OBJECTIVE);
        if (objective == null) {
            objective = board.registerNewObjective(OBJECTIVE, Criteria.DUMMY, TextFormat.parse(""));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            objective.numberFormat(NumberFormat.blank());
        }
        objective.displayName(TextFormat.parse(HudPlaceholders.apply(plugin, player, view.title())));
        List<String> lines = view.lines();
        for (int i = 0; i < ENTRIES.length(); i++) {
            String entry = "§" + ENTRIES.charAt(i);
            if (i < lines.size()) {
                var score = objective.getScore(entry);
                score.setScore(lines.size() - i);
                score.customName(TextFormat.parse(HudPlaceholders.apply(plugin, player, lines.get(i))));
            } else {
                board.resetScores(entry);
            }
        }
        mirrorTeams(main, board);
        if (player.getScoreboard() != board) {
            player.setScoreboard(board);
        }
    }

    static void mirrorTeams(@NotNull Scoreboard main, @NotNull Scoreboard board) {
        for (Team team : board.getTeams()) {
            if (main.getTeam(team.getName()) == null) {
                team.unregister();
            }
        }
        for (Team source : main.getTeams()) {
            Team copy = board.getTeam(source.getName());
            if (copy == null) {
                copy = board.registerNewTeam(source.getName());
            }
            copy.prefix(source.prefix());
            copy.suffix(source.suffix());
            if (source.hasColor() && source.color() instanceof net.kyori.adventure.text.format.NamedTextColor named) {
                copy.color(named);
            }
            for (String entry : copy.getEntries()) {
                if (!source.hasEntry(entry)) {
                    copy.removeEntry(entry);
                }
            }
            for (String entry : source.getEntries()) {
                if (!copy.hasEntry(entry)) {
                    copy.addEntry(entry);
                }
            }
        }
    }
}
