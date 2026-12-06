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
package dev.zellys.nexus.text;

import dev.zellys.nexus.common.delivery.Delivery;
import dev.zellys.nexus.common.translation.Tone;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

public final class Messages {
    private static final Delivery.Throttle THROTTLE = new Delivery.Throttle(System::currentTimeMillis);

    private Messages() {
    }

    /** Sends a message through its configured channel. The console always reads it as chat. */
    private static final java.util.Set<java.util.UUID> LOGIN_PROMPTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** A new join may show the login prompt in chat again. */
    public static void forgetLoginPrompt(java.util.UUID player) {
        if (player != null) {
            LOGIN_PROMPTED.remove(player);
        }
    }

    public static void send(Audience target, Translator translator, TranslationKey key, Object... args) {
        Component message = of(translator, key, args);
        if (!(target instanceof Player player)) {
            target.sendMessage(message);
            return;
        }
        // The "log in first" prompt reaches the chat once per join; every repeat goes to the action bar.
        if ((key == TranslationKey.AUTH_NEED_LOGIN || key == TranslationKey.AUTH_NEED_REGISTER)
                && player.getUniqueId() != null && !LOGIN_PROMPTED.add(player.getUniqueId())) {
            player.sendActionBar(message);
            return;
        }
        Delivery.Channel channel = Delivery.resolve(Delivery.kindOf(key), DeliverySettings.override(key),
                DeliverySettings.channel(Delivery.kindOf(key)), PlainTextComponentSerializer.plainText().serialize(message));
        if (channel == Delivery.Channel.CHAT) {
            player.sendMessage(message);
        } else if (channel != Delivery.Channel.NONE
                && THROTTLE.allow(player.getUniqueId(), key.key(), DeliverySettings.throttleMs())) {
            if (channel == Delivery.Channel.ACTIONBAR) {
                player.sendActionBar(message);
            } else {
                player.showTitle(Title.title(Component.empty(), message, DeliverySettings.titleTimes()));
            }
        }
    }

    public static Component of(Translator translator, TranslationKey key, Object... args) {
        if (key.tone() == Tone.ENTRY) {
            return plain(translator, key, args);
        }
        return prefixed(plain(translator, key, args));
    }

    /** The configured {@code theme.prefix} followed by the line; the line alone when the prefix is empty. */
    public static Component prefixed(Component body) {
        Component prefix = Theme.prefix();
        return prefix.equals(Component.empty()) ? body : Component.empty().append(prefix).append(Component.space()).append(body);
    }

    /** Prefixed line for text that is already translated or composed (status lines, URLs). */
    public static Component raw(String text, Tone tone) {
        return prefixed(Component.text(text, TextColor.color(Theme.tone(tone))));
    }

    public static Component plain(Translator translator, TranslationKey key, Object... args) {
        TextColor text = TextColor.color(Theme.tone(key.tone()));
        TextColor value = TextColor.color(Theme.valueColor(key.tone()));
        Component line = Component.empty();
        for (Translator.Part part : translator.parts(key, args)) {
            line = line.append(Component.text(part.text(), part.value() ? value : text));
        }
        return line;
    }
}
