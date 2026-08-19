// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup.action;

import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import dev.soratehk.soratabgroup.SoraTabGroupBundle;
import dev.soratehk.soratabgroup.editor.EditorWindowsSnapshot;
import dev.soratehk.soratabgroup.extensions.ProjectExtensions;
import lombok.experimental.ExtensionMethod;
import org.jetbrains.annotations.NotNull;

// A development aid: window and frame identity, tab order, pinned and selected state are
// otherwise only observable by eye. DumbAware because the snapshot reads UI state only.
@ExtensionMethod(ProjectExtensions.class)
public class DebugEditorTabsAction extends DumbAwareAction {

    private static final String kNotificationGroup = "Sora Tab Group";
    private static final String kNotificationTitleKey = "notification.debugEditorTabs.title";
    private static final String kNotificationContentKey = "notification.debugEditorTabs.content";

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        if (project == null) {
            return;
        }

        EditorWindowsSnapshot snapshot = project.SnapshotEditorWindows();
        CopyPasteManager.copyTextToClipboard(snapshot.Content());

        String title = SoraTabGroupBundle.GetMessage(kNotificationTitleKey);
        String content = SoraTabGroupBundle.GetMessage(kNotificationContentKey, snapshot.WindowCount(), snapshot.TabCount(), snapshot.FrameCount());
        NotificationGroupManager.getInstance().getNotificationGroup(kNotificationGroup).createNotification(title, content, NotificationType.INFORMATION).notify(project);
    }

    @Override
    public void update(@NotNull AnActionEvent event) {
        event.getPresentation().setEnabledAndVisible(event.getProject() != null);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }
}
