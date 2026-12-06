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
package dev.zellys.nexus.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class AuthAdminResetCommandTest {
    private static final String ACCESS = "482913";

    @TempDir
    private Path dir;

    private final List<String> messages = new ArrayList<>();
    private final List<String> audit = new ArrayList<>();
    private final Map<String, UUID> ids = new HashMap<>();
    private final Map<String, Boolean> operators = new HashMap<>();
    private AuthService service;
    private AuthSubcommand command;
    private Player admin;
    private CommandSender console;

    private UUID register(String name, int slot, boolean op) {
        UUID id = UUID.nameUUIDFromBytes(name.getBytes());
        ids.put(name, id);
        operators.put(name, op);
        assertEquals(AuthService.AuthResult.OK, service.register(id, "10.3." + slot + ".1", "Str0ng-pass"));
        return id;
    }

    private OfflinePlayer offline(String name) {
        return (OfflinePlayer) Proxy.newProxyInstance(OfflinePlayer.class.getClassLoader(), new Class<?>[] {OfflinePlayer.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> ids.getOrDefault(name, UUID.nameUUIDFromBytes(name.getBytes()));
                    case "getName" -> name;
                    case "isOp" -> operators.getOrDefault(name, false);
                    default -> defaultOf(method.getReturnType());
                });
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        return type.isPrimitive() && type != void.class ? 0 : null;
    }

    @BeforeEach
    void setup() {
        service = new AuthService(new YamlStore(dir.resolve("auth.yml")));
        service.setAudit((actor, action, target, outcome) -> audit.add(actor + "|" + action + "|" + target + "|" + outcome));
        UUID adminId = register("Admin", 0, false);
        register("Marta", 1, false);
        register("Boss", 2, true);
        admin = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (proxy, method, args) -> {
            if (method.getName().startsWith("send") && args != null && args[0] instanceof Component c) {
                messages.add(PlainTextComponentSerializer.plainText().serialize(c));
            }
            return switch (method.getName()) {
                case "getUniqueId" -> adminId;
                case "getName" -> "Admin";
                case "getAddress" -> new java.net.InetSocketAddress("10.3.0.1", 25565);
                case "hasPermission" -> true;
                case "equals" -> proxy == args[0];
                case "hashCode" -> adminId.hashCode();
                default -> defaultOf(method.getReturnType());
            };
        });
        console = (CommandSender) Proxy.newProxyInstance(ConsoleCommandSender.class.getClassLoader(),
                new Class<?>[] {ConsoleCommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().startsWith("send") && args != null && args[0] instanceof Component c) {
                        messages.add(PlainTextComponentSerializer.plainText().serialize(c));
                    }
                    return switch (method.getName()) {
                        case "getName" -> "CONSOLE";
                        case "hasPermission" -> true;
                        default -> defaultOf(method.getReturnType());
                    };
                });
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPlayer" -> null;
                    case "getOfflinePlayer" -> offline(args[0] instanceof String name ? name : ids.entrySet().stream()
                            .filter(entry -> entry.getValue().equals(args[0])).map(Map.Entry::getKey).findFirst().orElse("unknown"));
                    default -> defaultOf(method.getReturnType());
                });
        command = new AuthSubcommand(() -> new Translator("en"), service, server, null, null);
        AdminAccess access = new AdminAccess(new YamlStore(dir.resolve("admin-access.yml")), null);
        access.update(6, 3, 300);
        access.setCode(ACCESS);
        command.useAdminAccess(() -> access);
        dev.zellys.nexus.text.Unthrottled.apply();
    }

    private void run(CommandSender sender, String line) {
        messages.clear();
        CommandSourceStack source = (CommandSourceStack) Proxy.newProxyInstance(CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, args) -> "getSender".equals(method.getName()) ? sender : null);
        command.execute(source, line.split(" "));
    }

    private String all() {
        return String.join("\n", messages);
    }

    private static String codeIn(String text) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("([A-Z2-9]{4}-){3}[A-Z2-9]{4}").matcher(text);
        assertTrue(matcher.find(), text);
        return matcher.group();
    }

    @Test
    void anAdminWithTheAccessCodeIssuesACodeThatTheOwnerCanUse() {
        run(admin, "admin reset Marta " + ACCESS);
        String code = codeIn(all());
        assertTrue(all().contains("15 minutes"), all());
        assertTrue(service.hasPendingReset(ids.get("Marta")));
        assertEquals(AuthService.AuthResult.OK, service.recoverWithCode(ids.get("Marta"), "10.3.1.1", code, "Brand-New-1"));
        assertTrue(audit.contains("Admin|reset-issue|" + ids.get("Marta") + "|OK"), audit.toString());
        assertTrue(audit.contains(ids.get("Marta") + "|reset-redeem|" + ids.get("Marta") + "|OK"), audit.toString());
    }

    @Test
    void aWrongAccessCodeIssuesNothingAndIsAudited() {
        run(admin, "admin reset Marta 000000");
        assertFalse(service.hasPendingReset(ids.get("Marta")));
        assertTrue(all().contains("Wrong admin access code"), all());
        assertTrue(audit.contains("Admin|admin-reset|Marta|DENIED"), audit.toString());
    }

    @Test
    void theAccessCodeLocksAfterTooManyWrongTries() {
        run(admin, "admin reset Marta 000001");
        run(admin, "admin reset Marta 000002");
        run(admin, "admin reset Marta 000003");
        run(admin, "admin reset Marta " + ACCESS);
        assertFalse(service.hasPendingReset(ids.get("Marta")));
        assertTrue(all().contains("locked"), all());
    }

    private Player plainPlayer() {
        UUID id = ids.get("Marta");
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (proxy, method, args) -> {
            if (method.getName().startsWith("send") && args != null && args[0] instanceof Component c) {
                messages.add(PlainTextComponentSerializer.plainText().serialize(c));
            }
            return switch (method.getName()) {
                case "getUniqueId" -> id;
                case "getName" -> "Marta";
                case "getAddress" -> new java.net.InetSocketAddress("10.3.1.1", 25565);
                case "hasPermission" -> false;
                case "equals" -> proxy == args[0];
                case "hashCode" -> id.hashCode();
                default -> defaultOf(method.getReturnType());
            };
        });
    }

    @Test
    void aPlayerWithoutTheAdminPermissionCannotUseAnyAdminPath() {
        Player plain = plainPlayer();
        service.register(UUID.nameUUIDFromBytes("Victim".getBytes()), "10.3.9.1", "Str0ng-pass");
        ids.put("Victim", UUID.nameUUIDFromBytes("Victim".getBytes()));
        for (String line : new String[] {"admin reset Victim " + ACCESS, "admin resetcancel Victim " + ACCESS,
                "admin forcelogin Victim " + ACCESS, "admin recovery"}) {
            run(plain, line);
            assertTrue(all().contains("lack permission"), line + " -> " + all());
            // the dialog buttons call the same entry point directly, so it must refuse on its own
            messages.clear();
            command.adminRecovery(plain, line.split(" "));
            assertTrue(all().contains("lack permission"), "direct " + line + " -> " + all());
        }
        assertFalse(service.hasPendingReset(ids.get("Victim")));
        assertTrue(audit.isEmpty(), "a refused caller never reaches the access code: " + audit);
    }

    @Test
    void anUnknownAndAnExistingAccountAnswerTheSameToAWrongAccessCode() {
        run(admin, "admin reset Nobody 000000");
        String unknown = all();
        run(admin, "admin reset Marta 000000");
        assertEquals(unknown, all());
    }

    @Test
    void deletingYourOwnAccountNeedsThePasswordAndTheButtonUsesTheSamePath() {
        Player marta = plainPlayer();
        UUID id = ids.get("Marta");
        messages.clear();
        command.unregister(marta, "wrong-password");
        assertTrue(service.hasAccount(id), "a wrong password keeps the account");
        assertTrue(all().toLowerCase().contains("password"), all());
        messages.clear();
        command.unregister(marta, "Str0ng-pass");
        assertFalse(service.hasAccount(id));
        assertTrue(all().contains("Account removed"), all());
    }

    @Test
    void aPlayerMustTypeTheAccessCode() {
        run(admin, "admin reset Marta");
        assertTrue(all().contains("Usage: /zn auth admin"), all());
        assertFalse(service.hasPendingReset(ids.get("Marta")));
    }

    @Test
    void nobodyResetsTheirOwnAccount() {
        run(admin, "admin reset Admin " + ACCESS);
        assertTrue(all().contains("cannot reset your own"), all());
        assertFalse(service.hasPendingReset(ids.get("Admin")));
        assertTrue(audit.contains("Admin|admin-reset|Admin|SELF"), audit.toString());
    }

    @Test
    void operatorAccountsAreResetFromTheConsoleOnly() {
        run(admin, "admin reset Boss " + ACCESS);
        assertTrue(all().contains("console only"), all());
        assertFalse(service.hasPendingReset(ids.get("Boss")));
        run(console, "admin reset Boss");
        assertTrue(service.hasPendingReset(ids.get("Boss")));
        codeIn(all());
        assertTrue(audit.contains("CONSOLE|reset-issue|" + ids.get("Boss") + "|OK"), audit.toString());
    }

    @Test
    void theConsoleNeedsNoAccessCodeButIsAudited() {
        run(console, "admin reset Marta");
        codeIn(all());
        assertTrue(service.hasPendingReset(ids.get("Marta")));
        run(console, "admin resetcancel Marta");
        assertFalse(service.hasPendingReset(ids.get("Marta")));
        assertTrue(audit.contains("CONSOLE|reset-cancel|" + ids.get("Marta") + "|OK"), audit.toString());
    }

    @Test
    void cancellingWhenNothingIsPendingSaysSo() {
        run(admin, "admin resetcancel Marta " + ACCESS);
        assertTrue(all().contains("has no pending reset"), all());
    }

    @Test
    void anOfflinePlayerCanBeReset() {
        run(admin, "admin reset Marta " + ACCESS);
        codeIn(all());
        assertTrue(service.hasPendingReset(ids.get("Marta")));
    }

    @Test
    void anUnknownAccountIsRefusedAndAudited() {
        run(admin, "admin reset Nobody " + ACCESS);
        assertTrue(all().contains("has no auth account"), all());
        assertTrue(audit.contains("Admin|admin-reset|Nobody|NO_ACCOUNT"), audit.toString());
    }

    @Test
    void forcedSignInNeedsTheAccessCodeAndAnOnlinePlayer() {
        run(admin, "admin forcelogin Marta 000000");
        assertTrue(audit.contains("Admin|admin-forcelogin|Marta|DENIED"), audit.toString());
        run(admin, "admin forcelogin Marta " + ACCESS);
        assertTrue(all().contains("offline"), all());
        assertTrue(audit.contains("Admin|admin-forcelogin|Marta|OFFLINE"), audit.toString());
    }

    @Test
    void theConsoleCannotUsePlayerCommands() {
        run(console, "recovery generate secret");
        assertTrue(all().toLowerCase().contains("player"), all());
    }

    @Test
    void theOverviewShowsWhoHasACodeWithoutAnyCodeValue() {
        UUID marta = ids.get("Marta");
        String code = service.issueRecoveryCode(marta, "10.3.1.1", "Str0ng-pass").code();
        run(console, "admin recovery");
        assertTrue(all().contains("Marta"), all());
        assertFalse(all().contains(AuthService.normalizeCode(code)), all());
        run(admin, "admin recovery 1");
        assertTrue(all().contains("Marta"), all());
    }

    @Test
    void theOverviewSaysWhenNobodyHasACode() {
        run(console, "admin recovery");
        assertTrue(all().contains("No account has a recovery code"), all());
    }

    @Test
    void tabCompletionOffersTheAdminSubcommandsToTheConsole() {
        CommandSourceStack source = (CommandSourceStack) Proxy.newProxyInstance(CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, args) -> "getSender".equals(method.getName()) ? console : null);
        assertEquals(List.of("admin"), List.copyOf(command.suggest(source, new String[] {""})));
        assertTrue(command.suggest(source, new String[] {"admin", "re"}).containsAll(List.of("reload", "reset", "resetcancel", "recovery")));
    }

    @Test
    void aSenderThatIsNeitherAPlayerNorTheConsoleIsRefusedOnEveryAdminPath() {
        CommandSender commandBlock = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[] {CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().startsWith("send") && args != null && args[0] instanceof Component c) {
                        messages.add(PlainTextComponentSerializer.plainText().serialize(c));
                    }
                    return switch (method.getName()) {
                        case "getName" -> "@";
                        case "hasPermission" -> true;
                        default -> defaultOf(method.getReturnType());
                    };
                });
        for (String line : new String[] {"admin reset Marta", "admin resetcancel Marta", "admin forcelogin Marta", "admin recovery"}) {
            run(commandBlock, line);
            assertTrue(all().contains("lack permission"), line + " -> " + all());
            messages.clear();
            command.adminRecovery(commandBlock, line.split(" "));
            assertTrue(all().contains("lack permission"), "direct " + line + " -> " + all());
        }
        assertFalse(service.hasPendingReset(ids.get("Marta")));
        assertTrue(audit.isEmpty(), "a refused sender never reaches the service: " + audit);
    }

    @Test
    void onlyTheRealConsoleSendersCountAsConsole() {
        assertTrue(PrivilegeCheck.isConsole(console));
        assertFalse(PrivilegeCheck.isConsole(admin));
        assertFalse(PrivilegeCheck.isConsole(null));
    }
}
