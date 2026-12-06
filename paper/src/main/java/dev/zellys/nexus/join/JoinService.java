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
package dev.zellys.nexus.join;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.config.NexusConfig;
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
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

public final class JoinService {
    private final ZellysNexus plugin;
    private volatile JoinSettings settings;
    private final JoinStats stats;

    public JoinService(ZellysNexus plugin, JoinSettings settings, JoinStats stats) {
        this.plugin = plugin;
        this.settings = settings;
        this.stats = stats;
    }

    public void update(JoinSettings updated) {
        if (updated != null) {
            this.settings = updated;
        }
    }

    public JoinStats stats() {
        return stats;
    }

    public JoinSettings settings() {
        return settings;
    }

    public boolean handleJoin(Player player) {
        JoinContext context = player.hasPlayedBefore() ? JoinContext.JOIN : JoinContext.FIRST_JOIN;
        return deliver(player, context, dev.zellys.nexus.OnlinePlayers.listed(player) ? stats.record(player.getUniqueId()) : stats.count());
    }

    public boolean deliverPostLogin(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        return handleJoin(player);
    }

    public boolean handleQuit(Player player) {
        return deliver(player, JoinContext.QUIT, stats.count());
    }

    private boolean deliver(Player player, JoinContext context, int uniqueJoins) {
        String worldName = player.getWorld().getName();
        dev.zellys.nexus.auth.AuthWorldManager awm = dev.zellys.nexus.auth.AuthModule.worldManager();
        if (awm != null && awm.isAuthWorld(player.getWorld())) {
            org.bukkit.Location saved = awm.getSavedLocation(player.getUniqueId());
            if (saved != null && saved.getWorld() != null) {
                worldName = saved.getWorld().getName();
            }
        }
        long authedOnline = plugin.getServer().getOnlinePlayers().stream()
                .filter(dev.zellys.nexus.auth.AuthModule::isPlayerAuthed)
                .count();
        Map<String, String> placeholders = Map.of(
                "<player>", player.getName(),
                "<displayname>", player.displayName() == null ? player.getName() : PlainTextComponentSerializer.plainText().serialize(player.displayName()),
                "<world>", worldName,
                "<online>", String.valueOf(authedOnline),
                "<uniquejoins>", String.valueOf(uniqueJoins)
        );
        boolean chatSent = deliverChat(player, context, placeholders);
        deliverTitle(player, context, placeholders);
        deliverActionbar(player, context, placeholders);
        deliverSound(player, context);
        return chatSent;
    }

    /** Pre-round-8 English config defaults: treated as "use the lang format" so old installs follow the language. */
    static final java.util.Set<String> LEGACY_DEFAULTS = java.util.Set.of(
            "&6[&e+&6] &f<player> &7joined for the first time! &8#<uniquejoins>",
            "&8[&a+&8] &7<player> joined the server",
            "&8[&c-&8] &7<player> left the server");

    /** @return true when the vanilla join/quit line must be hidden. */
    private boolean deliverChat(Player player, JoinContext context, Map<String, String> placeholders) {
        JoinChannel<JoinGroup> channel = settings.chat();
        NexusConfig.JoinFormat format = settings.format();
        if (!channel.enabled() || format.vanillaPassthrough()) {
            return false;
        }
        if (!format.event(context)) {
            return true;
        }
        boolean sent = false;
        JoinGroup publicGroup = pick(channel.groups(context, true), player::hasPermission);
        List<Component> lines;
        if (publicGroup != null && !isLegacyDefault(publicGroup.messages())) {
            lines = render(publicGroup.messages(), placeholders);
        } else if (format.langFormat()) {
            lines = List.of(langLine(context, format, placeholders));
        } else {
            lines = List.of();
        }
        if (!lines.isEmpty()) {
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

    static boolean isLegacyDefault(List<String> messages) {
        return messages.isEmpty() || (messages.size() == 1 && LEGACY_DEFAULTS.contains(messages.get(0)));
    }

    private Component langLine(JoinContext context, NexusConfig.JoinFormat format, Map<String, String> placeholders) {
        String raw = plugin.translator().getRaw("join.format." + context.key().replace('-', '_'));
        return formatLine(raw, context, format, placeholders);
    }

    static Component formatLine(String raw, JoinContext context, NexusConfig.JoinFormat format, Map<String, String> placeholders) {
        List<TagResolver> resolvers = new ArrayList<>();
        resolvers.add(Placeholder.component("prefix", dev.zellys.nexus.text.Theme.prefix()));
        resolvers.add(Placeholder.styling("symbol", color(format.symbol(context))));
        resolvers.add(Placeholder.styling("name", color(format.name())));
        resolvers.add(Placeholder.styling("verb", color(format.verb())));
        resolvers.add(Placeholder.styling("extra", color(format.extra())));
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            String key = e.getKey().replace("<", "").replace(">", "");
            resolvers.add(Placeholder.unparsed(key, e.getValue() != null ? e.getValue() : ""));
        }
        return MiniMessage.miniMessage().deserialize(raw, TagResolver.resolver(resolvers));
    }

    private static TextColor color(String value) {
        if (value == null) {
            return NamedTextColor.WHITE;
        }
        TextColor hex = TextColor.fromHexString(value.trim());
        if (hex != null) {
            return hex;
        }
        NamedTextColor named = NamedTextColor.NAMES.value(value.trim().toLowerCase(java.util.Locale.ROOT));
        return named != null ? named : NamedTextColor.WHITE;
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
            Component line = TextFormat.parse(publicLine.message(), placeholders);
            for (Player recipient : plugin.getServer().getOnlinePlayers()) {
                if (dev.zellys.nexus.auth.AuthModule.service() != null
                        && !dev.zellys.nexus.auth.AuthModule.service().isAuthed(recipient.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(recipient))) {
                    continue;
                }
                ThreadRouter.owner(plugin, recipient, () -> recipient.sendActionBar(line));
            }
        }
        JoinLine privateLine = pick(channel.groups(context, false), player::hasPermission);
        if (privateLine != null) {
            Component line = TextFormat.parse(privateLine.message(), placeholders);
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
                if (dev.zellys.nexus.auth.AuthModule.service() != null
                        && !dev.zellys.nexus.auth.AuthModule.service().isAuthed(recipient.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(recipient))) {
                    continue;
                }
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
                TextFormat.parse(entry.title(), placeholders),
                TextFormat.parse(entry.subtitle(), placeholders),
                Title.Times.times(ticks(entry.fadeIn()), ticks(entry.stay()), ticks(entry.fadeOut())));
    }

    private static Duration ticks(int value) {
        return Duration.ofMillis(Math.max(0, value) * 50L);
    }

    private static List<Component> render(List<String> messages, Map<String, String> placeholders) {
        List<Component> out = new ArrayList<>(messages.size());
        for (String message : messages) {
            out.add(TextFormat.parse(message, placeholders));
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
