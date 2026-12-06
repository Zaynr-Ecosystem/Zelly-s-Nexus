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
package dev.zellys.nexus.chat;

import dev.zellys.nexus.config.NexusConfig.ChatGroupFormat;
import dev.zellys.nexus.config.NexusConfig.ChatSettings;
import dev.zellys.nexus.text.TextFormat;
import io.papermc.paper.chat.ChatRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ChatFormatter implements ChatRenderer {
    private static final Pattern MENTION_PATTERN = Pattern.compile("@(\\w+)");
    private volatile ChatSettings settings;
    private final dev.zellys.nexus.ZellysNexus plugin;
    private final java.util.Map<java.util.UUID, String> cachedWorlds = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Map<java.util.UUID, ItemStack> cachedHeldItems = new java.util.concurrent.ConcurrentHashMap<>();

    public ChatFormatter(ChatSettings settings) {
        this(settings, null);
    }

    public ChatFormatter(ChatSettings settings, dev.zellys.nexus.ZellysNexus plugin) {
        this.settings = settings;
        this.plugin = plugin;
    }

    public void update(ChatSettings updated) {
        if (updated != null) {
            this.settings = updated;
        }
    }

    public void snapshotPlayer(Player player) {
        if (player == null) {
            return;
        }
        java.util.UUID id = player.getUniqueId();
        if (player.getWorld() != null && player.getWorld().getName() != null) {
            cachedWorlds.put(id, player.getWorld().getName());
        }
        if (player.getInventory() != null) {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item != null && !item.getType().isAir()) {
                cachedHeldItems.put(id, item.clone());
            } else {
                cachedHeldItems.remove(id);
            }
        }
    }

    public void clearPlayer(java.util.UUID uuid) {
        if (uuid != null) {
            cachedWorlds.remove(uuid);
            cachedHeldItems.remove(uuid);
        }
    }

    @Override
    public Component render(Player source, Component sourceDisplayName, Component message, Audience viewer) {
        return format(source, sourceDisplayName, message, false, null);
    }

    public Component format(Player source, Component sourceDisplayName, Component message, boolean isGlobal) {
        return format(source, sourceDisplayName, message, isGlobal, null);
    }

    public Component format(Player source, Component sourceDisplayName, Component message, boolean isGlobal, java.util.Set<java.util.UUID> mentionsDisabled) {
        ChatGroupFormat groupFormat = settings.resolveGroup(source);
        String formatTemplate;
        List<String> hoverLines;
        String clickAction;
        String clickValue;

        if (groupFormat != null) {
            formatTemplate = isGlobal ? groupFormat.globalFormat() : groupFormat.localFormat();
            hoverLines = groupFormat.playerHover();
            clickAction = groupFormat.clickAction();
            clickValue = groupFormat.clickValue();
        } else {
            formatTemplate = isGlobal ? settings.defaultGlobalFormat() : settings.defaultLocalFormat();
            hoverLines = settings.defaultPlayerHover();
            clickAction = settings.defaultClickAction();
            clickValue = settings.defaultClickValue();
        }

        String rawPrefix = ChatMetadataResolver.getPrefix(source);
        String rawSuffix = ChatMetadataResolver.getSuffix(source);
        String group = ChatMetadataResolver.getGroup(source);

        Component prefixComp = parseColorOrMiniMessage(rawPrefix);
        Component suffixComp = parseColorOrMiniMessage(rawSuffix);

        String clanName = "";
        Component clanComp = Component.empty();
        if (plugin != null && plugin.clans() != null) {
            dev.zellys.nexus.clans.ClanService.Clan clan = plugin.clans().clanOf(source.getUniqueId());
            if (clan != null && clan.name != null && !clan.name.isBlank()) {
                clanName = clan.name;
                clanComp = dev.zellys.nexus.clans.ClanColors.tag("chat.formatting.clan-tag-format", clan.name,
                        dev.zellys.nexus.clans.ClanColors.of(clan));
            }
        }

        String worldName = cachedWorlds.get(source.getUniqueId());
        if (worldName == null) {
            if (canReadEntitySync(source)) {
                worldName = source.getWorld() != null ? source.getWorld().getName() : "world";
            } else {
                worldName = "world";
            }
        }
        String worldAlias = worldName;
        if (plugin != null && plugin.worldProfiles() != null) {
            dev.zellys.nexus.common.world.WorldProfile profile = plugin.worldProfiles().resolve(worldName);
            if (profile != null && profile.alias() != null && !profile.alias().isBlank()) {
                worldAlias = profile.alias();
            }
        }

        Component playerComp = buildPlayerComponent(source, sourceDisplayName, group, clanName, worldName, worldAlias, hoverLines, clickAction, clickValue);
        Component processedMessage = processMessage(source, message, mentionsDisabled);

        List<TagResolver> resolvers = new ArrayList<>();
        resolvers.add(Placeholder.component("prefix", prefixComp));
        resolvers.add(Placeholder.component("suffix", suffixComp));
        resolvers.add(Placeholder.component("player", playerComp));
        resolvers.add(Placeholder.component("name", Component.text(source.getName())));
        resolvers.add(Placeholder.component("display_name", sourceDisplayName != null ? sourceDisplayName : Component.text(source.getName())));
        resolvers.add(Placeholder.component("clan", clanComp));
        resolvers.add(Placeholder.component("tag", clanComp));
        resolvers.add(Placeholder.component("channel", dev.zellys.nexus.text.Formats.render(
                isGlobal ? "chat.formatting.channel-marker.global" : "chat.formatting.channel-marker.local")));
        resolvers.add(Placeholder.unparsed("clan_name", clanName));
        resolvers.add(Placeholder.unparsed("clan_tag", clanName.isEmpty() ? "" : "[" + clanName + "]"));
        resolvers.add(Placeholder.component("message", processedMessage));
        resolvers.add(Placeholder.unparsed("group", group));
        resolvers.add(Placeholder.unparsed("ping", String.valueOf(source.getPing())));
        resolvers.add(Placeholder.unparsed("world", worldName));
        resolvers.add(Placeholder.unparsed("world_alias", worldAlias));

        return MiniMessage.miniMessage().deserialize(formatTemplate, TagResolver.resolver(resolvers));
    }

    private Component buildPlayerComponent(Player player, Component displayName, String group, String clanName, String worldName, String worldAlias, List<String> hoverLines, String clickAction, String clickValue) {
        Component base = displayName != null ? displayName : Component.text(player.getName());

        if (hoverLines != null && !hoverLines.isEmpty()) {
            TagResolver hoverResolver = TagResolver.resolver(
                    Placeholder.unparsed("player", player.getName()),
                    Placeholder.unparsed("name", player.getName()),
                    Placeholder.unparsed("group", group),
                    Placeholder.unparsed("clan", clanName.isEmpty() ? "" : "[" + clanName + "] "),
                    Placeholder.unparsed("clan_name", clanName),
                    Placeholder.unparsed("clan_tag", clanName.isEmpty() ? "" : "[" + clanName + "]"),
                    Placeholder.unparsed("ping", String.valueOf(player.getPing())),
                    Placeholder.unparsed("world", worldName),
                    Placeholder.unparsed("world_alias", worldAlias)
            );
            List<Component> lines = new ArrayList<>();
            for (String line : hoverLines) {
                lines.add(MiniMessage.miniMessage().deserialize(line, hoverResolver));
            }
            Component joined = Component.empty();
            for (int i = 0; i < lines.size(); i++) {
                joined = joined.append(lines.get(i));
                if (i < lines.size() - 1) {
                    joined = joined.append(Component.newline());
                }
            }
            base = base.hoverEvent(HoverEvent.showText(joined));
        }

        if (clickAction != null && clickValue != null) {
            String val = clickValue.replace("<player>", player.getName()).replace("<name>", player.getName());
            if ("RUN_COMMAND".equalsIgnoreCase(clickAction)) {
                base = base.clickEvent(ClickEvent.runCommand(val));
            } else if ("OPEN_URL".equalsIgnoreCase(clickAction)) {
                base = base.clickEvent(ClickEvent.openUrl(val));
            } else {
                base = base.clickEvent(ClickEvent.suggestCommand(val));
            }
        }

        return base;
    }

    public Component processMessage(Player sender, Component rawMessage) {
        return processMessage(sender, rawMessage, null);
    }

    public Component processMessage(Player sender, Component rawMessage, java.util.Set<java.util.UUID> mentionsDisabled) {
        String plain = PlainTextComponentSerializer.plainText().serialize(rawMessage);
        Component result = rawMessage;

        if (settings.placeholders().itemEnabled() && (plain.contains("[item]") || plain.contains("[i]"))) {
            ItemStack held = cachedHeldItems.get(sender.getUniqueId());
            if (held == null && canReadEntitySync(sender) && sender.getInventory() != null) {
                try {
                    held = sender.getInventory().getItemInMainHand();
                } catch (RuntimeException e) {
                    held = null;
                }
            }
            if (held != null && !held.getType().isAir()) {
                Component itemName = held.getItemMeta() != null && held.getItemMeta().hasDisplayName()
                        ? held.getItemMeta().displayName()
                        : Component.translatable(held.getType().translationKey());
                Component itemDisplay = dev.zellys.nexus.text.Formats.render("chat.formatting.item-display-format",
                                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.component("item", itemName),
                                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("amount", String.valueOf(held.getAmount())))
                        .hoverEvent(held.asHoverEvent());

                result = result.replaceText(b -> b.matchLiteral("[item]").replacement(itemDisplay));
                result = result.replaceText(b -> b.matchLiteral("[i]").replacement(itemDisplay));
            }
        }

        if (settings.placeholders().invEnabled() && plain.contains("[inv]")) {
            String invText = settings.placeholders().invFormat();
            String hoverText = settings.placeholders().invHover();
            String cmd = settings.placeholders().invCommand().replace("<player>", sender.getName());

            Component invComp = MiniMessage.miniMessage().deserialize(invText)
                    .hoverEvent(HoverEvent.showText(MiniMessage.miniMessage().deserialize(hoverText)))
                    .clickEvent(ClickEvent.runCommand(cmd));

            result = result.replaceText(b -> b.matchLiteral("[inv]").replacement(invComp));
        }

        if (settings.placeholders().enderEnabled() && plain.contains("[ender]")) {
            String enderText = settings.placeholders().enderFormat();
            String hoverText = settings.placeholders().enderHover();
            String cmd = settings.placeholders().enderCommand().replace("<player>", sender.getName());

            Component enderComp = MiniMessage.miniMessage().deserialize(enderText)
                    .hoverEvent(HoverEvent.showText(MiniMessage.miniMessage().deserialize(hoverText)))
                    .clickEvent(ClickEvent.runCommand(cmd));

            result = result.replaceText(b -> b.matchLiteral("[ender]").replacement(enderComp));
        }

        if (settings.mentions().enabled() && plain.contains("@")) {
            Matcher matcher = MENTION_PATTERN.matcher(plain);
            while (matcher.find()) {
                String targetName = matcher.group(1);
                Player target = Bukkit.getServer() != null ? Bukkit.getPlayerExact(targetName) : null;
                if (target != null && target.isOnline() && !target.getUniqueId().equals(sender.getUniqueId())) {
                    if (mentionsDisabled != null && mentionsDisabled.contains(target.getUniqueId())) {
                        continue;
                    }
                    Component mentionComp = MiniMessage.miniMessage().deserialize(
                            settings.mentions().format(),
                            Placeholder.unparsed("target", target.getName())
                    );
                    result = result.replaceText(b -> b.matchLiteral("@" + targetName).replacement(mentionComp));
                }
            }
        }

        return result;
    }

    public void triggerMentionAlerts(Player sender, String plain) {
        triggerMentionAlerts(sender, plain, null);
    }

    public void triggerMentionAlerts(Player sender, String plain, java.util.Set<java.util.UUID> mentionsDisabled) {
        if (!settings.mentions().enabled() || !plain.contains("@")) {
            return;
        }
        Matcher matcher = MENTION_PATTERN.matcher(plain);
        while (matcher.find()) {
            String targetName = matcher.group(1);
            Player target = Bukkit.getPlayerExact(targetName);
            if (target != null && target.isOnline() && !target.getUniqueId().equals(sender.getUniqueId())) {
                if (mentionsDisabled != null && mentionsDisabled.contains(target.getUniqueId())) {
                    continue;
                }
                final boolean sendSound = settings.mentions().soundEnabled();
                final String configuredSoundType = settings.mentions().soundType();
                final float soundVolume = settings.mentions().soundVolume();
                final float soundPitch = settings.mentions().soundPitch();
                final boolean sendActionbar = settings.mentions().actionbarEnabled();
                final String actionbarTemplate = sendActionbar ? settings.mentions().actionbarMessage() : null;
                final String senderName = sender.getName();
                Runnable alertAction = () -> {
                    if (!target.isOnline()) {
                        return;
                    }
                    if (sendSound) {
                        try {
                            String soundKey = configuredSoundType.toLowerCase().replace('_', '.');
                            if (!soundKey.contains(":")) {
                                soundKey = "minecraft:" + soundKey;
                            }
                            net.kyori.adventure.key.Key key = net.kyori.adventure.key.Key.key(soundKey);
                            target.playSound(net.kyori.adventure.sound.Sound.sound(
                                    key,
                                    net.kyori.adventure.sound.Sound.Source.PLAYER,
                                    soundVolume,
                                    soundPitch
                            ));
                        } catch (Exception e) {
                            target.playSound(net.kyori.adventure.sound.Sound.sound(
                                    net.kyori.adventure.key.Key.key("minecraft:block.note_block.bell"),
                                    net.kyori.adventure.sound.Sound.Source.PLAYER,
                                    1.0f,
                                    1.5f
                            ));
                        }
                    }
                    if (sendActionbar && actionbarTemplate != null) {
                        target.sendActionBar(MiniMessage.miniMessage().deserialize(
                                actionbarTemplate,
                                Placeholder.unparsed("player", senderName)
                        ));
                    }
                };
                if (plugin != null) {
                    dev.zellys.nexus.thread.ThreadRouter.owner(plugin, target, alertAction);
                } else {
                    alertAction.run();
                }
            }
        }
    }

    private boolean canReadEntitySync(Player player) {
        if (dev.zellys.nexus.thread.ThreadRouter.REGIONIZED) {
            return false;
        }
        return plugin == null || plugin.getServer() == null || dev.zellys.nexus.thread.ThreadRouter.ownsEntity(plugin, player);
    }

    private static Component parseColorOrMiniMessage(String raw) {
        return TextFormat.parse(raw);
    }
}
