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

import java.util.List;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

class DialogLayoutTest {
    private static DialogButton b(String id) {
        return new DialogButton(id, Component.text(id), null, null);
    }

    @Test
    void bulkFirstFooterLastFooterRowPrevExitNext() {
        var layout = DialogChrome.vanillaLayout(List.of(
                b("opt_a"), b("next"), b("section_x"), b("opt_b"),
                b("apply_recommended"), b("prev_disabled"), b("delete_all")), b("back"), 2);
        List<String> ids = layout.grid().stream().map(DialogButton::id).toList();
        assertEquals(List.of("apply_recommended", "opt_a", "opt_b", "delete_all",
                "spacer", "spacer", "prev_disabled", "back", "next"), ids);
        assertEquals(3, layout.columns());
    }
}
