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

import java.util.LinkedHashMap;
import java.util.Map;

/** What a kit asks of the player who claims it: a price, a single claim, and the first-join gift. */
public record KitRules(double price, boolean oneTime, boolean firstJoin) {
    public static final KitRules NONE = new KitRules(0.0, false, false);
    /** Upper bound for a price typed in a dialog, so a typo cannot create an unpayable kit. */
    public static final double MAX_PRICE = 1_000_000_000.0;

    public KitRules {
        price = Double.isFinite(price) ? Math.max(0.0, Math.min(MAX_PRICE, price)) : 0.0;
    }

    public boolean paid() {
        return price > 0.0;
    }

    public Map<String, Object> encode() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("price", price);
        out.put("one-time", oneTime);
        out.put("first-join", firstJoin);
        return out;
    }

    public static KitRules decode(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return NONE;
        }
        double price = map.get("price") instanceof Number n ? n.doubleValue() : 0.0;
        return new KitRules(price, Boolean.TRUE.equals(map.get("one-time")), Boolean.TRUE.equals(map.get("first-join")));
    }
}
