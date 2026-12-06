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
package dev.zellys.nexus.auth;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.filter.AbstractFilter;

public final class CredentialLogFilter extends AbstractFilter {
    static final String MASK = "***";
    private static final Pattern COMMAND = Pattern.compile("(?s)(.*?issued server command: /)(\\S+)(.*)");
    private static final Set<String> SECRET_ROOTS = Set.of(
            "login", "l", "register", "reg", "changepassword", "changepw", "setpassword", "setpw",
            "unregister", "email", "pin", "totp", "otp", "recovery");
    private static final Set<String> AUTH_ROOTS = Set.of("auth");
    private static final Set<String> ZN_ROOTS = Set.of("zn");
    private static final Set<String> ZN_AUTH = Set.of("auth", "a");
    private static final Set<String> SECRET_SUBCOMMANDS = Set.of(
            "login", "register", "changepassword", "setpassword", "unregister", "email", "pin", "totp", "otp", "recovery");

    private CredentialLogFilter() {
        super(Result.NEUTRAL, Result.NEUTRAL);
    }

    public static CredentialLogFilter install() {
        CredentialLogFilter filter = new CredentialLogFilter();
        filter.start();
        context().getConfiguration().getRootLogger().addFilter(filter);
        return filter;
    }

    public void uninstall() {
        context().getConfiguration().getRootLogger().removeFilter(this);
        stop();
    }

    private static LoggerContext context() {
        return (LoggerContext) LogManager.getContext(false);
    }

    @Override
    public Result filter(LogEvent event) {
        if (event == null || event.getMessage() == null) {
            return Result.NEUTRAL;
        }
        String text = event.getMessage().getFormattedMessage();
        String masked = mask(text);
        if (masked.equals(text)) {
            return Result.NEUTRAL;
        }
        LogManager.getLogger(event.getLoggerName()).log(event.getLevel(), masked);
        return Result.DENY;
    }

    private static boolean isAdminReset(String[] args, int from) {
        return args.length > from + 1 && "admin".equalsIgnoreCase(args[from])
                && Set.of("reset", "resetcancel", "forcelogin").contains(args[from + 1].toLowerCase(Locale.ROOT));
    }

    static String mask(String message) {
        if (message == null) {
            return null;
        }
        Matcher matcher = COMMAND.matcher(message);
        if (!matcher.matches()) {
            return message;
        }
        String label = matcher.group(2);
        String root = label.substring(label.indexOf(':') + 1).toLowerCase(Locale.ROOT);
        String[] args = matcher.group(3).trim().isEmpty() ? new String[0] : matcher.group(3).trim().split("\\s+");
        int keep;
        if (SECRET_ROOTS.contains(root)) {
            keep = 0;
        } else if (AUTH_ROOTS.contains(root) && args.length > 0 && SECRET_SUBCOMMANDS.contains(args[0].toLowerCase(Locale.ROOT))) {
            keep = 1;
        } else if (AUTH_ROOTS.contains(root) && args.length > 3 && isAdminReset(args, 0)) {
            keep = 3;
        } else if (ZN_ROOTS.contains(root) && args.length > 4 && ZN_AUTH.contains(args[0].toLowerCase(Locale.ROOT))
                && isAdminReset(args, 1)) {
            keep = 4;
        } else if (ZN_ROOTS.contains(root) && args.length > 1 && "authdata".equalsIgnoreCase(args[0])) {
            keep = 2;
        } else if (ZN_ROOTS.contains(root) && args.length > 2 && "mydata".equalsIgnoreCase(args[0])
                && "delete".equalsIgnoreCase(args[1])) {
            keep = 2;
        } else if (ZN_ROOTS.contains(root) && args.length > 1 && "data".equalsIgnoreCase(args[0])) {
            keep = "delete".equalsIgnoreCase(args[1]) ? 3 : 2;
        } else if (ZN_ROOTS.contains(root) && args.length > 1 && ZN_AUTH.contains(args[0].toLowerCase(Locale.ROOT))
                && SECRET_SUBCOMMANDS.contains(args[1].toLowerCase(Locale.ROOT))) {
            keep = 2;
        } else {
            return message;
        }
        if (args.length <= keep) {
            return message;
        }
        StringBuilder out = new StringBuilder(matcher.group(1)).append(label);
        for (int i = 0; i < keep; i++) {
            out.append(' ').append(args[i]);
        }
        return out.append(' ').append(MASK).toString();
    }
}
