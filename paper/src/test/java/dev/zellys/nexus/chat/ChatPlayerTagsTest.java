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
package dev.zellys.nexus.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class ChatPlayerTagsTest {

    private static final String ACTION_PAYLOAD = "<click:run_command:/op evil><hover:show_text:'trap'><insert:/op evil>"
            + "<font:uniform><nbt:block:'0 0 0':Items>x</nbt><selector:@a><score:@p:obj><keybind:key.jump>"
            + "<lang:block.minecraft.stone><newline>Hi</font></insert></hover></click>";

    @Test
    void actionAndDataTagsStayLiteralForEveryPermissionLevel() {
        for (boolean color : new boolean[]{false, true}) {
            for (boolean mini : new boolean[]{false, true}) {
                Component out = ChatModule.playerMessage(ACTION_PAYLOAD, color, mini);
                assertNoActions(out);
                String plain = PlainTextComponentSerializer.plainText().serialize(out);
                assertTrue(plain.contains("<click:run_command:/op evil>"), plain);
                assertTrue(plain.contains("<newline>"), plain);
            }
        }
    }

    @Test
    void withoutPermissionsEveryTagIsLiteral() {
        Component out = ChatModule.playerMessage("<red><bold>Hi", false, false);
        assertEquals("<red><bold>Hi", PlainTextComponentSerializer.plainText().serialize(out));
        assertNull(out.color());
    }

    @Test
    void colorPermissionAllowsColorsAndDecorationsOnly() {
        Component out = ChatModule.playerMessage("<red><bold>Hi</bold><gradient:red:blue>G</gradient>", true, false);
        String plain = PlainTextComponentSerializer.plainText().serialize(out);
        assertEquals("Hi<gradient:red:blue>G</gradient>", plain);
        assertTrue(hasStyle(out, null, false, NamedTextColor.RED, TextDecoration.BOLD));
    }

    @Test
    void miniMessagePermissionAddsGradientRainbowAndTransition() {
        Component out = ChatModule.playerMessage("<gradient:red:blue>G</gradient><rainbow>R</rainbow><transition:red:blue:0.5>T</transition>", false, true);
        assertEquals("GRT", PlainTextComponentSerializer.plainText().serialize(out));
    }

    private static boolean hasStyle(Component c, Object inheritedColor, boolean inheritedDeco, NamedTextColor color, TextDecoration deco) {
        Object effectiveColor = c.color() != null ? c.color() : inheritedColor;
        boolean effectiveDeco = c.decoration(deco) == TextDecoration.State.NOT_SET
                ? inheritedDeco
                : c.decoration(deco) == TextDecoration.State.TRUE;
        if (color.equals(effectiveColor) && effectiveDeco && c.children().isEmpty()) {
            return true;
        }
        for (Component child : c.children()) {
            if (hasStyle(child, effectiveColor, effectiveDeco, color, deco)) {
                return true;
            }
        }
        return false;
    }

    private static void assertNoActions(Component c) {
        assertNull(c.clickEvent());
        assertNull(c.hoverEvent());
        assertNull(c.insertion());
        Key font = c.font();
        assertNull(font);
        assertFalse(c.getClass().getSimpleName().matches(".*(Nbt|Selector|Score|Keybind|Translatable).*"), c.getClass().getName());
        for (Component child : c.children()) {
            assertNoActions(child);
        }
    }
}
