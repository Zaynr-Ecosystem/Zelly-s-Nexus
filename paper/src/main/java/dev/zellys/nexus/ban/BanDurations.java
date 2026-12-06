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
package dev.zellys.nexus.ban;

import java.time.Duration;
import java.util.Date;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BanDurations {
    private static final Pattern UNIT = Pattern.compile("(\\d+)([smhdw])");
    private static final Set<String> PERMANENT = Set.of("perm", "permanent", "never");

    private BanDurations() {
    }

    public static boolean isPermanent(String raw) {
        return raw != null && PERMANENT.contains(raw.trim().toLowerCase(Locale.ROOT));
    }

    public static boolean matches(String raw) {
        if (raw == null) {
            return false;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return false;
        }
        if (isPermanent(value)) {
            return true;
        }
        if (value.chars().allMatch(Character::isDigit)) {
            return true;
        }
        return parseUnits(value) != null;
    }

    public static Duration parse(String raw) {
        if (isPermanent(raw)) {
            return null;
        }
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (!value.isEmpty() && value.chars().allMatch(Character::isDigit)) {
            return Duration.ofMinutes(Long.parseLong(value));
        }
        Long seconds = parseUnits(value);
        if (seconds == null) {
            throw new IllegalArgumentException("Invalid duration: " + raw);
        }
        return Duration.ofSeconds(seconds);
    }

    public static String format(Duration duration) {
        return human(duration);
    }

    public static String human(Duration duration) {
        if (duration == null) {
            return "perm";
        }
        long seconds = Math.max(0L, duration.getSeconds());
        if (seconds == 0L) {
            return "0s";
        }
        long days = seconds / 86400L;
        long hours = (seconds % 86400L) / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long rest = seconds % 60L;
        StringBuilder out = new StringBuilder();
        if (days > 0L) {
            out.append(days).append('d').append(' ');
        }
        if (hours > 0L) {
            out.append(hours).append('h').append(' ');
        }
        if (minutes > 0L) {
            out.append(minutes).append('m').append(' ');
        }
        if (rest > 0L && days == 0L) {
            out.append(rest).append('s').append(' ');
        }
        return out.toString().trim();
    }

    public static String remaining(Date expires) {
        if (expires == null) {
            return "perm";
        }
        return human(Duration.ofMillis(Math.max(0L, expires.getTime() - System.currentTimeMillis())));
    }

    private static Long parseUnits(String value) {
        Matcher matcher = UNIT.matcher(value);
        long total = 0L;
        int end = 0;
        boolean found = false;
        while (matcher.find()) {
            if (matcher.start() != end) {
                return null;
            }
            found = true;
            total += Long.parseLong(matcher.group(1)) * unitSeconds(matcher.group(2).charAt(0));
            end = matcher.end();
        }
        return found && end == value.length() ? total : null;
    }

    private static long unitSeconds(char unit) {
        return switch (unit) {
            case 's' -> 1L;
            case 'm' -> 60L;
            case 'h' -> 3600L;
            case 'd' -> 86400L;
            case 'w' -> 604800L;
            default -> 0L;
        };
    }
}
