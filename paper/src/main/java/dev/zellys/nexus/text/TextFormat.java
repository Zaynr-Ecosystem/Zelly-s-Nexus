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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class TextFormat {
    private TextFormat() {
    }

    public static Component parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Component.empty();
        }
        if (raw.contains("&") || raw.contains("§")) {
            return LegacyComponentSerializer.legacyAmpersand().deserialize(raw.replace('§', '&'));
        }
        return MiniMessage.miniMessage().deserialize(raw);
    }

    public static Component parse(String raw, Map<String, String> placeholders) {
        if (raw == null || raw.isBlank()) {
            return Component.empty();
        }
        if (placeholders == null || placeholders.isEmpty()) {
            return parse(raw);
        }
        if (raw.contains("&") || raw.contains("§")) {
            Component component = LegacyComponentSerializer.legacyAmpersand().deserialize(raw.replace('§', '&'));
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                String key = entry.getKey();
                if (key == null || key.isEmpty()) {
                    continue;
                }
                String token = key.startsWith("<") && key.endsWith(">") ? key : "<" + key + ">";
                String value = entry.getValue() != null ? entry.getValue() : "";
                component = component.replaceText(builder -> builder.matchLiteral(token).replacement(Component.text(value)));
            }
            return component;
        }
        List<TagResolver> resolvers = new ArrayList<>(placeholders.size());
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isEmpty()) {
                continue;
            }
            String tagKey = key.startsWith("<") && key.endsWith(">") && key.length() > 2
                    ? key.substring(1, key.length() - 1)
                    : key;
            String value = entry.getValue() != null ? entry.getValue() : "";
            resolvers.add(Placeholder.unparsed(tagKey, value));
        }
        return MiniMessage.miniMessage().deserialize(raw, TagResolver.resolver(resolvers));
    }
}
