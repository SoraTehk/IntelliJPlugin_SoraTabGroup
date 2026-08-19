// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup.extensions;

import com.intellij.openapi.diagnostic.ControlFlowException;
import com.intellij.openapi.fileEditor.impl.EditorWindow;
import com.intellij.ui.tabs.JBTabs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class EditorWindowExtensions {

    private EditorWindowExtensions() {
    }

    // The Swing hierarchy behind EditorWindow is not a stable contract, hence the broad
    // catch. ProcessCanceledException implements ControlFlowException, so absorbing it
    // would defeat platform cancellation.
    public static @Nullable JBTabs GetTabs(@NotNull EditorWindow window) {
        try {
            var tabbedPane = window.getTabbedPane();
            return tabbedPane == null ? null : tabbedPane.getTabs();
        } catch (Exception exception) {
            if (exception instanceof ControlFlowException) {
                throw exception;
            }
            return null;
        }
    }
}
