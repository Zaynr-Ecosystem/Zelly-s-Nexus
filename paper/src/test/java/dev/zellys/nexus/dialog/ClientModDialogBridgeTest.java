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

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.dialog.impl.ClientModDialogBridge;
import dev.zellys.nexus.integration.ClientModBridge;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

final class ClientModDialogBridgeTest {
    private static final Gson GSON = new Gson();

    private ZellysNexus plugin;
    private UUID playerId;
    private Player player;
    private List<SentPayload> sent;
    private RecordingDialogBridge delegate;
    private ClientModDialogBridge bridge;

    @BeforeEach
    void setUp() throws Exception {
        Server server = (Server) Proxy.newProxyInstance(
            Server.class.getClassLoader(),
            new Class<?>[]{Server.class},
            (p, m, args) -> switch (m.getName()) {
                case "isOwnedByCurrentRegion", "isGlobalTickThread", "isPrimaryThread" -> true;
                case "getLogger" -> Logger.getLogger("ClientModDialogBridgeTest");
                case "getName" -> "TestServer";
                case "getVersion" -> "1.0.0";
                default -> defaultValue(m.getReturnType());
            });

        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        Field serverField = JavaPlugin.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(plugin, server);

        PluginDescriptionFile description = new PluginDescriptionFile(
            "ZellysNexus", "0.1.0", "dev.zellys.nexus.ZellysNexus");
        Field descField = JavaPlugin.class.getDeclaredField("description");
        descField.setAccessible(true);
        descField.set(plugin, description);
        Field metaField = JavaPlugin.class.getDeclaredField("pluginMeta");
        metaField.setAccessible(true);
        metaField.set(plugin, description);

        playerId = UUID.randomUUID();
        player = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (p, m, args) -> switch (m.getName()) {
                case "getUniqueId" -> playerId;
                case "getName" -> "Tester";
                case "isOnline" -> true;
                default -> defaultValue(m.getReturnType());
            });

        sent = new ArrayList<>();
        delegate = new RecordingDialogBridge();
        bridge = new ClientModDialogBridge(plugin, delegate, (p, type, data) -> sent.add(new SentPayload(type, data)));
        ClientModDialogBridge.onClose(playerId);
    }

    @AfterEach
    void tearDown() throws Exception {
        ClientModDialogBridge.onClose(playerId);
        delegate.clear();
        Field instField = ClientModBridge.class.getDeclaredField("instance");
        instField.setAccessible(true);
        instField.set(null, null);
    }

    @Test
    void liveSearchSendsHiddenResultsInsideThePayloadLimit() {
        List<LiveResult> results = new ArrayList<>();
        String explanation = "x".repeat(400);
        for (int i = 0; i < 500; i++) {
            results.add(new LiveResult(new DialogButton("result_" + i, Component.text("Setting " + i),
                    Component.text(explanation), p -> {}), "module setting " + i));
        }

        bridge.showLiveSearch(player, Component.text("Search"), List.of(), DialogTextField.of("q", Component.text("Name"), ""),
                List.of(), results, new LiveSearchOptions(2, 12, "No results"), null, 2, typed -> {});

        String json = sent.get(0).data();
        assertTrue(json.length() <= 260_000, "payload too long: " + json.length());
        JsonObject model = GSON.fromJson(json, JsonObject.class);
        assertEquals("true", model.getAsJsonObject("properties").get("liveSearch").getAsString());
        assertEquals(500, model.getAsJsonArray("items").size());
    }

    @Test
    void showValueInputDispatchesSubmitInputAndValues() {
        AtomicReference<String> submitted = new AtomicReference<>();
        DialogTextField field = DialogTextField.of("home", Component.text("Home Name"), "base", "Save");

        bridge.showValueInput(player, Component.text("Create Home"), List.of(), field, submitted::set, null);

        assertEquals(1, sent.size());
        assertEquals("open", sent.get(0).type());
        JsonObject model = GSON.fromJson(sent.get(0).data(), JsonObject.class);
        String menuId = model.get("menuId").getAsString();
        JsonObject props = model.getAsJsonObject("properties");
        assertEquals("home", props.get("inputKey").getAsString());
        assertEquals("Home Name", props.get("inputLabel").getAsString());
        assertEquals("base", props.get("inputInitialValue").getAsString());
        assertEquals("Save", props.get("inputConfirmLabel").getAsString());

        String actionPayload = GSON.toJson(Map.of(
            "menuId", menuId,
            "actionId", "submit_input",
            "slot", -1,
            "clickType", "SUBMIT",
            "values", Map.of("value", "citadel")
        ));
        ClientModDialogBridge.onAction(plugin, player, actionPayload);

        assertEquals("citadel", submitted.get());
        assertTrue(delegate.invocations().isEmpty());
    }

    @Test
    void subsequentShowReusesMenuIdAndEmitsUpdateAndActionContext() {
        AtomicReference<DialogActionContext> capturedCtx = new AtomicReference<>();
        DialogButton btn = new DialogButton(
            "clans",
            Component.text("Clans"),
            null,
            null,
            (p, ctx) -> capturedCtx.set(ctx)
        );

        bridge.showMultiAction(player, Component.text("First"), List.of(), List.of(btn));
        assertEquals("open", sent.get(0).type());
        String firstMenuId = GSON.fromJson(sent.get(0).data(), JsonObject.class).get("menuId").getAsString();

        bridge.showMultiAction(player, Component.text("Refreshed"), List.of(), List.of(btn));
        assertEquals(2, sent.size());
        assertEquals("update", sent.get(1).type());
        JsonObject updatedModel = GSON.fromJson(sent.get(1).data(), JsonObject.class);
        assertEquals(firstMenuId, updatedModel.get("menuId").getAsString());
        assertEquals("Refreshed", updatedModel.get("title").getAsString());
        JsonObject item = updatedModel.getAsJsonArray("items").get(0).getAsJsonObject();
        assertEquals("Clans", item.get("label").getAsString());
        assertEquals("", item.get("tooltip").getAsString());

        String clickPayload = GSON.toJson(Map.of(
            "menuId", firstMenuId,
            "actionId", "a0",
            "slot", 0,
            "clickType", "RIGHT",
            "values", Map.of("extra", "ok")
        ));
        ClientModDialogBridge.onAction(plugin, player, clickPayload);

        assertEquals(0, capturedCtx.get().slot());
        assertEquals("RIGHT", capturedCtx.get().clickType());
        assertEquals("ok", capturedCtx.get().value("extra"));
    }

    @Test
    void everyButtonAndTheExitCarryALabelAndTooltip() {
        DialogButton open = new DialogButton("homes", Component.text("Homes"), Component.text("Open homes"), p -> { });
        DialogButton close = new DialogButton("back", Component.text("Close"), Component.text("Close this menu"), p -> { });
        bridge.showMultiAction(player, Component.text("Menu"), List.of(), List.of(open), close, 2);
        JsonObject model = GSON.fromJson(sent.get(0).data(), JsonObject.class);
        JsonObject item = model.getAsJsonArray("items").get(0).getAsJsonObject();
        assertEquals("Homes", item.get("label").getAsString());
        assertEquals("Open homes", item.get("tooltip").getAsString());
        assertEquals("Close", model.get("backLabel").getAsString());
        assertEquals("Close this menu", model.get("backTooltip").getAsString());
    }

    @Test
    void vanillaModeDelegatesValueInputAndSearchDialog() throws Exception {
        ClientModBridge bridgeInstance = new ClientModBridge(plugin);
        Field instField = ClientModBridge.class.getDeclaredField("instance");
        instField.setAccessible(true);
        instField.set(null, bridgeInstance);

        Field vanillaField = ClientModBridge.class.getDeclaredField("vanillaMenuPlayers");
        vanillaField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Set<UUID> vanillaSet = (Set<UUID>) vanillaField.get(bridgeInstance);
        vanillaSet.add(playerId);

        assertTrue(ClientModBridge.isVanillaMode(player));
        assertFalse(ClientModBridge.prefersModMenus(player));

        DialogTextField field = DialogTextField.of("query", Component.text("Search"), "");
        bridge.showValueInput(player, Component.text("Input"), List.of(), field, v -> {}, null);
        bridge.showSearchDialog(player, Component.text("Find"), List.of(), field, List.of(), null, 1, v -> {});

        assertTrue(sent.isEmpty());
        assertEquals(2, delegate.invocations().size());
        assertEquals("value_input", delegate.invocations().get(0).type());
        assertEquals("search", delegate.invocations().get(1).type());
    }

    @Test
    void helloWhenAuthModuleDisabledReportsAuthInactiveAndAuthenticated() throws Exception {
        ClientModBridge bridgeInstance = new ClientModBridge(plugin);
        Field instField = ClientModBridge.class.getDeclaredField("instance");
        instField.setAccessible(true);
        instField.set(null, bridgeInstance);

        List<byte[]> outgoing = new ArrayList<>();
        Player recordingPlayer = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (p, m, args) -> switch (m.getName()) {
                case "getUniqueId" -> playerId;
                case "getName" -> "Tester";
                case "isOnline" -> true;
                case "getListeningPluginChannels" -> java.util.Set.of(dev.zellys.nexus.integration.ClientModBridge.CHANNEL);
                case "sendPluginMessage" -> {
                    outgoing.add((byte[]) args[2]);
                    yield null;
                }
                default -> defaultValue(m.getReturnType());
            });

        java.io.ByteArrayOutputStream inBytes = new java.io.ByteArrayOutputStream();
        writeTestUtf(inBytes, "ui/v1");
        writeTestUtf(inBytes, "hello");
        writeTestUtf(inBytes, "{\"mode\":\"custom\"}");
        bridgeInstance.onPluginMessageReceived("zelly:clientmod", recordingPlayer, inBytes.toByteArray());

        JsonObject authPayload = null;
        for (byte[] packet : outgoing) {
            java.io.ByteArrayInputStream bis = new java.io.ByteArrayInputStream(packet);
            String sub = readTestUtf(bis);
            String type = readTestUtf(bis);
            String data = readTestUtf(bis);
            if ("ui/v1".equals(sub) && "auth_status".equals(type)) {
                authPayload = GSON.fromJson(data, JsonObject.class);
            }
        }
        assertTrue(authPayload != null, "auth_status payload must be sent on hello");
        assertTrue(authPayload.has("active"), "auth_status must include active flag");
        assertFalse(authPayload.get("active").getAsBoolean());
        assertTrue(authPayload.get("authenticated").getAsBoolean());
    }

    private static void writeTestUtf(java.io.ByteArrayOutputStream out, String s) throws Exception {
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        int val = bytes.length;
        while ((val & -128) != 0) {
            out.write(val & 127 | 128);
            val >>>= 7;
        }
        out.write(val);
        out.write(bytes);
    }

    private static String readTestUtf(java.io.ByteArrayInputStream in) throws Exception {
        int value = 0;
        int shift = 0;
        int b;
        while (((b = in.read()) & 128) != 0) {
            value |= (b & 127) << shift;
            shift += 7;
        }
        value |= (b & 127) << shift;
        byte[] bytes = in.readNBytes(value);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0.0d;
        }
        if (type == float.class) {
            return 0.0f;
        }
        return null;
    }

    private record SentPayload(String type, String data) {
    }
}
