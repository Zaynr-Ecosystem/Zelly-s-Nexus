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

import java.util.Map;
import org.jetbrains.annotations.NotNull;

public record DialogActionContext(
    int slot,
    @NotNull String clickType,
    @NotNull Map<String, String> values
) {
    public static final DialogActionContext EMPTY = new DialogActionContext(-1, "LEFT", Map.of());

    public DialogActionContext {
        clickType = (clickType == null || clickType.isBlank()) ? "LEFT" : clickType;
        values = values == null ? Map.of() : Map.copyOf(values);
    }

    public @NotNull String value(@NotNull String key) {
        return values.getOrDefault(key, "");
    }
}
