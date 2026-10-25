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

import dev.zellys.nexus.config.NexusConfig.ChatModerationSettings;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.bukkit.entity.Player;

public final class ChatModeration {
    private final ChatModerationSettings settings;
    private final Map<UUID, Long> lastMessageTimes = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastMessages = new ConcurrentHashMap<>();

    public record ModerationResult(boolean cancelled, String cancelReason, String processedMessage) {
        public static ModerationResult pass(String message) {
            return new ModerationResult(false, null, message);
        }

        public static ModerationResult block(String reason) {
            return new ModerationResult(true, reason, null);
        }
    }

    public ChatModeration(ChatModerationSettings settings) {
        this.settings = settings;
    }

    public void clearPlayer(UUID uuid) {
        if (uuid != null) {
            lastMessageTimes.remove(uuid);
            lastMessages.remove(uuid);
        }
    }

    public ModerationResult check(Player player, String rawMessage) {
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();

        // 1. Cooldown
        if (settings.cooldownSeconds() > 0) {
            String bypass = settings.cooldownBypassPermission();
            if (bypass == null || bypass.isBlank() || !player.hasPermission(bypass)) {
                Long last = lastMessageTimes.get(id);
                if (last != null) {
                    double elapsed = (now - last) / 1000.0;
                    if (elapsed < settings.cooldownSeconds()) {
                        double remaining = Math.round((settings.cooldownSeconds() - elapsed) * 10.0) / 10.0;
                        return ModerationResult.block("cooldown:" + remaining);
                    }
                }
            }
        }

        // 2. Anti-Duplicate
        if (settings.antiDuplicate()) {
            String last = lastMessages.get(id);
            if (last != null && last.equalsIgnoreCase(rawMessage.trim())) {
                return ModerationResult.block("duplicate");
            }
        }

        String message = rawMessage;

        // 3. Anti-Caps
        if (settings.antiCaps() && message.length() >= settings.antiCapsMinLength()) {
            int upperCount = 0;
            int letterCount = 0;
            for (char c : message.toCharArray()) {
                if (Character.isLetter(c)) {
                    letterCount++;
                    if (Character.isUpperCase(c)) {
                        upperCount++;
                    }
                }
            }
            if (letterCount > 0) {
                int percent = (upperCount * 100) / letterCount;
                if (percent >= settings.antiCapsMaxPercent()) {
                    message = message.toLowerCase(Locale.ROOT);
                }
            }
        }

        // 4. Swear Filter
        if (settings.swearFilterEnabled() && settings.swearFilterBlockedWords() != null && !settings.swearFilterBlockedWords().isEmpty()) {
            for (String blocked : settings.swearFilterBlockedWords()) {
                if (blocked != null && !blocked.isBlank()) {
                    Pattern pattern = Pattern.compile("(?i)\\b" + Pattern.quote(blocked) + "\\b");
                    if (pattern.matcher(message).find()) {
                        if (settings.swearFilterBlock()) {
                            return ModerationResult.block("swear");
                        } else {
                            message = pattern.matcher(message).replaceAll(settings.swearFilterReplacement());
                        }
                    }
                }
            }
        }

        lastMessageTimes.put(id, now);
        lastMessages.put(id, rawMessage.trim());
        return ModerationResult.pass(message);
    }
}
