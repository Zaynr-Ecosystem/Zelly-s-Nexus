/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.ban;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.TextFormat;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Date;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;

public final class BanScreens {
    private final Supplier<Translator> translators;
    private final NexusConfig.BanSettings settings;

    public BanScreens(Supplier<Translator> translators, NexusConfig.BanSettings settings) {
        this.translators = translators;
        this.settings = settings;
    }

    public Component banPerm(String user, String staff, String reason, Date created) {
        return render(TranslationKey.BAN_SCREEN_PERM, user, staff, reason, created, null);
    }

    public Component banTemp(String user, String staff, String reason, Date created, Date expires) {
        return render(TranslationKey.BAN_SCREEN_TEMP, user, staff, reason, created, expires);
    }

    public Component kick(String reason) {
        return render(TranslationKey.BAN_SCREEN_KICK, null, null, reason, null, null);
    }

    public Component suspend(String user, String staff, String reason, Date created, Date expires) {
        return render(TranslationKey.BAN_SCREEN_SUSPEND, user, staff, reason, created, expires);
    }

    private Component render(TranslationKey key, String user, String staff, String reason, Date created, Date expires) {
        String raw = translators.get().get(key);
        Duration span = created != null && expires != null
                ? Duration.ofMillis(expires.getTime() - created.getTime())
                : null;
        raw = replace(raw, "user", user);
        raw = replace(raw, "staff", staff);
        raw = replace(raw, "reason", reason);
        raw = replace(raw, "server", settings.serverName());
        raw = replace(raw, "date", format(created));
        raw = replace(raw, "expires", expires != null ? format(expires) : "Never");
        raw = replace(raw, "remaining", BanDurations.remaining(expires));
        raw = replace(raw, "duration", BanDurations.format(span));
        raw = replace(raw, "help-url", settings.helpUrl());
        raw = replace(raw, "appeal-url", settings.appealUrl());
        raw = replace(raw, "store-url", settings.storeUrl());
        return TextFormat.parse(raw);
    }

    private String format(Date date) {
        return date != null ? new SimpleDateFormat(settings.dateFormat()).format(date) : "";
    }

    private static String replace(String raw, String placeholder, String value) {
        return raw.replace("<" + placeholder + ">", value != null ? value : "");
    }
}
