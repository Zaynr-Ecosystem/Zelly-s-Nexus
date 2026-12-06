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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.favre.lib.crypto.bcrypt.BCrypt;
import dev.zellys.nexus.auth.AuthService.AuthResult;
import dev.zellys.nexus.common.store.YamlStore;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public final class AuthServiceTest {
    private static final String IP = "10.0.0.1";

    private AuthService service;

    @TempDir
    private Path workDir;

    @BeforeEach
    void setup() {
        service = new AuthService(new YamlStore(workDir.resolve("auth.yml")));
    }

    @Test
    void oldCrackedModeIsRenamedOnlyAfterABackup() throws Exception {
        UUID id = UUID.randomUUID();
        Files.writeString(workDir.resolve("auth.yml"), "users:\n  " + id + ":\n    hash: x\n    mode: cracked\n");
        AuthService old = new AuthService(new YamlStore(workDir.resolve("auth.yml")));
        assertFalse(old.renameRetiredMode(() -> false));
        assertEquals("cracked", old.accountMode(id));
        assertTrue(old.renameRetiredMode(() -> true));
        assertEquals("password", old.accountMode(id));
        assertFalse(old.renameRetiredMode(() -> {
            throw new AssertionError("no backup when nothing to rename");
        }));
    }

    @Test
    void registerAuthenticatesSession() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.OK, service.register(id, IP, "secret"));
        assertTrue(service.hasAccount(id));
        assertTrue(service.isAuthed(id, IP));
        assertFalse(service.isAuthed(id, "10.0.0.9"));
    }

    @Test
    void registerRejectsDuplicatesShortPasswordsAndIpCap() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.OK, service.register(id, IP, "secret"));
        assertEquals(AuthResult.ALREADY_REGISTERED, service.register(id, IP, "other"));
        assertEquals(AuthResult.SHORT_PASSWORD, service.register(UUID.randomUUID(), "10.0.0.2", "abc"));
        assertEquals(AuthResult.OK, service.register(UUID.randomUUID(), IP, "secret"));
        assertEquals(AuthResult.OK, service.register(UUID.randomUUID(), IP, "secret"));
        assertEquals(AuthResult.TOO_MANY_ACCOUNTS, service.register(UUID.randomUUID(), IP, "secret"));
    }

    @Test
    void loginLogoutUnregister() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.NOT_REGISTERED, service.login(id, IP, "secret"));
        service.register(id, IP, "secret");
        service.logout(id);
        assertFalse(service.isAuthed(id, IP));
        assertEquals(AuthResult.WRONG_PASSWORD, service.login(id, IP, "wrong"));
        assertEquals(AuthResult.OK, service.login(id, IP, "secret"));
        assertEquals(AuthResult.WRONG_PASSWORD, service.unregister(id, "wrong"));
        assertEquals(AuthResult.OK, service.unregister(id, "secret"));
        assertFalse(service.hasAccount(id));
    }

    @Test
    void changePasswordAndAdminDelete() {
        UUID id = UUID.randomUUID();
        service.register(id, IP, "secret");
        assertEquals(AuthResult.SHORT_PASSWORD, service.changePassword(id, "secret", "ab"));
        assertEquals(AuthResult.WRONG_PASSWORD, service.changePassword(id, "wrong", "newsecret"));
        assertEquals(AuthResult.OK, service.changePassword(id, "secret", "newsecret"));
        service.logout(id);
        assertEquals(AuthResult.OK, service.login(id, IP, "newsecret"));
        assertEquals(AuthResult.OK, service.deleteAccount(id));
        assertEquals(AuthResult.NOT_REGISTERED, service.deleteAccount(id));
    }

    @Test
    void totpPinRemember() {
        UUID id = UUID.randomUUID();
        service.register(id, IP, "secret");
        assertNotNull(service.setupTotp(id));
        assertFalse(service.confirmTotp(id, "000000"));
        assertEquals(AuthResult.OK, service.disableTotp(id, IP, "secret"));
        service.setPin(id, "1234");
        assertTrue(service.verifyPin(id, "1234"));
        assertFalse(service.verifyPin(id, "0000"));
        assertEquals(AuthResult.OK, service.resetPin(id, IP, "secret"));
        assertFalse(service.verifyPin(id, "1234"));
        service.setRemember(id, true);
        assertTrue(service.isRemembered(id));
        service.logout(id);
        assertTrue(service.isAuthed(id, IP));
    }

    @Test
    void premiumAutoLoginRespectsMode() {
        UUID premium = UUID.randomUUID();
        service.register(premium, IP, "secret");
        service.setPremium(premium);
        assertEquals("premium", service.accountMode(premium));
        service.logout(premium);
        assertTrue(service.autoLoginIfPremium(premium, "Zell", IP, true));

        UUID passwordOnly = UUID.randomUUID();
        service.register(passwordOnly, "10.0.0.3", "secret");
        service.setPasswordOnly(passwordOnly);
        service.logout(passwordOnly);
        assertFalse(service.autoLoginIfPremium(passwordOnly, "Zell", "10.0.0.3"));

        UUID offline = AuthService.offlineUuid("Zell");
        service.register(offline, "10.0.0.4", "secret");
        service.setAutoDetect(offline);
        assertEquals("auto", service.accountMode(offline));
        service.logout(offline);
        assertFalse(service.autoLoginIfPremium(offline, "Zell", "10.0.0.4"));

        UUID auto = UUID.randomUUID();
        service.register(auto, "10.0.0.5", "secret");
        service.logout(auto);
        assertTrue(service.autoLoginIfPremium(auto, "Zell", "10.0.0.5", true));

        assertFalse(service.autoLoginIfPremium(UUID.randomUUID(), "Nobody", IP));
        assertTrue(AuthService.looksPremium(UUID.randomUUID(), "Zell"));
        assertFalse(AuthService.looksPremium(AuthService.offlineUuid("Zell"), "Zell"));
    }

    @Test
    void reloadKeepsAccountsAndDropsSessions() {
        UUID id = UUID.randomUUID();
        service.register(id, IP, "newsecret");
        AuthService reloaded = new AuthService(new YamlStore(workDir.resolve("auth.yml")));
        assertTrue(reloaded.hasAccount(id));
        service.logout(id);
        service.reload();
        assertFalse(service.isAuthed(id, IP));
        assertEquals(AuthResult.OK, service.login(id, IP, "newsecret"));
    }

    @Test
    void logsForceLoginAndPurge() {
        UUID id = UUID.randomUUID();
        service.register(id, IP, "secret");
        service.addLog(id, IP, "login");
        assertFalse(service.getLogs(id).isEmpty());
        service.logout(id);
        service.forceLogin(id, IP);
        assertTrue(service.isAuthed(id, IP));
        UUID old = UUID.randomUUID();
        service.register(old, "10.0.0.6", "secret");
        assertEquals(2, service.purgeInactive(-1));
        assertFalse(service.hasAccount(old));
    }

    @Test
    void bruteForceLockoutTriggeredAfterFiveFailures() {
        UUID id = UUID.randomUUID();
        service.register(id, IP, "secret");
        service.logout(id);

        for (int i = 0; i < 4; i++) {
            assertEquals(AuthResult.WRONG_PASSWORD, service.login(id, IP, "badpw" + i));
        }
        assertEquals(AuthResult.WRONG_PASSWORD, service.login(id, IP, "badpw4"));
        assertEquals(AuthResult.LOCKED_OUT, service.login(id, IP, "secret"));
        assertTrue(service.security().checkLock(id, IP).locked());
        assertTrue(service.security().checkLock(id, IP).remainingSeconds() > 0);

        service.security().reset(id, IP);
        assertFalse(service.security().checkLock(id, IP).locked());
        assertEquals(AuthResult.OK, service.login(id, IP, "secret"));
    }

    @Test
    void weakPasswordRejection() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.WEAK_PASSWORD, service.register(id, IP, "123456", "Steve"));
        assertEquals(AuthResult.WEAK_PASSWORD, service.register(id, IP, "Steve", "Steve"));
        assertEquals(AuthResult.WEAK_PASSWORD, service.register(id, IP, "password", "Alex"));
        assertEquals(AuthResult.OK, service.register(id, IP, "validSecret1", "Steve"));
    }

    @Test
    void verifiedOnlineAutoProvisionsPremium() {
        UUID id = UUID.randomUUID();
        assertFalse(service.hasAccount(id));

        assertFalse(service.autoLoginIfPremium(id, "Notch", IP, true));
        assertFalse(service.hasAccount(id));

        assertEquals(AuthResult.OK, service.register(id, IP, "validSecret1", "Notch"));
        service.logout(id);
        assertFalse(service.isAuthed(id, IP));

        assertTrue(service.autoLoginIfPremium(id, "Notch", IP, true));
        assertTrue(service.hasAccount(id));
        assertTrue(service.isAuthed(id, IP));
        assertEquals("premium", service.accountMode(id));
    }

    @Test
    void unverifiedOfflineCannotBypassPremiumAccount() {
        UUID offline = AuthService.offlineUuid("Notch");
        assertFalse(service.autoLoginIfPremium(offline, "Notch", IP, false));
        assertFalse(service.hasAccount(offline));
        assertFalse(service.isAuthed(offline, IP));
    }

    @Test
    void mojangResolverParsesMojangResponse() {
        String json = "{\"id\":\"069a79f444e94726a5bef2a2fce192ac\",\"name\":\"Notch\"}";
        UUID parsed = MojangResolver.parseMojangUuid(json);
        assertNotNull(parsed);
        assertEquals(UUID.fromString("069a79f4-44e9-4726-a5be-f2a2fce192ac"), parsed);

        MojangResolver resolver = new MojangResolver();
        resolver.putCache("Notch", MojangResolver.MojangProfile.premium("Notch", parsed));
        MojangResolver.MojangProfile cached = resolver.getCached("notch");
        assertNotNull(cached);
        assertTrue(cached.premium());
        assertEquals(parsed, cached.id());
    }

    @Test
    void secondFactorsBlockSessionCreation() throws Exception {
        UUID totpId = UUID.randomUUID();
        service.register(totpId, "10.0.1.1", "secret");
        String secret = service.setupTotp(totpId);
        String code = totpCode(secret, Instant.now().getEpochSecond() / 30);
        assertTrue(service.confirmTotp(totpId, code));
        service.logout(totpId);

        assertEquals(AuthResult.TOTP_REQUIRED, service.login(totpId, "10.0.1.1", "secret"));
        assertFalse(service.isAuthed(totpId, "10.0.1.1"));
        assertEquals(AuthResult.TOTP_INVALID,
                service.login(totpId, "10.0.1.1", "secret", "not-a-code", null));
        assertFalse(service.isAuthed(totpId, "10.0.1.1"));
        assertEquals(AuthResult.TOTP_INVALID, service.login(totpId, "10.0.1.1", "secret", code, null),
                "the code that turned the authenticator on cannot be used again");
        service.useClock(java.time.Clock.offset(java.time.Clock.systemUTC(), java.time.Duration.ofSeconds(30)));
        String next = totpCode(secret, Instant.now().getEpochSecond() / 30 + 1);
        assertEquals(AuthResult.OK, service.login(totpId, "10.0.1.1", "secret", next, null));
        assertTrue(service.isAuthed(totpId, "10.0.1.1"));

        UUID pinId = UUID.randomUUID();
        service.register(pinId, "10.0.1.2", "secret");
        service.setPin(pinId, "1234");
        service.logout(pinId);
        assertEquals(AuthResult.PIN_REQUIRED, service.login(pinId, "10.0.1.2", "secret"));
        assertFalse(service.isAuthed(pinId, "10.0.1.2"));
        assertEquals(AuthResult.PIN_INVALID,
                service.login(pinId, "10.0.1.2", "secret", null, "9999"));
        assertEquals(AuthResult.OK,
                service.login(pinId, "10.0.1.2", "secret", null, "1234"));
        assertTrue(service.isAuthed(pinId, "10.0.1.2"));
    }

    @Test
    void oldFormatAuthFileLoadsAndLogsIn() throws Exception {
        UUID id = UUID.randomUUID();
        String hash = BCrypt.withDefaults().hashToString(10, "secret".toCharArray());
        Path file = workDir.resolve("old-auth.yml");
        Files.writeString(file, "users:\n"
                + "  \"" + id + "\":\n"
                + "    hash: \"" + hash + "\"\n"
                + "    ip: 10.0.0.1\n"
                + "    mode: auto\n");

        AuthService loaded = new AuthService(new YamlStore(file));
        assertTrue(loaded.hasAccount(id));
        assertEquals(AuthResult.OK, loaded.login(id, IP, "secret"));
        assertTrue(loaded.isAuthed(id, IP));
    }

    @Test
    void offlineUuidWithPremiumNameNeverAutoLogsIn() {
        UUID offline = AuthService.offlineUuid("Notch");
        service.register(offline, IP, "secret");
        service.setPremium(offline);
        service.logout(offline);

        assertFalse(service.autoLoginIfPremium(offline, "Notch", IP));
        assertFalse(service.isAuthed(offline, IP));
    }

    @Test
    void thirdAccountFromOneIpIsRejected() {
        AuthService limited = new AuthService(new YamlStore(workDir.resolve("limited.yml")),
                new AuthSecurity(), new MojangResolver(), 3600L, 2);
        assertEquals(AuthResult.OK, limited.register(UUID.randomUUID(), "10.0.2.1", "secret"));
        assertEquals(AuthResult.OK, limited.register(UUID.randomUUID(), "10.0.2.1", "secret"));
        assertEquals(AuthResult.TOO_MANY_ACCOUNTS,
                limited.register(UUID.randomUUID(), "10.0.2.1", "secret"));
    }

    @Test
    void adminModeChangesAreAudited() {
        UUID id = UUID.randomUUID();
        service.register(id, IP, "secret");
        service.setPremium(id, "Admin");
        assertTrue(service.getLogs(id).stream()
                .anyMatch(line -> line.contains("actor:Admin")
                        && line.contains("mode_change old=auto new=premium")));
        service.setPasswordOnly(id, "Admin");
        assertTrue(service.getLogs(id).stream()
                .anyMatch(line -> line.contains("actor:Admin")
                        && line.contains("mode_change old=premium new=password")));
    }

    @Test
    void autoCreatePremiumSupportsToggleAndInitialPasswordSetup() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthService.AutoLoginOutcome.FAILED,
                service.autoLoginPremiumAccount(id, "PremiumGuy", IP, true, false));
        assertFalse(service.hasAccount(id));

        assertEquals(AuthService.AutoLoginOutcome.AUTO_CREATED,
                service.autoLoginPremiumAccount(id, "PremiumGuy", IP, true, true));
        assertTrue(service.hasAccount(id));
        assertTrue(service.isAuthed(id, IP));
        assertEquals("premium", service.accountMode(id));
        assertFalse(service.hasConfiguredPassword(id));

        service.logout(id);
        assertEquals(AuthService.AutoLoginOutcome.AUTHENTICATED,
                service.autoLoginPremiumAccount(id, "PremiumGuy", IP, true, true));

        assertEquals(AuthResult.SHORT_PASSWORD, service.setInitialPassword(id, "ab"));
        assertEquals(AuthResult.OK, service.setInitialPassword(id, "MyBackupPw9"));
        assertTrue(service.hasConfiguredPassword(id));
        assertEquals(AuthResult.ALREADY_REGISTERED, service.setInitialPassword(id, "AnotherPw9"));

        service.logout(id);
        assertEquals(AuthResult.OK, service.login(id, IP, "MyBackupPw9"));
    }

    @Test
    void recoveryCodeResetsPasswordOnceAndClearsAfterUse() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.OK, service.register(id, IP, "OriginalPw1"));
        assertFalse(service.hasRecoveryCode(id));
        AuthService.CodeResult issued = service.issueRecoveryCode(id, IP, "OriginalPw1");
        assertEquals(AuthResult.OK, issued.result());
        String code = issued.code();
        assertNotNull(code);
        assertEquals(19, code.length());
        assertTrue(service.hasRecoveryCode(id));

        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, "WRONG123", "NewPass99"));
        assertTrue(service.hasRecoveryCode(id));

        assertEquals(AuthResult.SHORT_PASSWORD, service.recoverWithCode(id, IP, code, "ab"));
        assertTrue(service.hasRecoveryCode(id));

        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, code, "NewPass99"));
        assertFalse(service.hasRecoveryCode(id));
        assertTrue(service.hasConfiguredPassword(id));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, code, "NewPass88"));

        service.logout(id);
        assertEquals(AuthResult.WRONG_PASSWORD, service.login(id, IP, "OriginalPw1"));
        assertEquals(AuthResult.OK, service.login(id, IP, "NewPass99"));
    }

    private static String totpCode(String secret, long timeWindow) throws Exception {
        byte[] key = decodeBase32(secret);
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(key, "HmacSHA1"));
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.putLong(timeWindow);
        byte[] hash = mac.doFinal(buffer.array());
        int offset = hash[hash.length - 1] & 0xF;
        int binary = ((hash[offset] & 0x7F) << 24)
                | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8)
                | (hash[offset + 3] & 0xFF);
        return String.format("%06d", binary % 1000000);
    }

    private static byte[] decodeBase32(String value) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        int buffer = 0;
        int bitsLeft = 0;
        byte[] output = new byte[value.length() * 5 / 8];
        int index = 0;
        for (char character : value.toUpperCase().toCharArray()) {
            int digit = alphabet.indexOf(character);
            if (digit < 0) {
                continue;
            }
            buffer = (buffer << 5) | digit;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                output[index++] = (byte) (buffer >> bitsLeft);
            }
        }
        return output;
    }
}
