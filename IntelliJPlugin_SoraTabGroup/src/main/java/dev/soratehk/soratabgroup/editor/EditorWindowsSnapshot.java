// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup.editor;

// The counts travel alongside Content so a caller can summarize without parsing it back.
public record EditorWindowsSnapshot(String Content, int WindowCount, int TabCount, int FrameCount) {
}
