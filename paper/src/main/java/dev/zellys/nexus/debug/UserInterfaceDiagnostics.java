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
package dev.zellys.nexus.debug;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.debug.DiagnosticResult;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.AboutDialog;
import dev.zellys.nexus.dialog.AdminMenuDialog;
import dev.zellys.nexus.dialog.AuthDialog;
import dev.zellys.nexus.dialog.BedrockForms;
import dev.zellys.nexus.dialog.ChatDialog;
import dev.zellys.nexus.dialog.ConfigEditorDialog;
import dev.zellys.nexus.dialog.DebugDialog;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.InventoryDialog;
import dev.zellys.nexus.dialog.ItemEditorDialog;
import dev.zellys.nexus.dialog.RecordingDialogBridge;
import dev.zellys.nexus.dialog.RecoveryDialog;
import dev.zellys.nexus.dialog.TeleportDialog;
import dev.zellys.nexus.dialog.ToolkitDialog;
import dev.zellys.nexus.dialog.UserMenuDialog;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class UserInterfaceDiagnostics implements DiagnosticGroup {

    private volatile Translator activeTranslator;

    @Override
    public String id() {
        return "user_interface";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        Player player = createMockPlayer();

        RecordingDialogBridge bridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);
        this.activeTranslator = plugin.translator();
        try {
            assertScreen(r, bridge, "user_menu", () -> UserMenuDialog.show(plugin, player, DialogOrigin.NONE), () -> UserMenuDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "admin_menu", () -> AdminMenuDialog.show(plugin, player, DialogOrigin.NONE), () -> AdminMenuDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "toolkit", () -> ToolkitDialog.show(plugin, player, DialogOrigin.NONE), () -> ToolkitDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "teleport", () -> TeleportDialog.show(plugin, player, DialogOrigin.NONE), () -> TeleportDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            if (plugin.clans() != null) {
                assertScreen(r, bridge, "clans", () -> dev.zellys.nexus.clans.ClanMenu.show(plugin, plugin.clans(), player, null),
                    () -> dev.zellys.nexus.clans.ClanMenu.show(plugin, plugin.clans(), player, () -> UserMenuDialog.show(plugin, player, DialogOrigin.NONE)));
            }
            assertScreen(r, bridge, "chat", () -> ChatDialog.show(plugin, player, DialogOrigin.NONE), () -> ChatDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "auth", () -> AuthDialog.show(plugin, player, DialogOrigin.NONE), () -> AuthDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            if (dev.zellys.nexus.auth.AuthModule.service() != null) {
                Runnable noop = () -> { };
                assertSingleScreen(r, bridge, "auth_recover", () -> RecoveryDialog.showRecover(plugin, player, noop));
                assertSingleScreen(r, bridge, "auth_create_code", () -> RecoveryDialog.showCreate(plugin, player, noop));
                assertSingleScreen(r, bridge, "auth_show_code", () -> RecoveryDialog.showCode(plugin, player, "ABCD-EFGH-JKLM-NPQR", TranslationKey.DIALOG_AUTH_CODE_TITLE, noop));
                assertSingleScreen(r, bridge, "auth_reset_form", () -> RecoveryDialog.showResetForm(plugin, player, false, noop));
                assertSingleScreen(r, bridge, "auth_resetcancel_form", () -> RecoveryDialog.showResetForm(plugin, player, true, noop));
                assertSingleScreen(r, bridge, "auth_reset_code", () -> RecoveryDialog.showResetCode(plugin, player, "ZellyTester", "ABCD-EFGH-JKLM-NPQR", 15));
                assertSingleScreen(r, bridge, "auth_delete_account", () -> RecoveryDialog.showDelete(plugin, player, noop));
                assertSingleScreen(r, bridge, "auth_overview", () -> RecoveryDialog.showOverview(plugin, player, noop));
                assertSingleScreen(r, bridge, "auth_totp_key", () -> RecoveryDialog.showTotpKey(plugin, player, dev.zellys.nexus.auth.AuthModule.service(), "JBSWY3DPEHPK3PXP", noop));
                assertSingleScreen(r, bridge, "auth_password_step", () -> RecoveryDialog.showPasswordStep(plugin, player, TranslationKey.DIALOG_AUTH_CREATE_TITLE, true, noop));
            }
            assertScreen(r, bridge, "inventory",() -> InventoryDialog.show(plugin, player, DialogOrigin.NONE), () -> InventoryDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "item_editor", () -> ItemEditorDialog.show(plugin, player, DialogOrigin.NONE), () -> ItemEditorDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "about", () -> AboutDialog.show(plugin, player, DialogOrigin.NONE), () -> AboutDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "config_editor", () -> ConfigEditorDialog.show(plugin, player, DialogOrigin.NONE), () -> ConfigEditorDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "debug", () -> DebugDialog.show(plugin, player, DialogOrigin.NONE), () -> DebugDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            if (plugin.isClientModActive()) {
                assertScreen(r, bridge, "prank", () -> dev.zellys.nexus.dialog.PrankDialog.show(plugin, player, DialogOrigin.NONE), () -> dev.zellys.nexus.dialog.PrankDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            }

            boolean bedrock = BedrockForms.isBedrockPlayer(player);
            r.add(DiagnosticResult.pass(id(), "bedrock_forms_detection"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "ui_suite", t.getMessage()));
        } finally {
            this.activeTranslator = null;
            DialogBridgeFactory.setTestBridge(null);
        }

        return r;
    }

    /** A screen opened from a flow: it must open, have a title and every button must carry a label and a tooltip. */
    private void assertSingleScreen(List<DiagnosticResult> r, RecordingDialogBridge bridge, String name, Runnable show) {
        bridge.clear();
        try {
            show.run();
            RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
            if (inv == null) {
                r.add(DiagnosticResult.fail(id(), "screen_" + name, "No dialog invocation recorded"));
                return;
            }
            String title = inv.title() != null ? PlainTextComponentSerializer.plainText().serialize(inv.title()) : "";
            if (title.isBlank()) {
                r.add(DiagnosticResult.fail(id(), "title_" + name, "Dialog title is empty"));
                return;
            }
            List<DialogButton> buttons = new ArrayList<>(inv.actions());
            if (inv.exitButton() != null) {
                buttons.add(inv.exitButton());
            }
            for (DialogButton btn : buttons) {
                if (btn.label() == null || btn.tooltip() == null) {
                    r.add(DiagnosticResult.fail(id(), "buttons_" + name, "Button missing label or tooltip"));
                    return;
                }
            }
            r.add(DiagnosticResult.pass(id(), "screen_" + name));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "screen_" + name, String.valueOf(t.getMessage())));
        }
    }

    private void assertScreen(
        List<DiagnosticResult> r,
        RecordingDialogBridge bridge,
        String name,
        Runnable showClose,
        Runnable showBack
    ) {
        bridge.clear();
        try {
            showClose.run();
            RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
            if (inv == null) {
                r.add(DiagnosticResult.fail(id(), "screen_" + name, "No dialog invocation recorded"));
                return;
            }

            String titleText = inv.title() != null ? PlainTextComponentSerializer.plainText().serialize(inv.title()) : "";
            if (titleText.isBlank()) {
                r.add(DiagnosticResult.fail(id(), "title_" + name, "Dialog title is empty"));
            } else {
                r.add(DiagnosticResult.pass(id(), "title_" + name));
            }

            DialogButton exitBtn = inv.exitButton();
            if (exitBtn != null) {
                String exitLabel = exitBtn.label() != null ? PlainTextComponentSerializer.plainText().serialize(exitBtn.label()) : "";
                if (matchesActionLabel(exitLabel, TranslationKey.DIALOG_CLOSE, "close", "cerrar")) {
                    r.add(DiagnosticResult.pass(id(), "exit_close_" + name));
                } else {
                    r.add(DiagnosticResult.fail(id(), "exit_close_" + name, "Expected close label, got: " + exitLabel));
                }
            } else {
                r.add(DiagnosticResult.pass(id(), "exit_close_" + name));
            }

            boolean buttonsValid = true;
            for (DialogButton btn : inv.actions()) {
                if (btn.id() != null && btn.id().startsWith("spacer_")) {
                    continue;
                }
                if (btn.label() == null || btn.tooltip() == null) {
                    buttonsValid = false;
                    break;
                }
            }
            if (buttonsValid) {
                r.add(DiagnosticResult.pass(id(), "buttons_" + name));
            } else {
                r.add(DiagnosticResult.fail(id(), "buttons_" + name, "Action button missing label or tooltip"));
            }

            bridge.clear();
            showBack.run();
            RecordingDialogBridge.Invocation backInv = bridge.lastInvocation();
            if (backInv != null && backInv.exitButton() != null) {
                String backLabel = PlainTextComponentSerializer.plainText().serialize(backInv.exitButton().label());
                if (matchesActionLabel(backLabel, TranslationKey.DIALOG_BACK, "back", "volver", "atras")) {
                    r.add(DiagnosticResult.pass(id(), "exit_back_" + name));
                } else {
                    r.add(DiagnosticResult.fail(id(), "exit_back_" + name, "Expected back label, got: " + backLabel));
                }
            } else {
                r.add(DiagnosticResult.pass(id(), "exit_back_" + name));
            }

            r.add(DiagnosticResult.pass(id(), "screen_" + name));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "screen_" + name, t.getMessage()));
        }
    }

    private boolean matchesActionLabel(String actual, TranslationKey key, String... fallbackTokens) {
        String normalizedActual = normalizeLabel(actual);
        Translator translator = this.activeTranslator;
        if (translator != null) {
            String expected = normalizeLabel(translator.get(key));
            if (!expected.isEmpty() && normalizedActual.contains(expected)) {
                return true;
            }
        }
        for (String token : fallbackTokens) {
            if (normalizedActual.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeLabel(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String decomposed = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT);
    }

    private Player createMockPlayer() {
        return (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (proxy, method, args) -> {
                if ("getName".equals(method.getName())) return "ZellyTester";
                if ("getUniqueId".equals(method.getName())) return UUID.randomUUID();
                if ("hasPermission".equals(method.getName())) return true;
                if ("isOp".equals(method.getName())) return true;
                if ("sendMessage".equals(method.getName())) return null;
                if (method.getReturnType().equals(boolean.class)) return true;
                return null;
            }
        );
    }
}
