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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.favre.lib.crypto.bcrypt.BCrypt;
import dev.zellys.nexus.auth.AuthService.AuthResult;
import dev.zellys.nexus.common.store.YamlStore;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class AuthRecoveryTest {
    private static final String IP = "10.0.0.1";
    private static final String PASSWORD = "OriginalPw1";
    private static final String NEW_PASSWORD = "BrandNewPw2";

    private static final class MovingClock extends Clock {
        private Instant now = Instant.parse("2026-12-01T10:00:00Z");

        void advance(long seconds) {
            now = now.plusSeconds(seconds);
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @TempDir
    private Path dir;

    private YamlStore store;
    private AuthService service;
    private MovingClock clock;
    private final List<String> audit = new ArrayList<>();

    @BeforeEach
    void setup() {
        clock = new MovingClock();
        store = new YamlStore(dir.resolve("auth.yml"));
        service = new AuthService(store);
        service.useClock(clock);
        service.setAudit((actor, action, target, outcome) -> audit.add(actor + "|" + action + "|" + target + "|" + outcome));
    }

    private int accounts;

    private UUID account() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.OK, service.register(id, "10.9." + (accounts++ / 2) + ".1", PASSWORD));
        return id;
    }

    private String code(UUID id) {
        AuthService.CodeResult result = service.issueRecoveryCode(id, IP, PASSWORD);
        assertEquals(AuthResult.OK, result.result());
        return result.code();
    }

    @Test
    void codeIsSixteenCharactersGroupedAndFromTheAlphabet() {
        String code = code(account());
        assertEquals(19, code.length());
        assertTrue(code.matches("([A-Z2-9]{4}-){3}[A-Z2-9]{4}"), code);
    }

    @Test
    void twoCodesDiffer() {
        UUID id = account();
        assertNotEquals(code(id), code(id));
    }

    @Test
    void codeLengthFollowsConfigAndNeverDropsBelowThirteen() {
        UUID id = account();
        service.configureRecovery(8, 15, true, 4, 8, true);
        assertEquals(13, AuthService.normalizeCode(code(id)).length());
        service.configureRecovery(24, 15, true, 4, 8, true);
        assertEquals(24, AuthService.normalizeCode(code(id)).length());
    }

    @Test
    void theCodeIsNeverStoredInClearText() throws Exception {
        UUID id = account();
        String code = code(id);
        service.issueAdminReset(id, "Marta");
        String file = Files.readString(dir.resolve("auth.yml"));
        assertFalse(file.contains(AuthService.normalizeCode(code)));
        assertFalse(file.contains(code));
        assertTrue(file.contains("recovery_hash"));
        assertTrue(file.contains("reset_hash"));
    }

    @Test
    void creatingACodeNeedsThePasswordAndCountsAMissAsAFailure() {
        UUID id = account();
        AuthService.CodeResult result = service.issueRecoveryCode(id, IP, "wrong-password");
        assertEquals(AuthResult.WRONG_PASSWORD, result.result());
        assertNull(result.code());
        assertFalse(service.hasRecoveryCode(id));
        for (int i = 0; i < 6; i++) {
            service.issueRecoveryCode(id, IP, "wrong-password");
        }
        assertEquals(AuthResult.LOCKED_OUT, service.issueRecoveryCode(id, IP, PASSWORD).result());
    }

    @Test
    void savedCodeSetsANewPasswordOnceAndSessionsEnd() {
        UUID id = account();
        String code = code(id);
        service.setRemember(id, true);
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, code.toLowerCase().replace("-", " "), NEW_PASSWORD));
        assertFalse(service.isAuthed(id, IP), "the session ends when a code is used");
        assertFalse(service.isRemembered(id));
        assertFalse(service.hasRecoveryCode(id));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, code, "AnotherPw3"), "one use only");
        assertEquals(AuthResult.WRONG_PASSWORD, service.login(id, IP, PASSWORD));
        assertEquals(AuthResult.OK, service.login(id, IP, NEW_PASSWORD));
    }

    @Test
    void recoveryRemovesTheAuthenticatorAndThePin() throws Exception {
        UUID id = account();
        assertEquals(AuthResult.OK, service.setPin(id, "4821"));
        String secret = service.setupTotp(id);
        assertTrue(service.confirmTotp(id, totpCode(secret, clock.instant().getEpochSecond() / 30)));
        assertTrue(service.requiresTotp(id));
        assertTrue(service.requiresPin(id));
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, code(id), NEW_PASSWORD));
        assertFalse(service.requiresTotp(id));
        assertFalse(service.requiresPin(id));
        assertEquals(AuthResult.OK, service.login(id, IP, NEW_PASSWORD));
    }

    @Test
    void secondStepsStayWhenTheOptionIsOff() {
        UUID id = account();
        service.configureRecovery(16, 15, false, 4, 8, true);
        service.setPin(id, "4821");
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, code(id), NEW_PASSWORD));
        assertTrue(service.requiresPin(id));
    }

    @Test
    void adminCodeWorksOnceThenExpires() {
        UUID id = account();
        AuthService.CodeResult reset = service.issueAdminReset(id, "Marta");
        assertTrue(service.hasPendingReset(id));
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, reset.code(), NEW_PASSWORD));
        assertFalse(service.hasPendingReset(id));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, reset.code(), "AnotherPw3"));
    }

    @Test
    void adminCodeExpiresAfterTheConfiguredMinutes() {
        UUID id = account();
        service.configureRecovery(16, 5, true, 4, 8, true);
        AuthService.CodeResult reset = service.issueAdminReset(id, "Marta");
        clock.advance(5 * 60 - 1);
        assertTrue(service.hasPendingReset(id));
        clock.advance(2);
        assertFalse(service.hasPendingReset(id));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, reset.code(), NEW_PASSWORD));
        assertEquals(AuthResult.OK, service.login(id, IP, PASSWORD), "nothing changed on the account");
    }

    @Test
    void anotherAdminCodeCancelsThePreviousOne() {
        UUID id = account();
        String first = service.issueAdminReset(id, "Marta").code();
        String second = service.issueAdminReset(id, "Luis").code();
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, first, NEW_PASSWORD));
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, second, NEW_PASSWORD));
    }

    @Test
    void cancelledResetCannotBeUsed() {
        UUID id = account();
        String reset = service.issueAdminReset(id, "Marta").code();
        assertTrue(service.cancelAdminReset(id, "Marta"));
        assertFalse(service.cancelAdminReset(id, "Marta"), "nothing left to cancel");
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, reset, NEW_PASSWORD));
    }

    @Test
    void adminResetOfAnUnknownAccountIsRefused() {
        assertEquals(AuthResult.NOT_REGISTERED, service.issueAdminReset(UUID.randomUUID(), "Marta").result());
    }

    @Test
    void wrongUsedAndExpiredCodesAnswerTheSame() {
        UUID id = account();
        String used = code(id);
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, used, NEW_PASSWORD));
        String expired = service.issueAdminReset(id, "Marta").code();
        clock.advance(3600);
        AuthResult wrong = service.recoverWithCode(id, IP, "ZZZZ-ZZZZ-ZZZZ-ZZZZ", "AnotherPw3");
        assertEquals(wrong, service.recoverWithCode(id, IP, used, "AnotherPw3"));
        assertEquals(wrong, service.recoverWithCode(id, IP, expired, "AnotherPw3"));
        assertEquals(AuthResult.WRONG_PASSWORD, wrong);
    }

    @Test
    void failedCodesLockTheAccountEvenForTheRightCode() {
        UUID id = account();
        String code = code(id);
        AuthResult last = AuthResult.OK;
        for (int i = 0; i < 6; i++) {
            last = service.recoverWithCode(id, IP, "ZZZZ-ZZZZ-ZZZZ-ZZZZ", NEW_PASSWORD);
        }
        assertEquals(AuthResult.LOCKED_OUT, last);
        assertEquals(AuthResult.LOCKED_OUT, service.recoverWithCode(id, IP, code, NEW_PASSWORD));
        assertTrue(service.hasRecoveryCode(id), "the code survives a lockout");
    }

    @Test
    void aCodeOfOneAccountNeverWorksOnAnother() {
        UUID mine = account();
        UUID other = account();
        String codeOfOther = code(other);
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(mine, IP, codeOfOther, NEW_PASSWORD));
        String adminCodeOfOther = service.issueAdminReset(other, "Marta").code();
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(mine, IP, adminCodeOfOther, NEW_PASSWORD));
        assertTrue(service.hasRecoveryCode(other) && service.hasPendingReset(other), "the victim's codes stay valid");
    }

    @Test
    void guessingAcrossAccountsFromOneAddressLocksTheAddress() {
        UUID first = account();
        UUID second = account();
        String code = code(second);
        AuthResult last = AuthResult.OK;
        for (int i = 0; i < 6; i++) {
            last = service.recoverWithCode(first, IP, "ZZZZ-ZZZZ-ZZZZ-ZZZZ", NEW_PASSWORD);
        }
        assertEquals(AuthResult.LOCKED_OUT, last);
        assertEquals(AuthResult.LOCKED_OUT, service.recoverWithCode(second, IP, code, NEW_PASSWORD));
    }

    @Test
    void aReplayedRecoveryCodeNeverChangesThePasswordAgain() {
        UUID id = account();
        String code = code(id);
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, code, NEW_PASSWORD));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, "10.77.0.1", code, "Attacker-pw-9"));
        assertEquals(AuthResult.OK, service.login(id, "10.77.0.2", NEW_PASSWORD));
    }

    @Test
    void aWeakNewPasswordIsAnsweredBeforeTheCodeIsChecked() {
        UUID id = account();
        String code = code(id);
        assertEquals(AuthResult.SHORT_PASSWORD, service.recoverWithCode(id, IP, "ZZZZ-ZZZZ-ZZZZ-ZZZZ", "ab"),
                "no hint whether the code was right");
        assertEquals(AuthResult.SHORT_PASSWORD, service.recoverWithCode(id, IP, code, "ab"));
        assertTrue(service.hasRecoveryCode(id), "a refused password does not use the code up");
    }

    @Test
    void emptyAndNullCodesAreRefused() {
        UUID id = account();
        code(id);
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, "", NEW_PASSWORD));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, null, NEW_PASSWORD));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, " - - ", NEW_PASSWORD));
    }

    @Test
    void anAccountWithoutCodesAnswersLikeAWrongCode() {
        UUID id = account();
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, "ABCD-EFGH-JKLM-NPQR", NEW_PASSWORD));
        assertEquals(AuthResult.NOT_REGISTERED, service.recoverWithCode(UUID.randomUUID(), IP, "ABCD-EFGH-JKLM-NPQR", NEW_PASSWORD));
    }

    @Test
    void anOldEightCharacterCodeStillWorks() {
        UUID id = account();
        Object root = store.load().get("users");
        @SuppressWarnings("unchecked")
        java.util.Map<String, java.util.Map<String, Object>> users = (java.util.Map<String, java.util.Map<String, Object>>) root;
        java.util.Map<String, java.util.Map<String, Object>> copy = new java.util.HashMap<>();
        users.forEach((key, value) -> copy.put(key, new java.util.HashMap<>(value)));
        copy.get(id.toString()).put("recovery_hash", BCrypt.withDefaults().hashToString(10, "ABCD2345".toCharArray()));
        store.save(java.util.Map.of("users", copy));
        service.reload();
        assertTrue(service.hasRecoveryCode(id));
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, "abcd-2345", NEW_PASSWORD));
    }

    @Test
    void notifiesTheAccountAfterAnAdminReset() {
        UUID id = account();
        assertNull(service.takeResetNotice(id));
        service.recoverWithCode(id, IP, service.issueAdminReset(id, "Marta").code(), NEW_PASSWORD);
        AuthService.ResetNotice notice = service.takeResetNotice(id);
        assertNotNull(notice);
        assertEquals("Marta", notice.actor());
        assertTrue(notice.byAdmin());
        assertEquals(clock.instant().getEpochSecond(), notice.at());
        assertNull(service.takeResetNotice(id), "shown once");
    }

    @Test
    void notifiesTheAccountAfterARecoveryCodeWasUsed() {
        UUID id = account();
        service.recoverWithCode(id, IP, code(id), NEW_PASSWORD);
        AuthService.ResetNotice notice = service.takeResetNotice(id);
        assertNotNull(notice);
        assertFalse(notice.byAdmin());
    }

    @Test
    void noNoticeWithoutARecovery() {
        UUID id = account();
        code(id);
        service.changePassword(id, PASSWORD, NEW_PASSWORD);
        assertNull(service.takeResetNotice(id));
    }

    @Test
    void changingThePasswordInvalidatesBothCodes() {
        UUID id = account();
        String saved = code(id);
        String admin = service.issueAdminReset(id, "Marta").code();
        assertEquals(AuthResult.OK, service.changePassword(id, PASSWORD, NEW_PASSWORD));
        assertFalse(service.hasRecoveryCode(id));
        assertFalse(service.hasPendingReset(id));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, saved, "AnotherPw3"));
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, admin, "AnotherPw3"));
    }

    @Test
    void aFailedPasswordChangeKeepsTheCodes() {
        UUID id = account();
        code(id);
        assertEquals(AuthResult.WRONG_PASSWORD, service.changePassword(id, "nope-nope", NEW_PASSWORD));
        assertTrue(service.hasRecoveryCode(id));
    }

    @Test
    void creatingANewCodeReplacesTheOldOne() {
        UUID id = account();
        String first = code(id);
        String second = code(id);
        assertEquals(AuthResult.WRONG_PASSWORD, service.recoverWithCode(id, IP, first, NEW_PASSWORD));
        assertEquals(AuthResult.OK, service.recoverWithCode(id, IP, second, NEW_PASSWORD));
    }

    @Test
    void statusShowsCreationAndLastUse() {
        UUID id = account();
        assertEquals(new AuthService.RecoveryStatus(false, 0L, 0L), service.recoveryStatus(id));
        long created = clock.instant().getEpochSecond();
        String code = code(id);
        assertEquals(new AuthService.RecoveryStatus(true, created, 0L), service.recoveryStatus(id));
        clock.advance(120);
        service.recoverWithCode(id, IP, code, NEW_PASSWORD);
        AuthService.RecoveryStatus used = service.recoveryStatus(id);
        assertFalse(used.active());
        assertEquals(created + 120, used.usedAt());
    }

    @Test
    void overviewListsAccountsWithoutAnyCodeValue() {
        UUID withCode = account();
        UUID used = account();
        UUID pending = account();
        UUID nothing = account();
        String code = code(withCode);
        service.recoverWithCode(used, IP, code(used), NEW_PASSWORD);
        service.issueAdminReset(pending, "Marta");
        List<AuthService.RecoveryRow> rows = service.recoveryOverview();
        assertEquals(3, rows.size());
        assertTrue(rows.stream().anyMatch(r -> r.uuid().equals(withCode) && r.active() && !r.pendingReset()));
        assertTrue(rows.stream().anyMatch(r -> r.uuid().equals(used) && !r.active() && r.usedAt() > 0));
        assertTrue(rows.stream().anyMatch(r -> r.uuid().equals(pending) && r.pendingReset()));
        assertTrue(rows.stream().noneMatch(r -> r.uuid().equals(nothing)));
        assertFalse(rows.toString().contains(AuthService.normalizeCode(code)));
    }

    @Test
    void offerAfterRegisterFollowsTheConfigAndEndsWhenACodeExists() {
        UUID id = account();
        assertTrue(service.recoveryOfferDue(id));
        code(id);
        assertFalse(service.recoveryOfferDue(id));
        service.configureRecovery(16, 15, true, 4, 8, false);
        UUID other = account();
        assertFalse(service.recoveryOfferDue(other));
    }

    @Test
    void laterEndsTheOffer() {
        UUID id = account();
        service.dismissRecoveryOffer(id);
        assertFalse(service.recoveryOfferDue(id));
        assertFalse(service.hasRecoveryCode(id));
    }

    @Test
    void auditRecordsEveryStepAndNeverACode() {
        UUID id = account();
        String saved = code(id);
        service.issueAdminReset(id, "Marta");
        service.cancelAdminReset(id, "Marta");
        service.recoverWithCode(id, IP, "ZZZZ-ZZZZ-ZZZZ-ZZZZ", NEW_PASSWORD);
        service.recoverWithCode(id, IP, saved, NEW_PASSWORD);
        String all = String.join("\n", audit);
        assertTrue(all.contains("recovery-create"), all);
        assertTrue(all.contains("Marta|reset-issue"), all);
        assertTrue(all.contains("Marta|reset-cancel"), all);
        assertTrue(all.contains("recovery-redeem|" + id + "|DENIED"), all);
        assertTrue(all.contains("recovery-redeem|" + id + "|OK"), all);
        assertFalse(all.contains(AuthService.normalizeCode(saved)));
        assertFalse(all.contains(NEW_PASSWORD));
        assertFalse(all.contains(PASSWORD));
    }

    @Test
    void accountLogNeverHoldsACodeOrAPassword() {
        UUID id = account();
        String saved = code(id);
        service.recoverWithCode(id, IP, saved, NEW_PASSWORD);
        String logs = String.join("\n", service.getLogs(id));
        assertTrue(logs.contains("password_recovered"), logs);
        assertFalse(logs.contains(AuthService.normalizeCode(saved)));
        assertFalse(logs.contains(NEW_PASSWORD));
    }

    @Test
    void turningOffTheAuthenticatorAndPinNeedsThePassword() throws Exception {
        UUID id = account();
        service.setPin(id, "4821");
        String secret = service.setupTotp(id);
        assertTrue(service.confirmTotp(id, totpCode(secret, clock.instant().getEpochSecond() / 30)));
        assertEquals(AuthResult.WRONG_PASSWORD, service.disableTotp(id, IP, "nope-nope"));
        assertEquals(AuthResult.WRONG_PASSWORD, service.resetPin(id, IP, "nope-nope"));
        assertTrue(service.requiresTotp(id));
        assertTrue(service.requiresPin(id));
        assertEquals(AuthResult.OK, service.disableTotp(id, IP, PASSWORD));
        assertEquals(AuthResult.OK, service.resetPin(id, IP, PASSWORD));
    }

    @Test
    void anAuthenticatorCodeWorksOnlyOncePerStep() throws Exception {
        UUID id = account();
        String secret = service.setupTotp(id);
        long window = clock.instant().getEpochSecond() / 30;
        assertTrue(service.confirmTotp(id, totpCode(secret, window)));
        service.logout(id);
        clock.advance(30);
        long next = clock.instant().getEpochSecond() / 30;
        String once = totpCode(secret, next);
        assertEquals(AuthResult.OK, service.login(id, IP, PASSWORD, once, null));
        service.logout(id);
        assertEquals(AuthResult.TOTP_INVALID, service.login(id, IP, PASSWORD, once, null));
    }

    @Test
    void aPinIsDigitsOnlyWithinTheConfiguredLength() {
        UUID id = account();
        service.configureRecovery(16, 15, true, 5, 6, true);
        assertEquals(AuthResult.PIN_FORMAT, service.setPin(id, "12ab"));
        assertEquals(AuthResult.PIN_FORMAT, service.setPin(id, "1234"));
        assertEquals(AuthResult.PIN_FORMAT, service.setPin(id, "1234567"));
        assertEquals(AuthResult.PIN_FORMAT, service.setPin(id, " 12345"));
        assertEquals(AuthResult.OK, service.setPin(id, "12345"));
    }

    @Test
    void rememberMeExpiresAfterTheSessionLength() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.OK, service.register(id, IP, PASSWORD));
        service.setRemember(id, true);
        service.logout(id);
        assertTrue(service.isAuthed(id, IP));
        assertFalse(service.isAuthed(id, "10.0.0.9"));
        clock.advance(13 * 3600);
        assertFalse(service.isAuthed(id, IP), "remember me runs out");
        assertFalse(service.hasSession(id, IP));
    }

    @Test
    void rememberMeDoesNotCountAsASessionForStaff() {
        UUID id = UUID.randomUUID();
        assertEquals(AuthResult.OK, service.register(id, IP, PASSWORD));
        service.setRemember(id, true);
        service.logout(id);
        assertTrue(service.isAuthed(id, IP));
        assertFalse(service.hasSession(id, IP));
    }

    @Test
    void formatTimeIsUtc() {
        assertEquals("2026-12-01 10:00", AuthService.formatTime(Instant.parse("2026-12-01T10:00:30Z").getEpochSecond()));
    }

    @Test
    void settingsClampTheirValues() {
        org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
        yaml.set("recovery.code-length", 4);
        yaml.set("recovery.admin-code-minutes", 0);
        yaml.set("pin.min-length", 1);
        yaml.set("pin.max-length", 99);
        RecoverySettings settings = RecoverySettings.read(yaml);
        assertEquals(13, settings.codeLength());
        assertEquals(1L, settings.adminCodeMinutes());
        assertEquals(4, settings.pinMinLength());
        assertEquals(16, settings.pinMaxLength());
        RecoverySettings defaults = RecoverySettings.read(new org.bukkit.configuration.file.YamlConfiguration());
        assertEquals(new RecoverySettings(true, 16, 15L, true, 4, 8, true), defaults);
    }

    private static String totpCode(String secret, long timeWindow) throws Exception {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        int buffer = 0;
        int bitsLeft = 0;
        byte[] key = new byte[secret.length() * 5 / 8];
        int index = 0;
        for (char character : secret.toUpperCase().toCharArray()) {
            int digit = alphabet.indexOf(character);
            if (digit < 0) {
                continue;
            }
            buffer = (buffer << 5) | digit;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                key[index++] = (byte) (buffer >> bitsLeft);
            }
        }
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(key, "HmacSHA1"));
        ByteBuffer window = ByteBuffer.allocate(8);
        window.putLong(timeWindow);
        byte[] hash = mac.doFinal(window.array());
        int offset = hash[hash.length - 1] & 0xF;
        int binary = ((hash[offset] & 0x7F) << 24) | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8) | (hash[offset + 3] & 0xFF);
        return String.format("%06d", binary % 1000000);
    }
}
