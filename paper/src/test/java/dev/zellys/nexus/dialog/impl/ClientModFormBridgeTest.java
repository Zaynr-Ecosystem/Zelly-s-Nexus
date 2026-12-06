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
package dev.zellys.nexus.dialog.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.dialog.DialogFormField;
import dev.zellys.nexus.dialog.DialogFormValues;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

class ClientModFormBridgeTest {
    private static List<DialogFormField> fields() {
        return List.of(
            new DialogFormField.Text("name", Component.text("Name"), "x", 5),
            new DialogFormField.Toggle("on", Component.text("On"), false),
            new DialogFormField.Slider("n", Component.text("N"), 0f, 10f, 1f, 3f),
            new DialogFormField.Dropdown("d", Component.text("D"),
                List.of(new DialogFormField.Option("a", Component.text("A")), new DialogFormField.Option("b", Component.text("B"))), "a"));
    }

    @Test
    void everyFieldKindReachesTheModWithItsKey() {
        List<Map<String, Object>> model = ClientModDialogBridge.fieldModel(fields());
        assertEquals(List.of("text", "toggle", "slider", "dropdown"), model.stream().map(m -> m.get("type")).toList());
        assertEquals(List.of("name", "on", "n", "d"), model.stream().map(m -> m.get("key")).toList());
    }

    @Test
    void submittedValuesAreCheckedLikeThePaperPath() {
        DialogFormValues values = ClientModDialogBridge.formValues(fields(),
            Map.of("name", "ñandú-largo", "on", "true", "n", "99", "d", "zzz"));
        assertEquals("ñandú", values.text("name"), "cut to the max length, Unicode kept");
        assertTrue(values.toggle("on"));
        assertEquals(10f, values.number("n"), "slider clamped");
        assertEquals("a", values.choice("d"), "unknown option falls back to the initial one");
    }

    @Test
    void missingValuesKeepTheInitialOnes() {
        DialogFormValues values = ClientModDialogBridge.formValues(fields(), Map.of());
        assertEquals("x", values.text("name"));
        assertEquals(3f, values.number("n"));
    }
}
