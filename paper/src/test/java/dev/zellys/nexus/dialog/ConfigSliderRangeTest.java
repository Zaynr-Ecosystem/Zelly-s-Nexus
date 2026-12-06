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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Rule 2: a whole-number option can be raised well past its current value from the menu, and never goes negative by itself. */
class ConfigSliderRangeTest {
    private static DialogFormField.Slider sliderFor(String key, int value) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(key, value);
        DialogFormField field = ConfigEditorDialog.formField(null, "toolkit", yaml, key, "Label");
        assertTrue(field instanceof DialogFormField.Slider, "a small whole number is a slider");
        return (DialogFormField.Slider) field;
    }

    @Test
    void aThreeHundredSecondOptionCanBeRaisedPastSixHundred() {
        assertEquals(3000f, sliderFor("tpa-timeout-seconds", 300).max());
    }

    @Test
    void aPositiveOptionStartsAtZero() {
        assertEquals(0f, sliderFor("near-radius", 100).min());
    }
}
