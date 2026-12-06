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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import dev.zellys.nexus.dialog.impl.CumulusDialogBridge;
import dev.zellys.nexus.platform.BedrockFormSender;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.geysermc.cumulus.component.util.ComponentType;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.impl.custom.CustomFormImpl;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.cumulus.response.impl.CustomFormResponseImpl;
import org.geysermc.cumulus.response.result.ValidFormResponseResult;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

class CumulusDialogBridgeTest {

    @Test
    void showAuthReadsInputValuesSkippingPrecedingLabels() throws Exception {
        AtomicReference<Form> sentForm = new AtomicReference<>();
        BedrockFormSender sender = new BedrockFormSender() {
            @Override
            public boolean sendForm(Player player, Form form) {
                sentForm.set(form);
                return true;
            }

            @Override
            public boolean closeForm(Player player) {
                return true;
            }
        };

        Plugin plugin = stubPlugin();
        Player player = stubPlayer();
        CumulusDialogBridge bridge = new CumulusDialogBridge(plugin, sender, new RecordingDialogBridge());

        AtomicReference<List<String>> submitted = new AtomicReference<>();
        List<Component> body = List.of(
                Component.text("Welcome to the server."),
                Component.text("Enter your credentials below.")
        );
        List<DialogTextField> fields = List.of(
                DialogTextField.of("password", Component.text("Password"), "", "Submit"),
                DialogTextField.of("confirm", Component.text("Confirm"), "", "Submit")
        );

        boolean ok = bridge.showAuth(player, Component.text("Auth"), body, fields, submitted::set);
        assertTrue(ok);

        CustomForm form = assertInstanceOf(CustomForm.class, sentForm.get());
        CustomFormImpl impl = assertInstanceOf(CustomFormImpl.class, form);
        assertEquals(4, form.content().size());
        assertEquals(ComponentType.LABEL, form.content().get(0).type());
        assertEquals(ComponentType.LABEL, form.content().get(1).type());
        assertEquals(ComponentType.INPUT, form.content().get(2).type());
        assertEquals(ComponentType.INPUT, form.content().get(3).type());

        JsonArray raw = new JsonArray();
        raw.add(JsonNull.INSTANCE);
        raw.add(JsonNull.INSTANCE);
        raw.add("Str0ngPass!");
        raw.add("ConfirmPass!");
        List<Object> responses = Arrays.asList(null, null, "Str0ngPass!", "ConfirmPass!");
        List<ComponentType> types = List.of(
                ComponentType.LABEL,
                ComponentType.LABEL,
                ComponentType.INPUT,
                ComponentType.INPUT
        );

        CustomFormResponse response = CustomFormResponseImpl.of(responses, raw, types);
        impl.callResultHandler(ValidFormResponseResult.of(response));

        assertEquals(List.of("Str0ngPass!", "ConfirmPass!"), submitted.get());
    }

    @Test
    @SuppressWarnings("unchecked")
    void paperPluginYmlDeclaresOptionalFloodgateWithJoinClasspath() throws Exception {
        try (InputStream in = CumulusDialogBridge.class.getClassLoader().getResourceAsStream("paper-plugin.yml")) {
            assertNotNull(in, "paper-plugin.yml must be present on classpath");
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            java.util.Map<String, Object> root = new Yaml().load(text);
            java.util.Map<String, Object> dependencies = (java.util.Map<String, Object>) root.get("dependencies");
            assertNotNull(dependencies);
            java.util.Map<String, Object> server = (java.util.Map<String, Object>) dependencies.get("server");
            assertNotNull(server);
            java.util.Map<String, Object> floodgate = (java.util.Map<String, Object>) server.get("floodgate");
            assertNotNull(floodgate, "paper-plugin.yml must declare optional floodgate dependency");
            assertEquals("BEFORE", floodgate.get("load"));
            assertEquals(Boolean.FALSE, floodgate.get("required"));
            assertEquals(Boolean.TRUE, floodgate.get("join-classpath"));
        }
    }

    private static Plugin stubPlugin() {
        org.bukkit.Server server = (org.bukkit.Server) Proxy.newProxyInstance(
                org.bukkit.Server.class.getClassLoader(),
                new Class<?>[]{org.bukkit.Server.class},
                (p, m, a) -> "isOwnedByCurrentRegion".equals(m.getName()) ? true : defaultValue(m.getReturnType())
        );
        return (Plugin) Proxy.newProxyInstance(
                Plugin.class.getClassLoader(),
                new Class<?>[]{Plugin.class},
                (p, m, a) -> "getServer".equals(m.getName()) ? server : defaultValue(m.getReturnType())
        );
    }

    private static Player stubPlayer() {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, a) -> defaultValue(m.getReturnType())
        );
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        if (type == float.class) return 0.0f;
        return null;
    }
}
