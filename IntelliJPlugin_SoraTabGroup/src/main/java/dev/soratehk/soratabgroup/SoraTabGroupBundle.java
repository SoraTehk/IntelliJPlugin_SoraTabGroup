// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup;

import com.intellij.DynamicBundle;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.PropertyKey;

public final class SoraTabGroupBundle {

    private static final String kBundle = "messages.SoraTabGroupBundle";
    private static final DynamicBundle kInstance = new DynamicBundle(SoraTabGroupBundle.class, kBundle);

    private SoraTabGroupBundle() {
    }

    public static @Nls @NotNull String GetMessage(@PropertyKey(resourceBundle = kBundle) @NotNull String key, Object @NotNull ... params) {
        return kInstance.getMessage(key, params);
    }
}
