/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.join;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.config.NexusConfig.JoinChannel;
import dev.zellys.nexus.config.NexusConfig.JoinContext;
import dev.zellys.nexus.config.NexusConfig.JoinEntry;
import dev.zellys.nexus.config.NexusConfig.JoinGroup;
import dev.zellys.nexus.config.NexusConfig.JoinLine;
import dev.zellys.nexus.config.NexusConfig.JoinSettings;
import dev.zellys.nexus.config.NexusConfig.JoinSound;
import dev.zellys.nexus.config.NexusConfig.JoinTitle;
import dev.zellys.nexus.text.TextFormat;
import dev.zellys.nexus.thread.ThreadRouter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

public final class JoinService {
    private final ZellysNexus plugin;
    private final JoinSettings settings;
    private final JoinStats stats;

    public JoinService(ZellysNexus plugin, JoinSettings settings, JoinStats stats) {
        this.plugin = plugin;
        this.settings = settings;
        this.stats = stats;
    }

    public JoinStats stats() {
        return stats;
    }

    public JoinSettings settings() {
        return settings;
    }

    public boolean handleJoin(Player player) {
        JoinContext context = player.hasPlayedBefore() ? JoinContext.JOIN : JoinContext.FIRST_JOIN;
        return deliver(player, context, stats.record(player.getUniqueId()));
    }

    public boolean handleQuit(Player player) {
        return deliver(player, JoinContext.QUIT, stats.count());
    }

    private boolean deliver(Player player, JoinContext context, int uniqueJoins) {
        Map<String, String> placeholders = Map.of(
                "<player>", player.getName(),
                "<displayname>", PlainTextComponentSerializer.plainText().serialize(player.displayName()),
                "<world>", player.getWorld().getName(),
                "<online>", String.valueOf(plugin.getServer().getOnlinePlayers().size()),
                "<uniquejoins>", String.valueOf(uniqueJoins)
        );
        boolean chatSent = deliverChat(player, context, placeholders);
        deliverTitle(player, context, placeholders);
        deliverActionbar(player, context, placeholders);
        deliverSound(player, context);
        return chatSent;
    }

    private boolean deliverChat(Player player, JoinContext context, Map<String, String> placeholders) {
        JoinChannel<JoinGroup> channel = settings.chat();
        if (!channel.enabled()) {
            return false;
        }
        boolean sent = false;
        JoinGroup publicGroup = pick(channel.groups(context, true), player::hasPermission);
        if (publicGroup != null) {
            List<Component> lines = render(publicGroup.messages(), placeholders);
            for (Player recipient : plugin.getServer().getOnlinePlayers()) {
                if (dev.zellys.nexus.auth.AuthModule.service() != null
                        && !dev.zellys.nexus.auth.AuthModule.service().isAuthed(recipient.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(recipient))) {
                    continue;
                }
                send(recipient, lines);
            }
            sent = true;
        }
        JoinGroup privateGroup = pick(channel.groups(context, false), player::hasPermission);
        if (privateGroup != null) {
            send(player, render(privateGroup.messages(), placeholders));
            sent = true;
        }
        return sent;
    }

    private void deliverTitle(Player player, JoinContext context, Map<String, String> placeholders) {
        JoinChannel<JoinTitle> channel = settings.title();
        if (!channel.enabled()) {
            return;
        }
        JoinTitle publicTitle = pick(channel.groups(context, true), player::hasPermission);
        if (publicTitle != null) {
            Title title = buildTitle(publicTitle, placeholders);
            for (Player recipient : plugin.getServer().getOnlinePlayers()) {
                if (dev.zellys.nexus.auth.AuthModule.service() != null
                        && !dev.zellys.nexus.auth.AuthModule.service().isAuthed(recipient.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(recipient))) {
                    continue;
                }
                ThreadRouter.owner(plugin, recipient, () -> recipient.showTitle(title));
            }
        }
        JoinTitle privateTitle = pick(channel.groups(context, false), player::hasPermission);
        if (privateTitle != null) {
            Title title = buildTitle(privateTitle, placeholders);
            ThreadRouter.owner(plugin, player, () -> player.showTitle(title));
        }
    }

    private void deliverActionbar(Player player, JoinContext context, Map<String, String> placeholders) {
        JoinChannel<JoinLine> channel = settings.actionbar();
        if (!channel.enabled()) {
            return;
        }
        JoinLine publicLine = pick(channel.groups(context, true), player::hasPermission);
        if (publicLine != null) {
            Component line = TextFormat.parse(fill(publicLine.message(), placeholders));
            for (Player recipient : plugin.getServer().getOnlinePlayers()) {
                ThreadRouter.owner(plugin, recipient, () -> recipient.sendActionBar(line));
            }
        }
        JoinLine privateLine = pick(channel.groups(context, false), player::hasPermission);
        if (privateLine != null) {
            Component line = TextFormat.parse(fill(privateLine.message(), placeholders));
            ThreadRouter.owner(plugin, player, () -> player.sendActionBar(line));
        }
    }

    private void deliverSound(Player player, JoinContext context) {
        JoinChannel<JoinSound> channel = settings.sound();
        if (!channel.enabled()) {
            return;
        }
        JoinSound publicSound = pick(channel.groups(context, true), player::hasPermission);
        if (publicSound != null) {
            for (Player recipient : plugin.getServer().getOnlinePlayers()) {
                ThreadRouter.owner(plugin, recipient, () -> playSound(recipient, publicSound));
            }
        }
        JoinSound privateSound = pick(channel.groups(context, false), player::hasPermission);
        if (privateSound != null) {
            ThreadRouter.owner(plugin, player, () -> playSound(player, privateSound));
        }
    }

    private static void playSound(Player recipient, JoinSound sound) {
        recipient.playSound(recipient.getLocation(), sound.sound(), sound.volume(), sound.pitch());
    }

    private void send(Player recipient, List<Component> lines) {
        if (lines.isEmpty()) {
            return;
        }
        ThreadRouter.owner(plugin, recipient, () -> {
            for (Component line : lines) {
                recipient.sendMessage(line);
            }
        });
    }

    private static Title buildTitle(JoinTitle entry, Map<String, String> placeholders) {
        return Title.title(
                TextFormat.parse(fill(entry.title(), placeholders)),
                TextFormat.parse(fill(entry.subtitle(), placeholders)),
                Title.Times.times(ticks(entry.fadeIn()), ticks(entry.stay()), ticks(entry.fadeOut())));
    }

    private static Duration ticks(int value) {
        return Duration.ofMillis(Math.max(0, value) * 50L);
    }

    private static List<Component> render(List<String> messages, Map<String, String> placeholders) {
        List<Component> out = new ArrayList<>(messages.size());
        for (String message : messages) {
            out.add(TextFormat.parse(fill(message, placeholders)));
        }
        return out;
    }

    static String fill(String raw, Map<String, String> placeholders) {
        String out = raw != null ? raw : "";
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            out = out.replace(entry.getKey(), entry.getValue());
        }
        return out;
    }

    static <T extends JoinEntry> T pick(List<T> groups, Predicate<String> permissions) {
        List<T> eligible = new ArrayList<>();
        for (T group : groups) {
            String node = group.permission();
            if (node == null || node.isBlank() || permissions.test(node)) {
                eligible.add(group);
            }
        }
        if (eligible.isEmpty()) {
            return null;
        }
        int best = eligible.stream().mapToInt(JoinEntry::priority).max().orElse(0);
        List<T> top = eligible.stream().filter(group -> group.priority() == best).toList();
        return top.size() == 1 ? top.get(0) : top.get(ThreadLocalRandom.current().nextInt(top.size()));
    }
}
