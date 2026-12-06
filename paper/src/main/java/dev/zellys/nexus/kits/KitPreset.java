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

import java.util.List;
import java.util.Map;

/** A starting point for a new kit: what is in it, before the admin changes anything. */
public record KitPreset(String id, List<Piece> pieces) {
    /** One stack of a preset; enchantments are vanilla keys (for example "sharpness") with the wanted level. */
    public record Piece(String material, int amount, Map<String, Integer> enchantments) {
        public Piece(String material, int amount) {
            this(material, amount, Map.of());
        }
    }
}
