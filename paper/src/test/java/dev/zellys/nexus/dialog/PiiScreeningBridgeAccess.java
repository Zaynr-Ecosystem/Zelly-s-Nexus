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
package dev.zellys.nexus.dialog;

/** Test access to the package-private screening rule. */
public final class PiiScreeningBridgeAccess {
    private PiiScreeningBridgeAccess() {}

    public static boolean screened(String key, boolean locked) {
        return PiiScreeningBridge.screened(key, locked);
    }
}
