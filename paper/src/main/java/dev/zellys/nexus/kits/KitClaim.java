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
package dev.zellys.nexus.kits;

/** Decides whether a kit may be claimed right now; no server types, so it is easy to test. */
public final class KitClaim {
    public enum Verdict { OK, COOLDOWN, ONE_TIME_USED, NO_FUNDS }

    private KitClaim() {
    }

    /**
     * @param lastUsed epoch seconds of the player's last claim, or null when never
     * @param bypass   true for admins, who ignore cooldown, one-time and price
     */
    public static Verdict check(long cooldownSeconds, KitRules rules, Long lastUsed, long now, boolean bypass, boolean canPay) {
        if (bypass) {
            return Verdict.OK;
        }
        if (rules.oneTime() && lastUsed != null) {
            return Verdict.ONE_TIME_USED;
        }
        if (cooldownLeft(cooldownSeconds, lastUsed, now) > 0) {
            return Verdict.COOLDOWN;
        }
        return rules.paid() && !canPay ? Verdict.NO_FUNDS : Verdict.OK;
    }

    public static long cooldownLeft(long cooldownSeconds, Long lastUsed, long now) {
        if (lastUsed == null || cooldownSeconds <= 0) {
            return 0L;
        }
        return Math.max(0L, lastUsed + cooldownSeconds - now);
    }
}
