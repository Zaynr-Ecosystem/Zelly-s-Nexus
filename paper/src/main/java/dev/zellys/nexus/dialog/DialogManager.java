/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

public final class DialogManager {
    private boolean useDialogs = true;

    public boolean useDialogs() {
        return useDialogs;
    }

    public void useDialogs(boolean useDialogs) {
        this.useDialogs = useDialogs;
    }
}
