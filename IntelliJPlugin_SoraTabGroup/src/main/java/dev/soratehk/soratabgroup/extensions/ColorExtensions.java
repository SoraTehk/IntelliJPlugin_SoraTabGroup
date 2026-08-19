// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup.extensions;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.Locale;

public final class ColorExtensions {

    private ColorExtensions() {
    }

    // Locale.ROOT: a locale with non-ASCII digits would render unusable hex.
    @Contract("null -> null; !null -> !null")
    public static @Nullable String FormatHex(@Nullable Color color) {
        return color == null ? null : String.format(Locale.ROOT, "#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }
}
