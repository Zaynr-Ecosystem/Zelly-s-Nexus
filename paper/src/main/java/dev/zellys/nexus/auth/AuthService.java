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

import at.favre.lib.crypto.bcrypt.BCrypt;
import dev.zellys.nexus.common.store.YamlStore;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class AuthService {
    static final long SESSION_SECONDS = 12 * 60 * 60;
    static final int MAX_ACCOUNTS_PER_IP = 3;
    static final int MIN_PASSWORD_LENGTH = 4;

    public enum AuthResult {
        OK,
        ALREADY_REGISTERED,
        NOT_REGISTERED,
        WRONG_PASSWORD,
        TOO_MANY_ACCOUNTS,
        SHORT_PASSWORD,
        LONG_PASSWORD,
        WEAK_PASSWORD,
        LOCKED_OUT,
        TOTP_REQUIRED,
        TOTP_INVALID,
        PIN_REQUIRED,
        PIN_INVALID,
        PIN_FORMAT
    }

    public enum AutoLoginOutcome {
        FAILED,
        AUTHENTICATED,
        AUTO_CREATED;

        public boolean authenticated() {
            return this != FAILED;
        }
    }

    private final YamlStore store;
    private volatile SecretBox box;
    final AuthSecurity security;
    private final MojangResolver mojangResolver;
    private final PremiumVerifier premiumVerifier;
    private volatile long sessionSeconds;
    private volatile int maxAccountsPerIp;
    final Map<String, Map<String, Object>> users = new HashMap<>();
    private final Map<UUID, Long> sessions = new HashMap<>();
    final Map<UUID, String> lastIp = new HashMap<>();
    private final AuthSecondFactor secondFactor = new AuthSecondFactor(this);
    private final AuthResets resets = new AuthResets(this);
    private volatile int recoveryCodeLength = 16;
    volatile long adminCodeSeconds = 15 * 60L;
    private volatile boolean clearSecondFactor = true;
    private volatile int pinMinLength = 4;
    private volatile int pinMaxLength = 8;
    private volatile boolean offerAfterRegister = true;
    volatile AuditSink audit = (actor, action, target, outcome) -> { };
    private volatile java.time.Clock clock = java.time.Clock.systemUTC();

    /** Receives one line per recovery event: who, what, whom, outcome. Never a code or a password. */
    @FunctionalInterface
    public interface AuditSink {
        void record(String actor, String action, String target, String outcome);
    }

    /** What a player can see about their own recovery code. */
    public record RecoveryStatus(boolean active, long createdAt, long usedAt) {
    }

    /** One row of the admin overview; no code value. */
    public record RecoveryRow(UUID uuid, boolean active, long createdAt, long usedAt, boolean pendingReset) {
    }

    public void setAudit(AuditSink sink) {
        this.audit = sink != null ? sink : (actor, action, target, outcome) -> { };
    }

    /** A recovery code issued, or why none was. */
    public record CodeResult(AuthResult result, String code) {
    }

    /** Who reset an account and when (epoch seconds), shown once at the next sign-in. */
    public record ResetNotice(String actor, long at, boolean byAdmin) {
    }

    /** Values of the recovery and PIN options; the recovery code is never shorter than 13 characters. */
    public void configureRecovery(int codeLength, long adminCodeMinutes, boolean clearSecondFactor,
                                  int pinMin, int pinMax, boolean offerAfterRegister) {
        this.offerAfterRegister = offerAfterRegister;
        this.recoveryCodeLength = Math.max(RecoverySettings.MIN_CODE_LENGTH, Math.min(RecoverySettings.MAX_CODE_LENGTH, codeLength));
        this.adminCodeSeconds = Math.max(1L, adminCodeMinutes) * 60L;
        this.clearSecondFactor = clearSecondFactor;
        this.pinMinLength = Math.max(1, pinMin);
        this.pinMaxLength = Math.max(this.pinMinLength, pinMax);
    }

    public long adminCodeMinutes() {
        return adminCodeSeconds / 60L;
    }

    /** Date and time in UTC, for chat and dialogs. */
    public static String formatTime(long epochSeconds) {
        return java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT)
                .withZone(java.time.ZoneOffset.UTC).format(java.time.Instant.ofEpochSecond(epochSeconds));
    }

    public int pinMinLength() {
        return pinMinLength;
    }

    public int pinMaxLength() {
        return pinMaxLength;
    }

    void useClock(java.time.Clock clock) {
        this.clock = clock;
    }

    long now() {
        return clock.instant().getEpochSecond();
    }
    public AuthService(YamlStore store) {
        this(store, new AuthSecurity(), new MojangResolver(), PremiumVerifier.disabled());
    }

    public AuthService(YamlStore store, AuthSecurity security, MojangResolver mojangResolver) {
        this(store, security, mojangResolver, PremiumVerifier.disabled());
    }

    public AuthService(YamlStore store, AuthSecurity security, MojangResolver mojangResolver,
                       dev.zellys.nexus.config.NexusConfig.AuthSettings settings) {
        this(store, security, mojangResolver, PremiumVerifier.disabled(), settings);
    }

    public AuthService(YamlStore store, AuthSecurity security, MojangResolver mojangResolver,
                       PremiumVerifier premiumVerifier) {
        this(store, security, mojangResolver, premiumVerifier, SESSION_SECONDS, MAX_ACCOUNTS_PER_IP);
    }

    public AuthService(YamlStore store, AuthSecurity security, MojangResolver mojangResolver,
                       PremiumVerifier premiumVerifier, dev.zellys.nexus.config.NexusConfig.AuthSettings settings) {
        this(store, security, mojangResolver, premiumVerifier,
                settings.sessionSeconds(),
                settings.maxAccountsPerIp());
    }

    public AuthService(YamlStore store, AuthSecurity security, MojangResolver mojangResolver, long sessionSeconds,
                       int maxAccountsPerIp) {
        this(store, security, mojangResolver, PremiumVerifier.disabled(), sessionSeconds, maxAccountsPerIp);
    }

    public AuthService(YamlStore store, AuthSecurity security, MojangResolver mojangResolver,
                       PremiumVerifier premiumVerifier, long sessionSeconds, int maxAccountsPerIp) {
        this.store = store;
        this.security = security;
        this.mojangResolver = mojangResolver;
        this.premiumVerifier = premiumVerifier != null ? premiumVerifier : PremiumVerifier.disabled();
        this.sessionSeconds = sessionSeconds;
        this.maxAccountsPerIp = maxAccountsPerIp;
        loadUsers();
    }

    public void update(dev.zellys.nexus.config.NexusConfig.AuthSettings settings) {
        if (settings != null) {
            this.sessionSeconds = settings.sessionSeconds();
            this.maxAccountsPerIp = settings.maxAccountsPerIp();
            security.updateBounds(
                    settings.minPasswordLength(),
                    settings.maxPasswordLength(),
                    settings.maxFailedAttempts(),
                    settings.lockoutSeconds()
            );
        }
    }

    public AuthSecurity security() {
        return security;
    }

    public MojangResolver mojangResolver() {
        return mojangResolver;
    }

    public synchronized void reload() {
        users.clear();
        sessions.clear();
        loadUsers();
    }

    @SuppressWarnings("unchecked")
    private void loadUsers() {
        Object root = store.load().get("users");
        if (root instanceof Map) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) root).entrySet()) {
                if (entry.getKey() instanceof String && entry.getValue() instanceof Map) {
                    users.put((String) entry.getKey(), new HashMap<>((Map<String, Object>) entry.getValue()));
                }
            }
        }
    }

    public synchronized void useSecretBox(SecretBox secretBox) {
        this.box = secretBox;
        boolean changed = false;
        for (Map<String, Object> data : users.values()) {
            for (String field : SEALED_FIELDS) {
                if (data.get(field) instanceof String plain && !secretBox.sealed(plain)) {
                    data.put(field, secretBox.seal(plain));
                    changed = true;
                }
            }
        }
        if (changed) {
            persist();
        }
    }

    private static final List<String> SEALED_FIELDS = List.of("email", "totp", "phone");

    /**
     * Removes the e-mail addresses and phone numbers stored by removed features. Runs after the fields are sealed,
     * and only when {@code backup} saved a copy first.
     */
    public synchronized boolean dropContactData(java.util.function.BooleanSupplier backup) {
        if (box == null || !AuthMigrations.dropContactData(users, backup)) {
            return false;
        }
        persist();
        return true;
    }

    /** Accounts stored with the old mode name {@code cracked} become {@code password}, only when {@code backup} saved a copy. */
    public synchronized boolean renameRetiredMode(java.util.function.BooleanSupplier backup) {
        if (!AuthMigrations.renameRetiredMode(users, backup)) {
            return false;
        }
        persist();
        return true;
    }

    String seal(String value) {
        SecretBox current = box;
        return current == null ? value : current.seal(value);
    }

    private String unseal(String value) {
        SecretBox current = box;
        if (current == null) {
            return value;
        }
        String plain = current.unseal(value);
        return plain == null ? "" : plain;
    }

    public synchronized Map<String, String> sensitiveFields(UUID uuid) {
        Map<String, String> out = new java.util.LinkedHashMap<>();
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return out;
        }
        out.put("totp", String.valueOf(data.get("totp") instanceof String));
        out.put("pin", String.valueOf(data.get("pin") instanceof String));
        out.put("recovery_code", String.valueOf(data.get("recovery_hash") instanceof String));
        return out;
    }

    public synchronized boolean hasAccount(UUID uuid) {
        return users.containsKey(uuid.toString());
    }

    public synchronized AuthResult register(UUID uuid, String ip, String password) {
        return register(uuid, ip, password, null);
    }

    public synchronized AuthResult register(UUID uuid, String ip, String password, String username) {
        AuthSecurity.PasswordStrength strength = security.validatePassword(username, password);
        if (strength == AuthSecurity.PasswordStrength.TOO_SHORT) {
            return AuthResult.SHORT_PASSWORD;
        }
        if (strength == AuthSecurity.PasswordStrength.TOO_LONG) {
            return AuthResult.LONG_PASSWORD;
        }
        if (strength != AuthSecurity.PasswordStrength.OK) {
            return AuthResult.WEAK_PASSWORD;
        }
        if (hasAccount(uuid)) {
            return AuthResult.ALREADY_REGISTERED;
        }
        if (countAccounts(ip) >= maxAccountsPerIp) {
            return AuthResult.TOO_MANY_ACCOUNTS;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("hash", BCrypt.withDefaults().hashToString(10, password.toCharArray()));
        data.put("password_configured", true);
        data.put("ip", ip);
        data.put("mode", "auto");
        data.put("seen", now());
        if (offerAfterRegister) {
            data.put("recovery_offer", true);
        }
        users.put(uuid.toString(), data);
        persist();
        authenticate(uuid, ip);
        security.reset(uuid, ip);
        addLog(uuid, ip, "registered");
        return AuthResult.OK;
    }

    public synchronized AuthResult login(UUID uuid, String ip, String password) {
        return login(uuid, ip, password, null, null);
    }

    public synchronized AuthResult login(UUID uuid, String ip, String password, String totp, String pin) {
        AuthSecurity.LockStatus lock = security.checkLock(uuid, ip);
        if (lock.locked()) {
            return AuthResult.LOCKED_OUT;
        }
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        Object hash = data.get("hash");
        if (!(hash instanceof String) || !BCrypt.verifyer().verify(password.toCharArray(), ((String) hash).toCharArray()).verified) {
            security.recordFailure(uuid, ip);
            addLog(uuid, ip, "login_failed");
            return AuthResult.WRONG_PASSWORD;
        }
        if (data.get("totp") instanceof String storedSecret) {
            String secret = unseal(storedSecret);
            if (totp == null || totp.isBlank()) {
                return AuthResult.TOTP_REQUIRED;
            }
            long step = totpStep(secret, totp.strip());
            if (step < 0 || step <= lastTotpStep(data)) {
                security.recordFailure(uuid, ip);
                addLog(uuid, ip, "login_failed_totp");
                return AuthResult.TOTP_INVALID;
            }
            data.put("totp_last", step);
        }
        if (data.get("pin") instanceof String pinHash) {
            if (pin == null || pin.isBlank()) {
                return AuthResult.PIN_REQUIRED;
            }
            if (!BCrypt.verifyer().verify(pin.toCharArray(), pinHash.toCharArray()).verified) {
                security.recordFailure(uuid, ip);
                addLog(uuid, ip, "login_failed_pin");
                return AuthResult.PIN_INVALID;
            }
        }
        security.reset(uuid, ip);
        data.put("seen", now());
        data.put("ip", ip);
        persist();
        authenticate(uuid, ip);
        addLog(uuid, ip, "login_success");
        return AuthResult.OK;
    }

    public synchronized void logout(UUID uuid) {
        sessions.remove(uuid);
        lastIp.remove(uuid);
        secondFactor.clearPending(uuid);
    }

    public synchronized AuthResult unregister(UUID uuid, String password) {
        String ip = lastIp.get(uuid);
        AuthSecurity.LockStatus lock = security.checkLock(uuid, ip);
        if (lock.locked()) {
            return AuthResult.LOCKED_OUT;
        }
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        Object hash = data.get("hash");
        if (!(hash instanceof String) || !BCrypt.verifyer().verify(password.toCharArray(), ((String) hash).toCharArray()).verified) {
            security.recordFailure(uuid, ip);
            return AuthResult.WRONG_PASSWORD;
        }
        security.reset(uuid, ip);
        users.remove(uuid.toString());
        logout(uuid);
        persist();
        return AuthResult.OK;
    }

    /** Checks the player's own password with the same lockout as sign-in; nothing is changed. */
    public synchronized AuthResult verifyPassword(UUID uuid, String password) {
        String ip = lastIp.get(uuid);
        AuthSecurity.LockStatus lock = security.checkLock(uuid, ip);
        if (lock.locked()) {
            return AuthResult.LOCKED_OUT;
        }
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        Object hash = data.get("hash");
        if (!(hash instanceof String) || !BCrypt.verifyer().verify(password.toCharArray(), ((String) hash).toCharArray()).verified) {
            security.recordFailure(uuid, ip);
            return AuthResult.WRONG_PASSWORD;
        }
        security.reset(uuid, ip);
        return AuthResult.OK;
    }

    public synchronized AuthResult deleteAccount(UUID target) {
        if (users.remove(target.toString()) == null) {
            return AuthResult.NOT_REGISTERED;
        }
        logout(target);
        persist();
        return AuthResult.OK;
    }

    public synchronized AuthResult changePassword(UUID uuid, String oldPassword, String newPassword) {
        String ip = lastIp.get(uuid);
        AuthSecurity.LockStatus lock = security.checkLock(uuid, ip);
        if (lock.locked()) {
            return AuthResult.LOCKED_OUT;
        }
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        AuthResult validation = validateNewPassword(null, newPassword);
        if (validation != AuthResult.OK) {
            return validation;
        }
        Object hash = data.get("hash");
        if (!(hash instanceof String) || !BCrypt.verifyer().verify(oldPassword.toCharArray(), ((String) hash).toCharArray()).verified) {
            security.recordFailure(uuid, ip);
            return AuthResult.WRONG_PASSWORD;
        }
        security.reset(uuid, ip);
        data.put("hash", BCrypt.withDefaults().hashToString(10, newPassword.toCharArray()));
        data.put("password_configured", true);
        dropCodes(data);
        persist();
        addLog(uuid, ip, "password_changed");
        return AuthResult.OK;
    }

    public synchronized boolean hasConfiguredPassword(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        Map<String, Object> data = users.get(uuid.toString());
        return data != null && !Boolean.FALSE.equals(data.get("password_configured"));
    }

    public synchronized AuthResult setInitialPassword(UUID uuid, String newPassword) {
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        if (hasConfiguredPassword(uuid)) {
            return AuthResult.ALREADY_REGISTERED;
        }
        AuthResult validation = validateNewPassword(null, newPassword);
        if (validation != AuthResult.OK) {
            return validation;
        }
        data.put("hash", BCrypt.withDefaults().hashToString(10, newPassword.toCharArray()));
        data.put("password_configured", true);
        dropCodes(data);
        persist();
        addLog(uuid, "account", "initial_password_set");
        return AuthResult.OK;
    }

    public synchronized boolean hasRecoveryCode(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        Map<String, Object> data = users.get(uuid.toString());
        return data != null && data.get("recovery_hash") instanceof String;
    }

    /** Checks the current password of a signed-in player, counting a miss like a failed sign-in. */
    AuthResult checkPassword(UUID uuid, String ip, String password) {
        AuthSecurity.LockStatus lock = security.checkLock(uuid, ip);
        if (lock.locked()) {
            return AuthResult.LOCKED_OUT;
        }
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        if (password == null || !(data.get("hash") instanceof String hash)
                || !BCrypt.verifyer().verify(password.toCharArray(), hash.toCharArray()).verified) {
            security.recordFailure(uuid, ip);
            addLog(uuid, ip, "security_password_failed");
            return AuthResult.WRONG_PASSWORD;
        }
        security.reset(uuid, ip);
        return AuthResult.OK;
    }

    String newCode() {
        return RecoveryCodes.generate(recoveryCodeLength);
    }

    /** Groups a code as XXXX-XXXX-XXXX-XXXX for display. */
    public static String formatCode(String code) {
        return RecoveryCodes.format(code);
    }

    /** Drops dashes and spaces and upper-cases what the player typed. */
    static String normalizeCode(String code) {
        return RecoveryCodes.normalize(code);
    }

    private static void dropCodes(Map<String, Object> data) {
        data.remove("recovery_hash");
        data.remove("recovery_created");
        data.remove("recovery_offer");
        AuthResets.clear(data);
    }

    static String label(UUID uuid) {
        return uuid.toString();
    }

    /** Creates the player's own recovery code after checking the current password; the old code stops working. */
    public synchronized CodeResult issueRecoveryCode(UUID uuid, String ip, String password) {
        AuthResult check = checkPassword(uuid, ip, password);
        if (check != AuthResult.OK) {
            audit.record(label(uuid), "recovery-create", label(uuid), check.name());
            return new CodeResult(check, null);
        }
        String code = newCode();
        Map<String, Object> data = users.get(uuid.toString());
        data.put("recovery_hash", BCrypt.withDefaults().hashToString(10, code.toCharArray()));
        data.put("recovery_created", now());
        data.remove("recovery_offer");
        persist();
        addLog(uuid, "account", "recovery_code_issued");
        audit.record(label(uuid), "recovery-create", label(uuid), "OK");
        return new CodeResult(AuthResult.OK, formatCode(code));
    }

    /** An admin issues a temporary code; nothing changes on the account until the player redeems it. */
    public synchronized CodeResult issueAdminReset(UUID target, String actor) {
        return resets.issueAdminReset(target, actor);
    }

    /** True when an admin code exists for the account and has not run out. */
    public synchronized boolean hasPendingReset(UUID target) {
        return resets.hasPendingReset(target);
    }

    public synchronized boolean cancelAdminReset(UUID target, String actor) {
        return resets.cancelAdminReset(target, actor);
    }

    /** Redeems the saved recovery code or an admin code: sets a new password, ends sessions, clears TOTP and PIN. */
    public synchronized AuthResult recoverWithCode(UUID uuid, String ip, String code, String newPassword) {
        AuthSecurity.LockStatus lock = security.checkLock(uuid, ip);
        if (lock.locked()) {
            audit.record(label(uuid), "recovery-redeem", label(uuid), "LOCKED");
            return AuthResult.LOCKED_OUT;
        }
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        AuthResult validation = validateNewPassword(null, newPassword);
        if (validation != AuthResult.OK) {
            return validation;
        }
        String normalized = normalizeCode(code);
        boolean resetLive = data.get("reset_expires") instanceof Number n && n.longValue() > now();
        boolean viaReset = RecoveryCodes.matches(normalized, resetLive ? data.get("reset_hash") : null);
        boolean viaSaved = !viaReset && RecoveryCodes.matches(normalized, data.get("recovery_hash"));
        if (!viaReset && !viaSaved) {
            // Same outcome for a wrong, used or expired code.
            security.recordFailure(uuid, ip);
            addLog(uuid, ip, "recovery_failed");
            audit.record(label(uuid), "recovery-redeem", label(uuid), "DENIED");
            return AuthResult.WRONG_PASSWORD;
        }
        data.put("hash", BCrypt.withDefaults().hashToString(10, newPassword.toCharArray()));
        data.put("password_configured", true);
        data.put("reset_notice_actor", viaReset ? String.valueOf(data.get("reset_actor")) : "-");
        data.put("reset_notice_at", now());
        data.put("reset_notice_admin", viaReset);
        if (viaReset) {
            AuthResets.clear(data);
        } else {
            data.remove("recovery_hash");
            data.remove("recovery_created");
            data.put("recovery_used", now());
        }
        if (clearSecondFactor) {
            data.remove("totp");
            data.remove("totp_last");
            data.remove("pin");
        }
        data.put("remember", false);
        security.reset(uuid, ip);
        logout(uuid);
        persist();
        addLog(uuid, ip, viaReset ? "reset_redeemed" : "password_recovered");
        audit.record(label(uuid), viaReset ? "reset-redeem" : "recovery-redeem", label(uuid), "OK");
        return AuthResult.OK;
    }

    /** Takes the "your access was reset" notice, once. */
    public synchronized ResetNotice takeResetNotice(UUID uuid) {
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null || !(data.get("reset_notice_actor") instanceof String actor)
                || !(data.get("reset_notice_at") instanceof Number at)) {
            return null;
        }
        boolean byAdmin = !Boolean.FALSE.equals(data.get("reset_notice_admin"));
        data.remove("reset_notice_actor");
        data.remove("reset_notice_at");
        data.remove("reset_notice_admin");
        persist();
        return new ResetNotice(actor, at.longValue(), byAdmin);
    }

    /** Active code, creation time and last use (epoch seconds, 0 when never). */
    public synchronized RecoveryStatus recoveryStatus(UUID uuid) {
        return AuthRecoveryView.status(users, uuid);
    }

    /** Accounts that have or used a code or have a pending admin reset; never a code value. */
    public synchronized List<RecoveryRow> recoveryOverview() {
        return AuthRecoveryView.overview(users, now());
    }

    /** True while a newly registered player has not been offered, and has not made, a recovery code. */
    public synchronized boolean recoveryOfferDue(UUID uuid) {
        Map<String, Object> data = uuid == null ? null : users.get(uuid.toString());
        return data != null && Boolean.TRUE.equals(data.get("recovery_offer")) && !(data.get("recovery_hash") instanceof String);
    }

    public synchronized void dismissRecoveryOffer(UUID uuid) {
        Map<String, Object> data = uuid == null ? null : users.get(uuid.toString());
        if (data != null && data.remove("recovery_offer") != null) {
            persist();
        }
    }

    /** Records an admin action that is not a service change (access code outcome, forced sign-in). */
    public void auditEvent(String actor, String action, String target, String outcome) {
        audit.record(actor, action, target, outcome);
    }

    private AuthResult validateNewPassword(String username, String newPassword) {
        AuthSecurity.PasswordStrength strength = security.validatePassword(username, newPassword);
        return switch (strength) {
            case TOO_SHORT -> AuthResult.SHORT_PASSWORD;
            case TOO_LONG -> AuthResult.LONG_PASSWORD;
            case OK -> AuthResult.OK;
            default -> AuthResult.WEAK_PASSWORD;
        };
    }

    public synchronized String setupTotp(UUID uuid) {
        return secondFactor.setupTotp(uuid);
    }

    public synchronized boolean confirmTotp(UUID uuid, String code) {
        return secondFactor.confirmTotp(uuid, code);
    }

    /** Turns TOTP off after checking the current password. */
    public synchronized AuthResult disableTotp(UUID uuid, String ip, String password) {
        return secondFactor.disableTotp(uuid, ip, password);
    }

    public synchronized boolean requiresTotp(UUID uuid) {
        return secondFactor.requiresTotp(uuid);
    }

    public synchronized boolean requiresPin(UUID uuid) {
        return secondFactor.requiresPin(uuid);
    }

    /** Sets the PIN: digits only, length from the config. */
    public synchronized AuthResult setPin(UUID uuid, String pin) {
        return secondFactor.setPin(uuid, pin);
    }

    public synchronized boolean verifyPin(UUID uuid, String pin) {
        return secondFactor.verifyPin(uuid, pin);
    }

    /** Removes the PIN after checking the current password. */
    public synchronized AuthResult resetPin(UUID uuid, String ip, String password) {
        return secondFactor.resetPin(uuid, ip, password);
    }

    public synchronized void setRemember(UUID uuid, boolean remember) {
        Map<String, Object> data = users.get(uuid.toString());
        if (data != null) {
            data.put("remember", remember);
            persist();
        }
    }

    public synchronized boolean isRemembered(UUID uuid) {
        Map<String, Object> data = users.get(uuid.toString());
        return data != null && Boolean.TRUE.equals(data.get("remember"));
    }

    public synchronized void setPremium(UUID uuid) {
        setMode(uuid, "premium", null);
    }

    public synchronized void setPremium(UUID uuid, String actor) {
        setMode(uuid, "premium", actor);
    }

    public synchronized void setPasswordOnly(UUID uuid) {
        setMode(uuid, "password", null);
    }

    public synchronized void setPasswordOnly(UUID uuid, String actor) {
        setMode(uuid, "password", actor);
    }

    public synchronized void setAutoDetect(UUID uuid) {
        setMode(uuid, "auto", null);
    }

    public synchronized void setAutoDetect(UUID uuid, String actor) {
        setMode(uuid, "auto", actor);
    }

    private void setMode(UUID uuid, String mode, String actor) {
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            return;
        }
        String oldMode = data.get("mode") instanceof String value ? value : "auto";
        data.put("mode", mode);
        persist();
        if (actor != null && !actor.isBlank()) {
            addLog(uuid, "actor:" + actor, "mode_change old=" + oldMode + " new=" + mode);
        }
    }

    @SuppressWarnings("unchecked")
    public synchronized List<String> getLogs(UUID uuid) {
        Map<String, Object> data = users.get(uuid.toString());
        if (data != null && data.get("logs") instanceof List) {
            return (List<String>) data.get("logs");
        }
        return new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    public synchronized void addLog(UUID uuid, String ip, String action) {
        Map<String, Object> data = users.get(uuid.toString());
        if (data != null) {
            List<String> logs;
            if (data.get("logs") instanceof List) {
                logs = new ArrayList<>((List<String>) data.get("logs"));
            } else {
                logs = new ArrayList<>();
            }
            logs.add(Instant.now().toString() + " | " + ip + " | " + action);
            if (logs.size() > 50) logs.remove(0);
            data.put("logs", logs);
            persist();
        }
    }

    public synchronized int purgeInactive(long daysOld) {
        int purged = AuthRetention.purgeInactive(users, now() - (daysOld * 86400));
        if (purged > 0) {
            persist();
        }
        return purged;
    }

    public synchronized boolean forceLogin(UUID uuid, String ip) {
        if (hasAccount(uuid)) {
            authenticate(uuid, ip);
            return true;
        }
        return false;
    }

    public static UUID offlineUuid(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static boolean looksPremium(UUID uuid, String name) {
        return name != null && !uuid.equals(offlineUuid(name));
    }

    public synchronized String accountMode(UUID uuid) {
        Map<String, Object> data = users.get(uuid.toString());
        if (data != null && data.get("mode") instanceof String mode) {
            return mode;
        }
        return "auto";
    }

    public synchronized boolean autoLoginBedrock(UUID correctUuid, UUID connectionUuid, String ip) {
        return autoLoginBedrockAccount(correctUuid, connectionUuid, ip, true).authenticated();
    }

    public synchronized AutoLoginOutcome autoLoginBedrockAccount(UUID correctUuid, UUID connectionUuid, String ip, boolean allowAutoRegister) {
        if (correctUuid == null) {
            return AutoLoginOutcome.FAILED;
        }
        Map<String, Object> data = users.get(correctUuid.toString());
        boolean created = false;
        if (data == null) {
            if (!allowAutoRegister) {
                return AutoLoginOutcome.FAILED;
            }
            data = new HashMap<>();
            data.put("hash", BCrypt.withDefaults().hashToString(10, UUID.randomUUID().toString().toCharArray()));
            data.put("password_configured", false);
            data.put("ip", ip);
            data.put("mode", "bedrock");
            data.put("seen", now());
            users.put(correctUuid.toString(), data);
            created = true;
        } else {
            data.put("seen", now());
            data.put("ip", ip);
        }
        persist();
        authenticate(correctUuid, ip);
        if (connectionUuid != null && !connectionUuid.equals(correctUuid)) {
            authenticate(connectionUuid, ip);
        }
        security.reset(correctUuid, ip);
        addLog(correctUuid, ip, created ? "autoregister_bedrock" : "autologin_bedrock");
        return created ? AutoLoginOutcome.AUTO_CREATED : AutoLoginOutcome.AUTHENTICATED;
    }

    public synchronized boolean autoLoginIfPremium(UUID uuid, String name, String ip) {
        return autoLoginIfPremium(uuid, name, ip,
                premiumVerifier.verify(uuid, name, false).status() == PremiumVerifier.Status.VERIFIED);
    }

    public synchronized boolean autoLoginIfPremium(UUID uuid, String name, String ip, boolean isVerifiedOnline) {
        return autoLoginPremiumAccount(uuid, name, ip, isVerifiedOnline, false).authenticated();
    }

    public synchronized AutoLoginOutcome autoLoginPremiumAccount(UUID uuid, String name, String ip,
                                                                 boolean isVerifiedOnline, boolean allowAutoRegister) {
        if (!isVerifiedOnline) {
            return AutoLoginOutcome.FAILED;
        }
        Map<String, Object> data = users.get(uuid.toString());
        if (data == null) {
            if (!allowAutoRegister) {
                return AutoLoginOutcome.FAILED;
            }
            data = new HashMap<>();
            data.put("hash", BCrypt.withDefaults().hashToString(10, UUID.randomUUID().toString().toCharArray()));
            data.put("password_configured", false);
            data.put("ip", ip);
            data.put("mode", "premium");
            data.put("seen", now());
            users.put(uuid.toString(), data);
            persist();
            authenticate(uuid, ip);
            security.reset(uuid, ip);
            addLog(uuid, ip, "autoregister_premium");
            return AutoLoginOutcome.AUTO_CREATED;
        }
        if (isAuthed(uuid, ip)) {
            return AutoLoginOutcome.AUTHENTICATED;
        }
        String mode = accountMode(uuid);
        if ("password".equals(mode)) {
            return AutoLoginOutcome.FAILED;
        }
        data.put("seen", now());
        data.put("ip", ip);
        if (!"premium".equals(data.get("mode"))) {
            data.put("mode", "premium");
        }
        persist();
        authenticate(uuid, ip);
        security.reset(uuid, ip);
        addLog(uuid, ip, "autologin_premium");
        return AutoLoginOutcome.AUTHENTICATED;
    }

    /** Signed in, or remembered from the same address within the session time. */
    public synchronized boolean isAuthed(UUID uuid, String ip) {
        if (isRemembered(uuid)) {
            Map<String, Object> data = users.get(uuid.toString());
            if (ip.equals(data.get("ip")) && data.get("seen") instanceof Number seen
                    && seen.longValue() + sessionSeconds > now()) {
                return true;
            }
        }
        return hasSession(uuid, ip);
    }

    /** A live sign-in only: "remember me" does not count (used for staff). */
    public synchronized boolean hasSession(UUID uuid, String ip) {
        Long expiry = sessions.get(uuid);
        return expiry != null && expiry > now() && ip.equals(lastIp.get(uuid));
    }

    private void authenticate(UUID uuid, String ip) {
        sessions.put(uuid, now() + sessionSeconds);
        lastIp.put(uuid, ip);
    }

    private int countAccounts(String ip) {
        int count = 0;
        for (Map<String, Object> data : users.values()) {
            if (ip.equals(data.get("ip"))) {
                count++;
            }
        }
        return count;
    }

    void persist() {
        store.save(Map.of("users", new HashMap<>(users)));
    }

    long totpStep(String secret, String code) {
        return TotpCodec.step(secret, code, now());
    }

    private static long lastTotpStep(Map<String, Object> data) {
        return data.get("totp_last") instanceof Number n ? n.longValue() : -1L;
    }

    /** Every IP address stored for these accounts, from the account and its history. */
    public synchronized Set<String> knownIps(Set<UUID> ids) {
        return AuthRetention.knownIps(users, ids);
    }

    /** Removes the accounts and the person's name from the history of other accounts. */
    public synchronized void forget(Set<UUID> ids, Set<String> names) {
        boolean changed = false;
        for (UUID id : ids) {
            changed |= users.remove(id.toString()) != null;
            logout(id);
        }
        changed |= AuthRetention.eraseActorNames(users, names);
        if (changed) {
            persist();
        }
    }

    /** Removes login-history lines older than the cutoff (epoch seconds); returns how many were removed. */
    public synchronized int purgeLoginHistory(long cutoff) {
        int removed = AuthRetention.purgeLoginHistory(users, cutoff);
        if (removed > 0) {
            persist();
        }
        return removed;
    }

    /** Removes IP addresses older than the cutoff (epoch seconds); returns how many were removed. */
    public synchronized int purgeIps(long cutoff) {
        int removed = AuthRetention.purgeIps(users, cutoff);
        if (removed > 0) {
            persist();
        }
        return removed;
    }
}
