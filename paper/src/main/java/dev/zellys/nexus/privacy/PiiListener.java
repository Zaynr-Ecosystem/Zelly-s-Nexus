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
package dev.zellys.nexus.privacy;

import dev.zellys.nexus.ZellysNexus;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Screens public chat and the commands that store free text (clan name and description, home names). */
public final class PiiListener implements Listener {
    /** Personal data split over two messages is still found when the second comes within this time. */
    static final long WINDOW_MILLIS = 30_000L;
    /** Commands whose text after the sub-command is stored: {@code zn <module> <action> <text...>}. */
    private static final Map<String, List<String>> STORED_TEXT = Map.of(
            "clans", List.of("create", "description", "rename"), "homes", List.of("set"));

    private record Previous(String text, long at) {}

    private final ZellysNexus plugin;
    private final Map<UUID, Previous> previous = new ConcurrentHashMap<>();

    public PiiListener(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PiiScreen.Settings settings = PiiScreen.settings(plugin);
        if (!settings.enabled() || player.hasPermission(PiiScreen.BYPASS_PERMISSION)) {
            return;
        }
        String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
        PiiDetector.Result result = scanWithPrevious(player.getUniqueId(), plain, settings.options(), System.currentTimeMillis());
        PiiScreen.Outcome outcome = PiiScreen.screen(plugin, player, plain, true, result);
        switch (outcome.action()) {
            case BLOCKED -> event.setCancelled(true);
            case MASKED -> event.message(Component.text(outcome.text()));
            default -> { }
        }
    }

    /** The scan of this message, together with the previous one when it was sent less than 30 seconds ago. */
    PiiDetector.Result scanWithPrevious(UUID player, String text, PiiDetector.Options options, long now) {
        Previous last = previous.get(player);
        previous.put(player, new Previous(text, now));
        PiiDetector.Result alone = PiiDetector.scan(text, options);
        if (alone.found() || last == null || now - last.at() > WINDOW_MILLIS) {
            return alone;
        }
        int offset = last.text().length() + 1;
        PiiDetector.Result joined = PiiDetector.scan(last.text() + " " + text, options);
        List<PiiDetector.Span> mine = joined.spans().stream().filter(s -> s.end() > offset)
                .map(s -> new PiiDetector.Span(s.kind(), Math.max(0, s.start() - offset), s.end() - offset)).toList();
        return new PiiDetector.Result(text, mine);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getConfig().getBoolean("privacy.pii.screen-commands", true)) {
            return;
        }
        String[] parts = event.getMessage().strip().split("\\s+", 4);
        if (parts.length < 4 || !parts[0].equalsIgnoreCase("/zn")) {
            return;
        }
        List<String> actions = STORED_TEXT.get(parts[1].toLowerCase(Locale.ROOT));
        if (actions == null || !actions.contains(parts[2].toLowerCase(Locale.ROOT))) {
            return;
        }
        PiiScreen.Outcome outcome = PiiScreen.screenText(plugin, player, parts[3]);
        switch (outcome.action()) {
            case BLOCKED -> event.setCancelled(true);
            case MASKED -> event.setMessage(parts[0] + " " + parts[1] + " " + parts[2] + " " + outcome.text());
            default -> { }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        previous.remove(event.getPlayer().getUniqueId());
    }
}
