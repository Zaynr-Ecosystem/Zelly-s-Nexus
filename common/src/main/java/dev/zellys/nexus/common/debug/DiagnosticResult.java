/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.common.debug;

public record DiagnosticResult(String group, String name, boolean passed, String detail) {
    public static DiagnosticResult pass(String group, String name) {
        return new DiagnosticResult(group, name, true, "");
    }
    public static DiagnosticResult fail(String group, String name, String detail) {
        return new DiagnosticResult(group, name, false, detail);
    }
}
