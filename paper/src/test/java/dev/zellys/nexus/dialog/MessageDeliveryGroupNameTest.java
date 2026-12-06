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

import dev.zellys.nexus.common.delivery.Delivery;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MessageDeliveryGroupNameTest {

    @Test
    void messagePreviewsFitTheirButtonAndShortOnesStayWhole() {
        assertEquals("Home saved.", MessageDeliveryDialog.preview("Home saved.", "Chat", 600));
        String shown = MessageDeliveryDialog.preview(
                "You do not have permission to teleport to that warp right now.", "Action bar", 600);
        assertEquals(true, shown.endsWith("\u2026"), shown);
        assertEquals(true, DialogWidth.fits(net.kyori.adventure.text.Component.text(shown + ": Action bar"), 600), shown);
    }

    @Test
    void everyPerMessageGroupHasAName() {
        List<String> missing = new ArrayList<>();
        for (String language : List.of("en", "es")) {
            Translator translator = new Translator(language);
            Delivery.catalogue().keySet().stream().map(key -> key.key().split("[.]")[0]).distinct().forEach(group -> {
                if (MessageDeliveryDialog.groupName(translator, group).contains("delivery.group.")) {
                    missing.add(language + ":" + group);
                }
            });
        }
        assertEquals(List.of(), missing);
    }
}
