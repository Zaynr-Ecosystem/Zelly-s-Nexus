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

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.screens.ScreenKind;
import dev.zellys.nexus.screens.ScreenSettings;
import dev.zellys.nexus.text.TextFormat;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;

/** Renders every disconnect screen: bans, kicks, suspensions, shutdowns, whitelist and full server. */
public final class BanScreens {
    private static final List<String> PLACEHOLDERS = List.of(
            "user", "staff", "reason", "server", "date", "expires", "remaining", "duration",
            "help-url", "appeal-url", "store-url", "discord-url", "ban-id", "eta", "players", "max-players");
    /** A line using one of these is hidden while the value is blank. */
    private static final List<String> OPTIONAL = List.of("help-url", "appeal-url", "store-url", "discord-url", "ban-id");

    private final Supplier<Translator> translators;
    private final Supplier<ScreenSettings> settings;
    private final Supplier<String> serverName;

    public BanScreens(Supplier<Translator> translators, Supplier<ScreenSettings> settings, Supplier<String> serverName) {
        this.translators = translators;
        this.settings = settings;
        this.serverName = serverName;
    }

    public boolean enabled() {
        return settings.get().enabled();
    }

    public Component banPerm(String user, String staff, String reason, Date created, String banId) {
        return render(ScreenKind.BAN, values(user, staff, reason, created, null, banId));
    }

    public Component banTemp(String user, String staff, String reason, Date created, Date expires, String banId) {
        return render(ScreenKind.TEMPBAN, values(user, staff, reason, created, expires, banId));
    }

    public Component kick(String user, String staff, String reason) {
        return render(ScreenKind.KICK, values(user, staff, reason, null, null, null));
    }

    public Component suspend(String user, String staff, String reason, Date created, Date expires, String banId) {
        return render(ScreenKind.SUSPEND, values(user, staff, reason, created, expires, banId));
    }

    /** The text a screen uses now: the custom template, or the language default when none is set. */
    public String template(ScreenKind kind) {
        String custom = settings.get().template(kind);
        return custom.isBlank() ? translators.get().get(kind.text()) : custom;
    }

    /** Placeholder values of a ban-like event; the caller may add more before rendering. */
    public Map<String, String> values(String user, String staff, String reason, Date created, Date expires, String banId) {
        Translator t = translators.get();
        Duration span = created != null && expires != null
                ? Duration.ofMillis(expires.getTime() - created.getTime())
                : null;
        Map<String, String> values = new LinkedHashMap<>();
        values.put("user", user);
        values.put("staff", staff);
        values.put("reason", reason);
        values.put("date", format(created));
        values.put("expires", expires != null ? format(expires) : t.get(TranslationKey.SCREENS_NEVER));
        values.put("remaining", BanDurations.remaining(expires));
        values.put("duration", BanDurations.format(span));
        values.put("ban-id", banId);
        return values;
    }

    public Component render(ScreenKind kind, Map<String, String> values) {
        ScreenSettings current = settings.get();
        Map<String, String> placeholders = new LinkedHashMap<>();
        for (String name : PLACEHOLDERS) {
            String value = values.get(name);
            placeholders.put(name, value != null ? value : "");
        }
        String server = serverName.get();
        // The shipped default reads in the server's language; a name the owner typed is used as is.
        String shownServer = server.isBlank() || server.equals("the server")
            ? translators.get().get(dev.zellys.nexus.common.translation.TranslationKey.DIALOG_THIS_SERVER) : server;
        placeholders.put("server", shownServer);
        placeholders.put("server-start", shownServer.isEmpty() || shownServer.equals(server) ? shownServer
            : shownServer.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + shownServer.substring(1));
        for (String link : ScreenSettings.LINKS) {
            placeholders.put(link + "-url", current.link(link));
        }
        List<String> kept = new ArrayList<>();
        for (String line : template(kind).split("\n", -1)) {
            if (OPTIONAL.stream().noneMatch(name -> line.contains("<" + name + ">") && placeholders.get(name).isBlank())) {
                kept.add(line.replaceFirst("^((?:<(?!server>)[^<>]+>)*)<server>", "$1<server-start>"));
            }
        }
        return TextFormat.parse(String.join("\n", kept), placeholders);
    }

    private String format(Date date) {
        return date != null ? new SimpleDateFormat(settings.get().dateFormat()).format(date) : "";
    }
}
