# IntelliJ Platform constraints

Platform behaviour that dictates how tab grouping and linking must be built. Each entry is
a constraint on the implementation, not a description of a feature.

1. **Window enumeration is already handled.** `FileEditorManagerEx.windows` flattens
   `getAllSplitters()`, which walks `DockManager.containers`, so detached frames are
   included. Do not write custom window discovery.

2. **A cross-window drag is indistinguishable by file.** It fires `fileClosed(X)` →
   `fileOpened(X)`, exactly like a row-level drag. Compare source and target
   `EditorWindow` instead. `EditorWindow` has no persistable id — the hardest
   prerequisite, shared with Tab Links, so solve it once.

3. **Reentrance state must be per project.** A `static` flag is shared by every project in
   one IDE, so one project's reorder suppresses another's.

4. **The platform re-sorts on every read.** `getTabs()` and `getVisibleInfos()` re-run
   `sortTabsAlphabetically()` into the same list `sortTabs()` writes. Group order and
   *Sort Tabs Alphabetically* are mutually exclusive; ditto
   `editor.keep.pinned.tabs.on.left`.

5. **Reach `sortTabs` reflectively.** `JBTabsImpl.sortTabs(Comparator)` reorders in place
   without flicker but is internal API; reflection keeps the Plugin Verifier clean.

6. **Tab and file indices correspond.** `EditorWindow.fileList` derives from
   `tabbedPane.tabs.tabs`, and holds across splits and reordered pinned tabs.

7. **File type is unreliable.** Rider reports `.java` as `fileType=textmate`, having no
   Java plugin. Match rules on path and extension, never on file type.

8. **Header/source switching cannot be reused.** Rider registers action id
   `SwitchHeaderSource` (`com.jetbrains.rider.cpp.actions.CppSwitchHeaderSourceAction`, in
   `lib/intellij.rider.cpp.core.jar`, added to `GoToCodeGroup` after `GotoRelated`). It can
   be found via `ActionManager` and invoked, but it navigates — current window, focus moves
   — and registers no `gotoRelatedProvider`, so the resolved counterpart cannot be queried
   without performing the jump. The class is closed source and Rider-only. Tab Links
   therefore resolves counterparts with its own rules rather than delegating.

9. **Build numbers skew inside a branch.** IDEA 2026.2.1 is 262.9437 while Rider 2026.2 is
   262.8665, so an API can exist in the compile target and be absent from the IDE the
   plugin ships to. `sinceBuild` cannot express this — only `verifyPlugin` against the
   deployment IDE catches it.

10. **`catch (Exception)` swallows cancellation.**
    `ProcessCanceledException extends java.util.concurrent.CancellationException implements
    ControlFlowException`, so a broad catch silently defeats the platform's cancellation.
    Every such catch must rethrow when the exception is a `ControlFlowException`.
