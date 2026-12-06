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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.dialog.impl.CumulusDialogBridge;
import dev.zellys.nexus.itemedit.ItemCommands;
import dev.zellys.nexus.tab.TabService;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class B07NexusVerificationTest {
    private RecordingDialogBridge bridge;
    private ZellysNexus plugin;
    private Translator translator;
    private Player player;
    private UUID playerId;

    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();

        bridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);

        Scoreboard scoreboard = (Scoreboard) Proxy.newProxyInstance(
                Scoreboard.class.getClassLoader(),
                new Class<?>[]{Scoreboard.class},
                (p, m, args) -> "getTeams".equals(m.getName()) ? Collections.emptySet() : defaultValue(m.getReturnType()));
        ScoreboardManager scoreboardManager = (ScoreboardManager) Proxy.newProxyInstance(
                ScoreboardManager.class.getClassLoader(),
                new Class<?>[]{ScoreboardManager.class},
                (p, m, args) -> "getMainScoreboard".equals(m.getName()) ? scoreboard : defaultValue(m.getReturnType()));
        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getScoreboardManager" -> scoreboardManager;
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getPluginManager" -> pluginManager;
                    case "getLogger" -> Logger.getLogger("B07NexusTest");
                    case "getName" -> "TestServer";
                    case "getVersion" -> "1.0.0";
                    default -> defaultValue(m.getReturnType());
                });

        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        translator = new Translator("en");
        Field translatorField = ZellysNexus.class.getDeclaredField("translator");
        translatorField.setAccessible(true);
        translatorField.set(plugin, translator);

        Field serverField = JavaPlugin.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(plugin, server);

        PluginDescriptionFile description = new PluginDescriptionFile("ZellysNexus", "0.1.0", "dev.zellys.nexus.ZellysNexus");
        Field descField = JavaPlugin.class.getDeclaredField("description");
        descField.setAccessible(true);
        descField.set(plugin, description);
        Field metaField = JavaPlugin.class.getDeclaredField("pluginMeta");
        metaField.setAccessible(true);
        metaField.set(plugin, description);

        playerId = UUID.randomUUID();
        player = fakePlayer(playerId, Set.of("zn.admin", "zn.admin.reload"));
    }

    @AfterEach
    void tearDown() {
        DialogBridgeFactory.setTestBridge(null);
        if (bridge != null) {
            bridge.clear();
        }
        resetBukkitServer();
    }

    private static void resetBukkitServer() {
        try {
            Field serverField = Bukkit.class.getDeclaredField("server");
            serverField.setAccessible(true);
            serverField.set(null, null);
        } catch (Throwable ignored) {
        }
    }

    @Test
    void cumulusFilterRemovesSpacerButtonsAndKeepsOrder() {
        List<DialogButton> buttons = new ArrayList<>();
        buttons.add(new DialogButton("one", Component.text("One"), Component.empty(), p -> {}));
        buttons.add(new DialogButton("spacer_1", Component.empty(), Component.empty(), p -> {}));
        buttons.add(new DialogButton("two", Component.text("Two"), Component.empty(), p -> {}));

        List<DialogButton> filtered = CumulusDialogBridge.filterDisplayButtons(buttons);
        assertEquals(2, filtered.size());
        assertEquals("one", filtered.get(0).id());
        assertEquals("two", filtered.get(1).id());
    }

    @Test
    void dialogStylesSupportColorblindPaletteAndSymbols() {
        Component cbOn = NexusDialogStyles.indicator(true, true);
        Component cbOff = NexusDialogStyles.indicator(false, true);
        assertEquals("◆", PlainTextComponentSerializer.plainText().serialize(cbOn));
        assertEquals("◇", PlainTextComponentSerializer.plainText().serialize(cbOff));
        assertEquals(NexusDialogStyles.CB_ON, cbOn.color());
        assertEquals(NexusDialogStyles.CB_OFF, cbOff.color());

        Component cbToggle = NexusDialogStyles.toggleButtonLabel("Auth", true, true);
        assertEquals("◆ Auth", PlainTextComponentSerializer.plainText().serialize(cbToggle));
    }

    @Test
    void nexusConfigLoadsColorblindDefault() {
        YamlConfiguration defYaml = new YamlConfiguration();
        NexusConfig defCfg = NexusConfig.load(defYaml);
        assertFalse(defCfg.colorblindDefault());

        YamlConfiguration cbYaml = new YamlConfiguration();
        cbYaml.set("colorblind_default", true);
        NexusConfig cbCfg = NexusConfig.load(cbYaml);
        assertTrue(cbCfg.colorblindDefault());
    }

    @Test
    void tabDialogReflectsRealPerPlayerDisabledState() throws Exception {
        TabService tab = new TabService(plugin, "0.1.0", null);
        Field tabField = ZellysNexus.class.getDeclaredField("tab");
        tabField.setAccessible(true);
        tabField.set(plugin, tab);

        tab.disabledPlayers().add(playerId);
        TabDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv);
        String disabledLabel = PlainTextComponentSerializer.plainText().serialize(inv.actions().get(0).label());
        assertTrue(disabledLabel.contains(translator.get(TranslationKey.STATE_DISABLED)),
                "Toggle label should reflect disabled state: " + disabledLabel);

        tab.disabledPlayers().remove(playerId);
        TabDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
        inv = bridge.lastInvocation();
        String enabledLabel = PlainTextComponentSerializer.plainText().serialize(inv.actions().get(0).label());
        assertTrue(enabledLabel.contains(translator.get(TranslationKey.STATE_ENABLED)),
                "Toggle label should reflect enabled state: " + enabledLabel);
    }

    @Test
    void toolkitDialogCarriesTheMenuActionsAndForms() {
        ToolkitDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
        List<String> ids = bridge.lastInvocation().actions().stream().map(DialogButton::id).toList();
        assertTrue(ids.containsAll(List.of("heal", "feed", "fly", "god", "vanish", "hat", "workbench", "enderchest",
                "disposal", "setspawn", "kits", "server")), ids.toString());
        assertFalse(ids.contains("teleports"), "teleports live in the teleport dialog, not in the toolkit");

        DialogButton server = bridge.lastInvocation().actions().stream().filter(b -> "server".equals(b.id())).findFirst().orElseThrow();

        bridge.clear();
        server.onClick().handle(player);
        assertEquals("form", bridge.lastInvocation().type());
        assertEquals(List.of("time", "weather", "gamemode"), bridge.lastFormFields().stream().map(DialogFormField::key).toList());

        assertEquals(List.of("zn toolkit time night", "zn toolkit gamemode creative"), ToolkitDialog.serverCommands(
                DialogFormValues.of(java.util.Map.of("time", "night", "weather", "keep", "gamemode", "creative"))));
        assertTrue(ToolkitDialog.serverCommands(DialogFormValues.of(java.util.Map.of("time", "keep"))).isEmpty());
    }

    @Test
    void itemEditorDialogOpensItsInputs() {
        ItemEditorDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
        List<DialogButton> itemActions = bridge.lastInvocation().actions();
        assertEquals(List.of("name", "lore", "enchant", "attribute", "flags", "model", "properties", "unbreakable", "lore_clear", "module_settings"),
                itemActions.stream().map(DialogButton::id).toList());
        java.util.Map<String, String> expected = java.util.Map.of(
                "name", "value_input", "lore", "value_input", "enchant", "value_input", "attribute", "value_input",
                "model", "value_input", "flags", "form", "properties", "form", "unbreakable", "multi_action_entries", "lore_clear", "confirmation");

        for (DialogButton button : itemActions) {
            if (DialogChrome.SETTINGS_ID.equals(button.id())) {
                continue;
            }
            bridge.clear();
            button.onClick().handle(player);
            RecordingDialogBridge.Invocation inputInv = bridge.lastInvocation();
            assertNotNull(inputInv);
            assertEquals(expected.get(button.id()), inputInv.type(), "Button " + button.id());
            if ("value_input".equals(inputInv.type())) {
                assertNotNull(inputInv.textField());
            }
        }
        assertEquals("zn itemedit flags remove HIDE_ENCHANTS", ItemEditorDialog.flagCommand(
                DialogFormValues.of(java.util.Map.of("flag", "HIDE_ENCHANTS", "remove", true))));
        assertEquals("zn itemedit flags add HIDE_ENCHANTS", ItemEditorDialog.flagCommand(
                DialogFormValues.of(java.util.Map.of("flag", "HIDE_ENCHANTS", "remove", false))));
        assertEquals("zn itemedit rarity epic", ItemEditorDialog.propertyCommand(
                DialogFormValues.of(java.util.Map.of("property", "rarity", "value", " epic "))));
        assertNull(ItemEditorDialog.propertyCommand(DialogFormValues.of(java.util.Map.of("property", "amount", "value", ""))));
        assertNull(ItemEditorDialog.propertyCommand(DialogFormValues.of(java.util.Map.of("property", "amount", "value", "1 2"))));
    }

    @Test
    void adminHubStartsWithConfigAndKeepsReloadAfterModules(@TempDir Path tempDir) throws Exception {
        Field dataFolderField = JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolderField.setAccessible(true);
        dataFolderField.set(plugin, tempDir.toFile());
        Field configFileField = JavaPlugin.class.getDeclaredField("configFile");
        configFileField.setAccessible(true);
        configFileField.set(plugin, tempDir.resolve("config.yml").toFile());
        bridge.clear();
        AdminMenuDialog.show(plugin, player, DialogOrigin.NONE);
        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv);
        java.util.List<String> ids = inv.actions().stream().map(DialogButton::id).toList();
        assertEquals("config", ids.get(0), ids.toString());
        assertTrue(ids.indexOf("about") < ids.indexOf("reload"), ids.toString());
        assertFalse(ids.contains("connected_guard"), "no Guard installed in the test server");
    }

    @Test
    void configEditorActionButtonsHaveNoCheckmarksAndNoSpacerButtons(@TempDir Path tempDir) throws Exception {
        Field dataFolderField = JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolderField.setAccessible(true);
        dataFolderField.set(plugin, tempDir.toFile());
        Field classLoaderField = JavaPlugin.class.getDeclaredField("classLoader");
        classLoaderField.setAccessible(true);
        classLoaderField.set(plugin, ZellysNexus.class.getClassLoader());

        for (String mod : NexusConfig.MODULE_IDS) {
            Path modPath = dev.zellys.nexus.config.ModuleLayout.moduleDir(tempDir, mod).resolve("config.yml");
            Files.createDirectories(modPath.getParent());
            YamlConfiguration modCfg = new YamlConfiguration();
            modCfg.set("enabled", true);
            if ("auth".equals(mod)) {
                modCfg.set("auto-login-bedrock", true);
            }
            modCfg.save(modPath.toFile());
        }

        bridge.clear();
        ConfigEditorDialog.show(plugin, player, DialogOrigin.ADMIN_MENU);
        RecordingDialogBridge.Invocation rootInv = bridge.lastInvocation();
        assertNotNull(rootInv);
        assertFalse(rootInv.actions().stream().anyMatch(b -> b.id().startsWith("spacer_")),
                "ConfigEditorDialog root must not emit spacer filler buttons");

        DialogButton toggleAll = rootInv.actions().stream()
                .filter(b -> "toggle_all".equals(b.id()))
                .findFirst()
                .orElseThrow();
        String toggleAllLabel = PlainTextComponentSerializer.plainText().serialize(toggleAll.label());
        assertFalse(toggleAllLabel.contains("✔") || toggleAllLabel.contains("✖")
                || toggleAllLabel.contains("◆") || toggleAllLabel.contains("◇")
                || toggleAllLabel.contains("[V]") || toggleAllLabel.contains("[X]"),
                "Action button toggle_all must not carry state checkmarks: " + toggleAllLabel);

        DialogButton modAuth = rootInv.actions().stream()
                .filter(b -> "mod_auth".equals(b.id()))
                .findFirst()
                .orElseThrow();
        String modAuthLabel = PlainTextComponentSerializer.plainText().serialize(modAuth.label());
        assertTrue(modAuthLabel.startsWith("✔ "), "Boolean module state must keep checkmark: " + modAuthLabel);

        bridge.clear();
        ConfigEditorDialog.showModule(plugin, player, "auth", DialogOrigin.ADMIN_MENU);
        RecordingDialogBridge.Invocation modInv = bridge.lastInvocation();
        assertNotNull(modInv);
        assertFalse(modInv.actions().stream().anyMatch(b -> b.id().startsWith("spacer_")),
                "ConfigEditorDialog module view must not emit spacer filler buttons");

        DialogButton toggleBools = modInv.actions().stream()
                .filter(b -> "toggle_module_bools".equals(b.id()))
                .findFirst()
                .orElseThrow();
        String toggleBoolsLabel = PlainTextComponentSerializer.plainText().serialize(toggleBools.label());
        assertFalse(toggleBoolsLabel.contains("✔") || toggleBoolsLabel.contains("✖")
                || toggleBoolsLabel.contains("◆") || toggleBoolsLabel.contains("◇")
                || toggleBoolsLabel.contains("[V]") || toggleBoolsLabel.contains("[X]"),
                "Action button toggle_module_bools must not carry state checkmarks: " + toggleBoolsLabel);
    }

    @Test
    void itemCommandsFormatItemTextRespectsAllFormattingFlagCombinations() {
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();

        NexusConfig.ItemEditSettings both = new NexusConfig.ItemEditSettings(8, 64, 128, true, true, 0);
        Component bothLegacy = ItemCommands.formatItemText("&aGreen", both);
        assertEquals("Green", plain.serialize(bothLegacy));
        assertEquals(NamedTextColor.GREEN, bothLegacy.color());
        Component bothMini = ItemCommands.formatItemText("<red>Red", both);
        assertEquals("Red", plain.serialize(bothMini));
        assertEquals(NamedTextColor.RED, bothMini.color());

        NexusConfig.ItemEditSettings miniOnly = new NexusConfig.ItemEditSettings(8, 64, 128, false, true, 0);
        Component miniRes = ItemCommands.formatItemText("<red>Red &aKeep", miniOnly);
        assertEquals("Red &aKeep", plain.serialize(miniRes));
        assertEquals(NamedTextColor.RED, miniRes.color());

        NexusConfig.ItemEditSettings colorOnly = new NexusConfig.ItemEditSettings(8, 64, 128, true, false, 0);
        Component colorRes = ItemCommands.formatItemText("&aGreen <red>Keep", colorOnly);
        assertEquals("Green <red>Keep", plain.serialize(colorRes));
        assertEquals(NamedTextColor.GREEN, colorRes.color());

        NexusConfig.ItemEditSettings neither = new NexusConfig.ItemEditSettings(8, 64, 128, false, false, 0);
        Component rawRes = ItemCommands.formatItemText("<red>Raw &aText", neither);
        assertEquals("<red>Raw &aText", plain.serialize(rawRes));
        assertEquals(null, rawRes.color());
        Component fallbackRes = ItemCommands.formatItemText("<red>Raw &aText", neither, NamedTextColor.GRAY);
        assertEquals("<red>Raw &aText", plain.serialize(fallbackRes));
        assertEquals(NamedTextColor.GRAY, fallbackRes.color());
    }

    @Test
    void userMenuDialogChecksItemEditAdminInsteadOfUse(@TempDir Path tempDir) throws Exception {
        Path itemEditMod = dev.zellys.nexus.config.ModuleLayout.moduleDir(tempDir, "itemedit").resolve("config.yml");
        Files.createDirectories(itemEditMod.getParent());
        YamlConfiguration modCfg = new YamlConfiguration();
        modCfg.set("enabled", true);
        modCfg.save(itemEditMod.toFile());

        NexusConfig cfg = NexusConfig.load(tempDir.toFile(), new YamlConfiguration());
        Field configField = ZellysNexus.class.getDeclaredField("config");
        configField.setAccessible(true);
        configField.set(plugin, cfg);

        Field serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(null, plugin.getServer());

        Player legacyUseOnly = fakePlayer(UUID.randomUUID(), Set.of("zn.itemedit.use"));
        bridge.clear();
        UserMenuDialog.show(plugin, legacyUseOnly, DialogOrigin.NONE);
        assertFalse(bridge.lastInvocation().actions().stream().anyMatch(b -> "itemedit".equals(b.id())),
                "UserMenuDialog must not show itemedit button for zn.itemedit.use alone");

        Player itemEditAdmin = fakePlayer(UUID.randomUUID(), Set.of("zn.itemedit.admin"));
        bridge.clear();
        UserMenuDialog.show(plugin, itemEditAdmin, DialogOrigin.NONE);
        assertFalse(bridge.lastInvocation().actions().stream().anyMatch(b -> "itemedit".equals(b.id())),
                "staff itemedit entry lives in the admin hub, not the user menu");
    }


    private static Player messagePlayer(UUID uuid, String name, Set<String> permissions, List<String> inbox) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> name;
                    case "hasPermission" -> permissions.contains(String.valueOf(args[0]));
                    case "sendMessage", "sendActionBar" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Component c) {
                            inbox.add(PlainTextComponentSerializer.plainText().serialize(c));
                        }
                        yield null;
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> uuid.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Player fakePlayer(UUID uuid, Set<String> permissions) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getUniqueId")) return uuid;
                    if (method.getName().equals("hasPermission")) return permissions.contains(String.valueOf(args[0]));
                    if (method.getName().equals("getName")) return "AdminPlayer";
                    if (method.getName().equals("isOp")) return true;
                    if (method.getName().equals("equals")) return proxy == args[0];
                    return defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        return null;
    }
}
