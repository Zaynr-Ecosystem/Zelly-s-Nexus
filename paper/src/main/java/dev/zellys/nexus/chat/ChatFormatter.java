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
    private final ChatSettings settings;
    private final dev.zellys.nexus.ZellysNexus plugin;

    public ChatFormatter(ChatSettings settings) {
        this(settings, null);
    }

    public ChatFormatter(ChatSettings settings, dev.zellys.nexus.ZellysNexus plugin) {
        this.settings = settings;
        this.plugin = plugin;
    }

    @Override
    public Component render(Player source, Component sourceDisplayName, Component message, Audience viewer) {
        return format(source, sourceDisplayName, message, false);
    }

    public Component format(Player source, Component sourceDisplayName, Component message, boolean isGlobal) {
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
                clanComp = Component.text("[" + clan.name + "] ", NamedTextColor.GOLD);
            }
        }

        String worldName = source.getWorld().getName();
        String worldAlias = worldName;
        if (plugin != null && plugin.worldProfiles() != null) {
            dev.zellys.nexus.common.world.WorldProfile profile = plugin.worldProfiles().resolve(worldName);
            if (profile != null && profile.alias() != null && !profile.alias().isBlank()) {
                worldAlias = profile.alias();
            }
        }

        Component playerComp = buildPlayerComponent(source, sourceDisplayName, group, clanName, worldAlias, hoverLines, clickAction, clickValue);
        Component processedMessage = processMessage(source, message);

        List<TagResolver> resolvers = new ArrayList<>();
        resolvers.add(Placeholder.component("prefix", prefixComp));
        resolvers.add(Placeholder.component("suffix", suffixComp));
        resolvers.add(Placeholder.component("player", playerComp));
        resolvers.add(Placeholder.component("name", Component.text(source.getName())));
        resolvers.add(Placeholder.component("display_name", sourceDisplayName != null ? sourceDisplayName : Component.text(source.getName())));
        resolvers.add(Placeholder.component("clan", clanComp));
        resolvers.add(Placeholder.parsed("clan_name", clanName));
        resolvers.add(Placeholder.parsed("clan_tag", clanName.isEmpty() ? "" : "[" + clanName + "]"));
        resolvers.add(Placeholder.component("message", processedMessage));
        resolvers.add(Placeholder.parsed("group", group));
        resolvers.add(Placeholder.parsed("ping", String.valueOf(source.getPing())));
        resolvers.add(Placeholder.parsed("world", worldName));
        resolvers.add(Placeholder.parsed("world_alias", worldAlias));

        return MiniMessage.miniMessage().deserialize(formatTemplate, TagResolver.resolver(resolvers));
    }

    private Component buildPlayerComponent(Player player, Component displayName, String group, String clanName, String worldAlias, List<String> hoverLines, String clickAction, String clickValue) {
        Component base = displayName != null ? displayName : Component.text(player.getName());

        if (hoverLines != null && !hoverLines.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (String line : hoverLines) {
                String populated = line
                        .replace("<player>", player.getName())
                        .replace("<name>", player.getName())
                        .replace("<group>", group)
                        .replace("<clan>", clanName.isEmpty() ? "" : "[" + clanName + "] ")
                        .replace("<clan_name>", clanName)
                        .replace("<ping>", String.valueOf(player.getPing()))
                        .replace("<world>", player.getWorld().getName())
                        .replace("<world_alias>", worldAlias);
                lines.add(MiniMessage.miniMessage().deserialize(populated));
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
        String plain = PlainTextComponentSerializer.plainText().serialize(rawMessage);
        Component result = rawMessage;

        // [item] / [i]
        if (settings.placeholders().itemEnabled() && (plain.contains("[item]") || plain.contains("[i]"))) {
            ItemStack held = sender.getInventory().getItemInMainHand();
            if (!held.getType().isAir()) {
                Component itemName = held.getItemMeta() != null && held.getItemMeta().hasDisplayName()
                        ? held.getItemMeta().displayName()
                        : Component.translatable(held.getType().translationKey());
                Component itemDisplay = Component.text("[")
                        .append(itemName)
                        .append(Component.text(" x" + held.getAmount()))
                        .append(Component.text("]"))
                        .color(NamedTextColor.AQUA)
                        .hoverEvent(held.asHoverEvent());

                result = result.replaceText(b -> b.matchLiteral("[item]").replacement(itemDisplay));
                result = result.replaceText(b -> b.matchLiteral("[i]").replacement(itemDisplay));
            }
        }

        // [inv]
        if (settings.placeholders().invEnabled() && plain.contains("[inv]")) {
            String invText = settings.placeholders().invFormat();
            String hoverText = settings.placeholders().invHover();
            String cmd = settings.placeholders().invCommand().replace("<player>", sender.getName());

            Component invComp = MiniMessage.miniMessage().deserialize(invText)
                    .hoverEvent(HoverEvent.showText(MiniMessage.miniMessage().deserialize(hoverText)))
                    .clickEvent(ClickEvent.runCommand(cmd));

            result = result.replaceText(b -> b.matchLiteral("[inv]").replacement(invComp));
        }

        // [ender]
        if (settings.placeholders().enderEnabled() && plain.contains("[ender]")) {
            String enderText = settings.placeholders().enderFormat();
            String hoverText = settings.placeholders().enderHover();
            String cmd = settings.placeholders().enderCommand().replace("<player>", sender.getName());

            Component enderComp = MiniMessage.miniMessage().deserialize(enderText)
                    .hoverEvent(HoverEvent.showText(MiniMessage.miniMessage().deserialize(hoverText)))
                    .clickEvent(ClickEvent.runCommand(cmd));

            result = result.replaceText(b -> b.matchLiteral("[ender]").replacement(enderComp));
        }

        // Mentions (@Player)
        if (settings.mentions().enabled() && plain.contains("@")) {
            Matcher matcher = MENTION_PATTERN.matcher(plain);
            while (matcher.find()) {
                String targetName = matcher.group(1);
                Player target = Bukkit.getPlayerExact(targetName);
                if (target != null && target.isOnline() && !target.getUniqueId().equals(sender.getUniqueId())) {
                    String mentionFormatted = settings.mentions().format().replace("<target>", target.getName());
                    Component mentionComp = MiniMessage.miniMessage().deserialize(mentionFormatted);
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
                if (settings.mentions().soundEnabled()) {
                    try {
                        String soundKey = settings.mentions().soundType().toLowerCase().replace('_', '.');
                        if (!soundKey.contains(":")) {
                            soundKey = "minecraft:" + soundKey;
                        }
                        net.kyori.adventure.key.Key key = net.kyori.adventure.key.Key.key(soundKey);
                        target.playSound(net.kyori.adventure.sound.Sound.sound(
                                key,
                                net.kyori.adventure.sound.Sound.Source.PLAYER,
                                settings.mentions().soundVolume(),
                                settings.mentions().soundPitch()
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
                if (settings.mentions().actionbarEnabled()) {
                    String msg = settings.mentions().actionbarMessage().replace("<player>", sender.getName());
                    target.sendActionBar(MiniMessage.miniMessage().deserialize(msg));
                }
            }
        }
    }

    private static Component parseColorOrMiniMessage(String raw) {
        return TextFormat.parse(raw);
    }
}
