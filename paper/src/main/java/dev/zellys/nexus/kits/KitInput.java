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

/** Reads the numbers an admin types in a kit dialog or command; a bad or negative text gives -1. */
public final class KitInput {
    private KitInput() {
    }

    public static int integer(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static long seconds(String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    public static double price(String text) {
        try {
            double value = Double.parseDouble(text.trim().replace(',', '.'));
            return Double.isFinite(value) ? value : -1.0;
        } catch (NumberFormatException e) {
            return -1.0;
        }
    }

    public static boolean bool(String text) {
        String t = text.trim().toLowerCase(java.util.Locale.ROOT);
        return t.equals("true") || t.equals("on") || t.equals("yes") || t.equals("si") || t.equals("sí");
    }
}
