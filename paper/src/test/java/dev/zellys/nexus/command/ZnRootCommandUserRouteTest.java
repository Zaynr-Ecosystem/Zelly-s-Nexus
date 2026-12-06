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
package dev.zellys.nexus.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class ZnRootCommandUserRouteTest {

    @Test
    void userRouteIsHandled() throws Exception {
        Translator translator = new Translator("en");
        ZnRootCommand command = new ZnRootCommand(translator);
        List<Component> messages = new ArrayList<>();
        CommandSourceStack source = createSource(createPlayer(messages));

        // plugin-less root: use-menus unknown, so user stays suggested (the use-menus model is covered below)

        command.execute(source, new String[] {"user"});

        String unknown = translator.get(TranslationKey.CMD_UNKNOWN_SUB, "user");
        boolean reportedUnknown = messages.stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .anyMatch(text -> text.contains(unknown));
        assertFalse(reportedUnknown, "/zn user was reported as an unknown subcommand");
        assertFalse(messages.isEmpty(), "/zn user produced no output");
    }

    @Test
    void bareModuleOpensItsMenuAndHelpIsGeneric() throws Exception {
        Translator translator = new Translator("en");
        ZnRootCommand command = new ZnRootCommand(translator);
        List<String> received = new ArrayList<>();
        command.registerHandler("homes", null, new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                received.add(String.join(" ", args));
            }

            @Override
            public java.util.Collection<String> suggest(CommandSourceStack source, String[] args) {
                return List.of("menu", "list");
            }
        });
        List<Component> messages = new ArrayList<>();
        CommandSourceStack source = createSource(createPlayer(messages));

        command.execute(source, new String[] {"homes"});
        assertEquals(List.of("menu"), received, "bare /zn homes must open the menu");

        command.execute(source, new String[] {"homes", "help"});
        assertEquals(1, received.size(), "/zn homes help is answered by the root, not the handler");
        String all = messages.stream().map(PlainTextComponentSerializer.plainText()::serialize).collect(java.util.stream.Collectors.joining(" | "));
        assertTrue(all.contains("Help: /zn homes"), all);
        assertTrue(all.contains("/zn homes set base"), all);
    }

    private static Player createPlayer(List<Component> messages) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if (name.equals("hasPermission")) {
                        return true;
                    }
                    if (name.equals("getName")) {
                        return "TestPlayer";
                    }
                    if ((name.equals("sendMessage") || name.equals("sendActionBar")) && args != null && args.length > 0 && args[0] instanceof Component component) {
                        messages.add(component);
                        return null;
                    }
                    if (name.equals("toString")) {
                        return "TestPlayer";
                    }
                    if (name.equals("hashCode")) {
                        return 1;
                    }
                    if (name.equals("equals")) {
                        return proxy == args[0];
                    }
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) {
                        return false;
                    }
                    if (returnType == int.class) {
                        return 0;
                    }
                    if (returnType == long.class) {
                        return 0L;
                    }
                    return null;
                }
        );
    }

    private static CommandSourceStack createSource(Player player) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getSender")) {
                        return player;
                    }
                    if (method.getName().equals("equals")) {
                        return proxy == args[0];
                    }
                    if (method.getName().equals("hashCode")) {
                        return 1;
                    }
                    if (method.getName().equals("toString")) {
                        return "TestCommandSourceStack";
                    }
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) {
                        return false;
                    }
                    if (returnType == int.class) {
                        return 0;
                    }
                    if (returnType == long.class) {
                        return 0L;
                    }
                    return null;
                }
        );
    }
}
