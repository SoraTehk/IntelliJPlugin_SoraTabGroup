// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup.extensions;

import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.application.ApplicationNamesInfo;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx;
import com.intellij.openapi.fileEditor.impl.EditorWindow;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.tabs.JBTabs;
import com.intellij.ui.tabs.TabInfo;
import dev.soratehk.soratabgroup.editor.EditorWindowsSnapshot;
import dev.soratehk.soratabgroup.util.JsonData;
import lombok.experimental.ExtensionMethod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Frame;
import java.awt.Rectangle;
import java.awt.Window;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Lombok rewrites calls like tabs.GetFrame() to JBTabsExtensions.GetFrame(tabs), so a null
// receiver is passed as an argument rather than dereferenced and cannot throw.
@ExtensionMethod({EditorWindowExtensions.class, JBTabsExtensions.class, ColorExtensions.class})
public final class ProjectExtensions {

    private ProjectExtensions() {
    }

    public static @NotNull EditorWindowsSnapshot SnapshotEditorWindows(@NotNull Project project) {
        FileEditorManagerEx manager = FileEditorManagerEx.getInstanceEx(project);
        EditorWindow[] windows = manager.getWindows();
        EditorWindow currentWindow = manager.getCurrentWindow();

        List<JsonData> windowModels = new ArrayList<>();
        List<Integer> frameIds = new ArrayList<>();
        int tabCount = 0;

        for (int windowIndex = 0; windowIndex < windows.length; windowIndex++) {
            EditorWindow window = windows[windowIndex];
            JBTabs tabs = window.GetTabs();
            List<TabInfo> tabInfos = tabs == null ? List.of() : tabs.getTabs();
            List<VirtualFile> files = window.getFileList();
            TabInfo selected = tabs == null ? null : tabs.getSelectedInfo();

            List<JsonData> tabModels = new ArrayList<>();
            for (int tabIndex = 0; tabIndex < tabInfos.size(); tabIndex++) {
                TabInfo tabInfo = tabInfos.get(tabIndex);
                // EditorWindow.fileList derives from the same tab list, so the indices correspond.
                VirtualFile file = tabIndex < files.size() ? files.get(tabIndex) : null;
                tabModels.add(DescribeTab(tabIndex, tabInfo, file, tabInfo == selected));
            }
            tabCount += tabModels.size();

            Window frame = tabs.GetFrame();
            if (frame != null) {
                Integer frameId = System.identityHashCode(frame);
                if (!frameIds.contains(frameId)) {
                    frameIds.add(frameId);
                }
            }

            windowModels.add(JsonData.Create().Put("index", windowIndex).Put("id", System.identityHashCode(window)).Put("current", window == currentWindow).Put("frame", DescribeFrame(frame)).Put("tabCount", tabModels.size()).Put("tabs", tabModels));
        }

        JsonData summary = JsonData.Create().Put("frameCount", frameIds.size()).Put("windowCount", windows.length).Put("tabCount", tabCount).Put("splitOrUndocked", manager.hasSplitOrUndockedWindows());
        JsonData snapshot = JsonData.Create().Put("generatedAt", Instant.now().toString()).Put("ide", DescribeIde()).Put("project", project.getName()).Put("summary", summary).Put("windows", windowModels);

        return new EditorWindowsSnapshot(snapshot.Serialize(), windows.length, tabCount, frameIds.size());
    }

    private static @NotNull JsonData DescribeTab(int index, @NotNull TabInfo tabInfo, @Nullable VirtualFile file, boolean selected) {
        return JsonData.Create().Put("index", index).Put("label", tabInfo.getText()).Put("selected", selected).Put("pinned", tabInfo.isPinned()).Put("tabColor", tabInfo.getTabColor().FormatHex()).Put("file", file == null ? null : DescribeFile(file));
    }

    private static @NotNull JsonData DescribeFile(@NotNull VirtualFile file) {
        return JsonData.Create().Put("name", file.getName()).Put("path", file.getPath()).Put("extension", file.getExtension()).Put("fileType", file.getFileType().getName()).Put("valid", file.isValid()).Put("writable", file.isWritable()).Put("modified", FileDocumentManager.getInstance().isFileModified(file)).Put("length", file.getLength());
    }

    private static @NotNull JsonData DescribeFrame(@Nullable Window frame) {
        if (frame == null) {
            return JsonData.Create().Put("id", null).Put("title", null).Put("bounds", null);
        }

        Rectangle bounds = frame.getBounds();
        JsonData boundsModel = JsonData.Create().Put("x", bounds.x).Put("y", bounds.y).Put("width", bounds.width).Put("height", bounds.height);
        return JsonData.Create().Put("id", System.identityHashCode(frame)).Put("title", frame instanceof Frame window ? window.getTitle() : null).Put("bounds", boundsModel);
    }

    private static @NotNull JsonData DescribeIde() {
        ApplicationInfo info = ApplicationInfo.getInstance();
        return JsonData.Create().Put("product", ApplicationNamesInfo.getInstance().getFullProductName()).Put("version", info.getFullVersion()).Put("build", info.getBuild().asString());
    }
}
