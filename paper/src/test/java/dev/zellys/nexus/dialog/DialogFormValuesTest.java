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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.papermc.paper.dialog.DialogResponseView;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.junit.jupiter.api.Test;

class DialogFormValuesTest {

    private static final List<DialogFormField> FIELDS = List.of(
            new DialogFormField.Text("name", Component.text("Name"), "base", 16),
            new DialogFormField.Toggle("pvp", Component.text("PvP"), true),
            new DialogFormField.Slider("radius", Component.text("Radius"), 5f, 50f, 5f, 20f),
            new DialogFormField.Dropdown("home", Component.text("Home"), List.of(
                    new DialogFormField.Option("a", Component.text("A")),
                    new DialogFormField.Option("b", Component.text("B")),
                    new DialogFormField.Option("c", Component.text("C"))), "b"));

    @Test
    void paperValuesAreReadByKey() {
        DialogFormValues values = DialogFormValues.fromPaper(FIELDS, paperView(Map.of(
                "name", "castle", "pvp", false, "radius", 35f, "home", "c")));
        assertEquals("castle", values.text("name"));
        assertFalse(values.toggle("pvp"));
        assertEquals(35f, values.number("radius"));
        assertEquals("c", values.choice("home"));
    }

    @Test
    void paperMissingOrInvalidValuesFallBackToInitialAndClamp() {
        DialogFormValues values = DialogFormValues.fromPaper(FIELDS, paperView(Map.of(
                "radius", 500f, "home", "unknown")));
        assertEquals("base", values.text("name"));
        assertTrue(values.toggle("pvp"));
        assertEquals(50f, values.number("radius"));
        assertEquals("b", values.choice("home"));
    }

    @Test
    void cumulusValuesAreReadInFieldOrderAndDropdownIndexMapsToOptionId() {
        DialogFormValues values = DialogFormValues.fromCumulus(FIELDS, cumulusResponse("castle", false, 10f, 0));
        assertEquals("castle", values.text("name"));
        assertFalse(values.toggle("pvp"));
        assertEquals(10f, values.number("radius"));
        assertEquals("a", values.choice("home"));
    }

    @Test
    void cumulusOutOfRangeValuesFallBackToInitialAndClamp() {
        DialogFormValues values = DialogFormValues.fromCumulus(FIELDS, cumulusResponse(null, true, -3f, 9));
        assertEquals("base", values.text("name"));
        assertEquals(5f, values.number("radius"));
        assertEquals("b", values.choice("home"));
    }

    @Test
    void dropdownInitialIndexPointsAtInitialOption() {
        DialogFormField.Dropdown dropdown = (DialogFormField.Dropdown) FIELDS.get(3);
        assertEquals(1, dropdown.initialIndex());
    }

    private static DialogResponseView paperView(Map<String, Object> answers) {
        return (DialogResponseView) Proxy.newProxyInstance(
                DialogResponseView.class.getClassLoader(),
                new Class<?>[]{DialogResponseView.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getText" -> answers.get(args[0]) instanceof String s ? s : null;
                    case "getBoolean" -> answers.get(args[0]) instanceof Boolean b ? b : null;
                    case "getFloat" -> answers.get(args[0]) instanceof Float f ? f : null;
                    default -> null;
                });
    }

    private static CustomFormResponse cumulusResponse(Object... ordered) {
        Deque<Object> queue = new ArrayDeque<>();
        for (Object o : ordered) {
            queue.add(o == null ? "\0" : o);
        }
        return (CustomFormResponse) Proxy.newProxyInstance(
                CustomFormResponse.class.getClassLoader(),
                new Class<?>[]{CustomFormResponse.class},
                (proxy, method, args) -> {
                    if (args != null && args.length > 0) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    return switch (method.getName()) {
                        case "asInput" -> {
                            Object v = queue.poll();
                            yield "\0".equals(v) ? null : v;
                        }
                        case "asToggle", "asSlider", "asDropdown" -> queue.poll();
                        default -> null;
                    };
                });
    }
}
