// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup.extensions;

import com.intellij.openapi.diagnostic.ControlFlowException;
import com.intellij.ui.tabs.JBTabs;
import org.jetbrains.annotations.Nullable;

import javax.swing.SwingUtilities;
import java.awt.Window;

public final class JBTabsExtensions {

    private JBTabsExtensions() {
    }

    // As in EditorWindowExtensions: the Swing hierarchy is not a stable contract, and
    // ControlFlowException must not be absorbed.
    public static @Nullable Window GetFrame(@Nullable JBTabs tabs) {
        if (tabs == null) {
            return null;
        }
        try {
            return SwingUtilities.getWindowAncestor(tabs.getComponent());
        } catch (Exception exception) {
            if (exception instanceof ControlFlowException) {
                throw exception;
            }
            return null;
        }
    }
}
