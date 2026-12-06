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
package dev.zellys.nexus.integration;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/** Reads {@code GuardApi.claimsOf} by reflection, so Nexus runs with any Guard version or without it. */
final class GuardClaims {
    private static final String API = ReflectionRegistry.GUARD_API;

    private GuardClaims() {
    }

    /** {@code claims} and {@code locks} of the player, or null when Guard cannot report them. */
    static Map<String, Integer> summary(UUID player, Object guardApi) {
        if (guardApi == null) {
            return null;
        }
        try {
            for (Class<?> type : guardApi.getClass().getInterfaces()) {
                if (type.getName().equals(API)) {
                    return count((List<?>) type.getMethod("claimsOf", UUID.class).invoke(guardApi, player));
                }
            }
            return null;
        } catch (NoSuchMethodException older) {
            return null;
        } catch (ReflectiveOperationException | ClassCastException e) {
            Logger.getLogger("ZellysNexus").warning(ConsoleLog.text(TranslationKey.CONSOLE_GUARD_CLAIMS_FAILED, e));
            return null;
        }
    }

    static Map<String, Integer> count(List<?> claims) throws ReflectiveOperationException {
        int locks = 0;
        for (Object claim : claims) {
            Method accessor = PublicReflect.method(claim.getClass(), "locks");
            accessor.setAccessible(true);
            locks += (Integer) accessor.invoke(claim);
        }
        return Map.of("claims", claims.size(), "locks", locks);
    }
}
