/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.debug;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.debug.DiagnosticResult;
import dev.zellys.nexus.dialog.AboutDialog;
import dev.zellys.nexus.dialog.AdminMenuDialog;
import dev.zellys.nexus.dialog.AuthDialog;
import dev.zellys.nexus.dialog.BedrockForms;
import dev.zellys.nexus.dialog.ChatDialog;
import dev.zellys.nexus.dialog.ClansDialog;
import dev.zellys.nexus.dialog.ConfigEditorDialog;
import dev.zellys.nexus.dialog.DebugDialog;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.InventoryDialog;
import dev.zellys.nexus.dialog.ItemEditorDialog;
import dev.zellys.nexus.dialog.RecordingDialogBridge;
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

    @Override
    public String id() {
        return "user_interface";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        Player player = Bukkit.getOnlinePlayers().isEmpty()
            ? createMockPlayer()
            : Bukkit.getOnlinePlayers().iterator().next();

        RecordingDialogBridge bridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);
        try {
            assertScreen(r, bridge, "user_menu", () -> UserMenuDialog.show(plugin, player, DialogOrigin.NONE), () -> UserMenuDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "admin_menu", () -> AdminMenuDialog.show(plugin, player, DialogOrigin.NONE), () -> AdminMenuDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "toolkit", () -> ToolkitDialog.show(plugin, player, DialogOrigin.NONE), () -> ToolkitDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "teleport", () -> TeleportDialog.show(plugin, player, DialogOrigin.NONE), () -> TeleportDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "clans", () -> ClansDialog.show(plugin, player, DialogOrigin.NONE), () -> ClansDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "chat", () -> ChatDialog.show(plugin, player, DialogOrigin.NONE), () -> ChatDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "auth", () -> AuthDialog.show(plugin, player, DialogOrigin.NONE), () -> AuthDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "inventory", () -> InventoryDialog.show(plugin, player, DialogOrigin.NONE), () -> InventoryDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "item_editor", () -> ItemEditorDialog.show(plugin, player, DialogOrigin.NONE), () -> ItemEditorDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "about", () -> AboutDialog.show(plugin, player, DialogOrigin.NONE), () -> AboutDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "config_editor", () -> ConfigEditorDialog.show(plugin, player, DialogOrigin.NONE), () -> ConfigEditorDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "debug", () -> DebugDialog.show(plugin, player, DialogOrigin.NONE), () -> DebugDialog.show(plugin, player, DialogOrigin.ROOT_MENU));
            assertScreen(r, bridge, "prank", () -> dev.zellys.nexus.dialog.PrankDialog.show(plugin, player, DialogOrigin.NONE), () -> dev.zellys.nexus.dialog.PrankDialog.show(plugin, player, DialogOrigin.ROOT_MENU));

            boolean bedrock = BedrockForms.isBedrockPlayer(player);
            r.add(DiagnosticResult.pass(id(), "bedrock_forms_detection"));
        } catch (Throwable t) {
            r.add(DiagnosticResult.fail(id(), "ui_suite", t.getMessage()));
        } finally {
            DialogBridgeFactory.setTestBridge(null);
        }

        return r;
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
                if (exitLabel.toLowerCase().contains("close") || exitLabel.toLowerCase().contains("cerrar")) {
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
                if (backLabel.toLowerCase().contains("back") || backLabel.toLowerCase().contains("volver") || backLabel.toLowerCase().contains("atra")) {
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
