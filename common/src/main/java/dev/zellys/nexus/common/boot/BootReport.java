/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.common.boot;

import java.util.List;

public final class BootReport {
    public enum State { LOADED, DISABLED, FAILED }

    public enum EcosystemState { LOADED, DISABLED, MISSING }

    public record Integration(String name, boolean found) {
    }

    public record EcosystemPlugin(String name, String version, EcosystemState state) {
    }

    public record Module(String name, State state, long millis) {
        public Module(String name, boolean enabled, long millis) {
            this(name, enabled ? State.LOADED : State.DISABLED, millis);
        }

        public boolean enabled() {
            return state == State.LOADED;
        }
    }

    private final String version;
    private final List<Integration> integrations;
    private final List<Module> modules;

    public BootReport(String version, List<Integration> integrations, List<Module> modules) {
        this.version = version;
        this.integrations = integrations == null ? List.of() : List.copyOf(integrations);
        this.modules = modules == null ? List.of() : List.copyOf(modules);
    }

    public String version() {
        return version;
    }

    public List<Integration> integrations() {
        return integrations;
    }

    public List<Module> modules() {
        return modules;
    }
}
