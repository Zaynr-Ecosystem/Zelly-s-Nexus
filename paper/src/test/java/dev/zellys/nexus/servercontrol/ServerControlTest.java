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
package dev.zellys.nexus.servercontrol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServerControlTest {
    private ServerControlService service;

    @BeforeEach
    void setUp() {
        service = new ServerControlService(null);
    }

    @Test
    void testInitialStateIsIdle() {
        assertEquals(ServerControlService.State.IDLE, service.state());
        assertFalse(service.isCountdownActive());
        assertEquals(0, service.remainingSeconds());
        assertEquals(30, service.defaultDelaySeconds());
        assertEquals("", service.reason());
    }

    @Test
    void testStartCountdownRestart() {
        boolean started = service.startCountdown(true, 45, "Maintenance restart", null);
        assertTrue(started);
        assertTrue(service.isCountdownActive());
        assertEquals(ServerControlService.State.COUNTDOWN_RESTART, service.state());
        assertEquals(45, service.remainingSeconds());
        assertEquals("Maintenance restart", service.reason());
    }

    @Test
    void testStartCountdownStopWithDefaultDelay() {
        boolean started = service.startCountdown(false, 0, "", null);
        assertTrue(started);
        assertTrue(service.isCountdownActive());
        assertEquals(ServerControlService.State.COUNTDOWN_STOP, service.state());
        assertEquals(30, service.remainingSeconds());
        assertEquals("Scheduled maintenance", service.reason());
    }

    @Test
    void testCannotStartWhenAlreadyActive() {
        service.startCountdown(true, 60, "Restart", null);
        boolean second = service.startCountdown(false, 30, "Stop", null);
        assertFalse(second);
        assertEquals(ServerControlService.State.COUNTDOWN_RESTART, service.state());
    }

    @Test
    void testCancelCountdown() {
        service.startCountdown(true, 60, "Restart", null);
        assertTrue(service.isCountdownActive());

        boolean cancelled = service.cancelCountdown();
        assertTrue(cancelled);
        assertFalse(service.isCountdownActive());
        assertEquals(ServerControlService.State.IDLE, service.state());
        assertEquals(0, service.remainingSeconds());

        assertFalse(service.cancelCountdown());
    }

    @Test
    void testDetectRestartScriptWithoutBukkit() {
        assertNull(service.detectRestartScript());
    }
}
