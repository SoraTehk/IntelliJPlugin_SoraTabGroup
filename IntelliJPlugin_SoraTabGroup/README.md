# Sora Tab Group

<!-- Plugin description -->
Sort editor tabs into named groups using configurable rules.
<!-- Plugin description end -->

Works in all IntelliJ-based IDEs. **Status: early scaffold** — the only shipped action is a
diagnostic; grouping is not implemented yet.

## Features

- **Debug Editor Tabs** — right-click an editor tab to copy a JSON snapshot of every editor
  window and its tabs to the clipboard.

## Prerequisites

| Item             | Value                                |
|------------------|--------------------------------------|
| Develop in       | IntelliJ IDEA 2026.2+                |
| Compile against  | IntelliJ IDEA 2026.2.1 — IU-262.9437 |
| Ships to         | any 262 IDE, Rider included          |
| JDK (to build)   | 25 or newer                          |
| Emitted bytecode | Java 25                              |
| Gradle           | via the wrapper                      |

Development happens in IntelliJ IDEA because Rider bundles no Java, Gradle or DevKit
plugin — it cannot import this project or host platform tests. The plugin depends only on
`com.intellij.modules.platform`, so it still ships to Rider; `verifyPlugin` is what proves
that (see [Verifying](#verifying)).

A JVM cannot load bytecode newer than itself, so the target IDE's JVM caps what the plugin
may ship. `platformVersion`, `pluginSinceBuild` and `javaTargetVersion` in
[gradle.properties](gradle.properties) must always move together:

| IntelliJ Platform | Java |
|-------------------|------|
| 2026.2            | 25   |
| 2026.1 – 2024.2   | 21   |
| 2024.1 – 2023.3   | 17   |

Any JDK at or above the target level can build; the build cross-compiles via `--release`.
`pluginSinceBuild` must never be lower than the platform compiled against, or the plugin
hits `NoSuchMethodError` on IDEs it claims to support. `verifyPluginProjectConfiguration`
catches both mismatches.

## Building

```bash
./gradlew buildPlugin   # -> build/distributions/
./gradlew test          # headless unit tests, ~1s
./gradlew runIde        # sandboxed IDE with the plugin loaded
```

Dependency versions live in [gradle/libs.versions.toml](gradle/libs.versions.toml); the
build and configuration caches are both on, so a no-op `buildPlugin` skips configuration
entirely.

Point the build at the IDEA you already have rather than downloading a second copy. The
path is machine-specific, so it goes in `~/.gradle/gradle.properties`, never the committed
one:

```properties
# forward slashes: \ escapes
platformLocalPath = C:/Users/<you>/AppData/Local/Programs/IntelliJ IDEA
riderLocalPath    = C:/Software/JetBrains/Tools/Rider
```

Unset, the SDK is downloaded instead per `platformType` / `platformVersion` (~1.2 GB,
cached in `~/.gradle`) — the fallback for a fresh machine or CI.

`riderLocalPath` is the IDE the plugin ships to but is never compiled against; it enables
`runRider`, `testRider` and Rider verification. Both paths are checked against the
`productCode` in `product-info.json`, so a path pointing at the wrong product stops the
build instead of silently retargeting it.

## Verifying

```bash
./gradlew verifyPlugin
```

IDEA runs ahead of Rider inside the same branch — 262.9437 against 262.8665 — so an API can
exist in the compile target and be missing from the IDE the plugin actually ships to. Only
the Plugin Verifier catches that. It checks every IDE configured in
`~/.gradle/gradle.properties`, roughly 5 minutes for both, and must pass before a release.

## Testing

Development happens in IDEA, but the plugin is used in Rider, so every automatable layer
runs against both:

| Layer                | Command               | IDEA | Rider  |
|----------------------|-----------------------|------|--------|
| Unit tests           | `test` · `testRider`  | ✅   | ✅     |
| Binary compatibility | `verifyPlugin`        | ✅   | ✅     |
| Sandbox launch       | `runIde` · `runRider` | ✅   | ✅     |
| Swing behaviour      | by hand               | —    | manual |

There are **no tests yet**, so `test` and `testRider` report `NO-SOURCE`. The harness is
wired and waiting: JUnit 6 (Jupiter) via `tasks.withType<Test>`, so a new test task
inherits the JUnit platform automatically, and `testRider` resolves the same suite against
Rider's own jars — where an API missing from Rider becomes a test failure rather than a
runtime surprise.

Only IntelliJ-free code is reachable headlessly. Anything touching a `Project` or Swing
needs a running IDE.

Ready-made run configurations live in [.run/](.run): `Tests` and `Tests (Rider)` run
headless in the development IDE, `Sandbox IDEA` and `Sandbox Rider` launch a second IDE
with the plugin installed. Individual tests also run from the editor gutter.

Platform tests are not wired up. They can only ever run on IDEA — Rider cannot host one,
because its solution host fails to initialise outside a real IDE. They would cover
services, matching rules and settings persistence.

Nothing automated covers Swing. Frame identity, bounds, detached windows and splits are
verified by hand in Rider, since that is where the plugin is used.

## Goals

This plugin expands on two existing ones, vendored as submodules (see [Reference](#reference)).
Neither copes with multiple editor windows, which is why a third exists.

**Implementation baseline.** Target the 2026.2 API on JDK 25 throughout: `@Service` and
`PersistentStateComponent` rather than `ServiceManager` or the removed `*Component`
interfaces, `ActionUpdateThread` on every action, records and pattern matching where the
model allows, and platform settings rather than editing the user's config files. Prior-art
code targets 2023.1 and is consulted for behaviour only, so every feature is written fresh
against the current API.

Three rules apply to every file: user-visible strings go in
`messages/SoraTabGroupBundle.properties` and are read through `SoraTabGroupBundle`, never
inlined; `catch (Exception)` must rethrow `ControlFlowException` (constraint 10); and an
action that only reads editor UI state extends `DumbAwareAction` so indexing does not
disable it.

**Naming** deviates from Java house style on purpose, to stay consistent with the author's
other languages:

| Element                  | Form        | Example        |
|--------------------------|-------------|----------------|
| Package                  | lowercase   | `soratabgroup` |
| Class, record            | PascalCase  | `JsonData`     |
| Function                 | PascalCase  | `FormatHex`    |
| Constant                 | kPascalCase | `kGson`        |
| Member, record component | PascalCase  | `TabCount`     |
| Local, parameter         | camelCase   | `tabIndex`     |

A record component is one identifier serving as both the canonical constructor's parameter
and its accessor — JEP 395 names accessors after the component, deliberately rejecting
JavaBeans `getX()`. Callers only ever see the accessor, so the function rule wins and
components are PascalCase, which makes a record's constructor parameters the one place a
parameter is not camelCase:

| Exception                                              | Why                                                    |
|--------------------------------------------------------|--------------------------------------------------------|
| A record's constructor parameters                      | the identifier is also the accessor, which callers see |
| `actionPerformed` · `update` · `getActionUpdateThread` | platform API contract                                  |

**Plan** — `Rewrite` reimplements behaviour that prior art already has; `New` has no prior
art at all. No code is copied: the submodules are read for *what* a feature does, never for
how it is written.

| Capability                         | TabOrder      | CustomizableTabs | Plan    |
|------------------------------------|---------------|------------------|---------|
| Path matching                      | ✅ regex/glob | —                | Rewrite |
| Order tabs by group                | ✅            | —                | Rewrite |
| Per-project settings               | ✅            | ❌ global        | Rewrite |
| Group model and rules              | ✅            | —                | Rewrite |
| In-place reorder, no flicker       | ✅ reflective | —                | Rewrite |
| Auto-place newly opened tab        | ✅            | —                | Rewrite |
| Presets, import / export           | ✅            | —                | Rewrite |
| Settings UI                        | ✅            | ✅               | Rewrite |
| Label truncation, uniform width    | —             | ✅ via ASM       | New     |
| Filename-only tooltip              | —             | ✅ via ASM       | New     |
| Correct across detached windows    | ❌ suppressed | ❌ corrupts      | New     |
| Cross-window drag re-placement     | ❌            | ❌               | New     |
| Companion-file linking             | —             | —                | New     |
| Coexist with *Sort Alphabetically* | ❌ silent     | —                | New     |
| Automated tests                    | ❌ none       | ❌ none          | New     |

Even the closest matches are reimplemented. `TabGroupMatcher` and `TabSorter` are useful for
establishing *what* the matching and ordering rules should do, but are written fresh here.
The reorder engine and open-listener would need reworking regardless: their state is
`static` and their drag detection is broken (constraints 2–3). Truncation and tooltips are
**New** rather than rejected — the original patched `TabInfo.setText` bytecode, but the same
result comes from setting `TabInfo` text from a listener, with no ASM and no bundled agent.

### Optional — deferred

Appearance features worth having eventually, none blocking:

| Capability                          | CustomizableTabs  | Plan    |
|-------------------------------------|-------------------|---------|
| Tab colours (bg, text, alternating) | ✅ but buggy      | Rewrite |
| Tab font, bold selected             | ✅                | Rewrite |
| Vertical borders                    | ✅ via properties | New     |

Colours and fonts map onto `TabInfo.setTabColor` and a `JBTabs` `UiDecorator`. Vertical
borders are **New** because the original rewrote the user's `idea.properties`, which this
plugin will not do — a supported settings route has to be found first.

### Tab Links (deferred)

Opening a file also opens its counterpart in a chosen window — `Foo.cpp` brings up `Foo.h`,
like Obsidian page links. Captured, not implemented.

Resolution is **entirely ours**. Rider's `SwitchHeaderSource` cannot be reused: it navigates
rather than resolving, and its logic is sealed inside a closed-source action with no
`gotoRelatedProvider` to query (constraint 8). So counterparts are matched by our own rules.

A rule answers three independent questions; keeping them separate is what stops the feature
collapsing into special cases:

| Axis      | Question                        | Options                                                |
|-----------|---------------------------------|--------------------------------------------------------|
| Companion | which file(s) does this link to | extension sets (`.cpp`/`.h`); regex capture + template |
| Target    | which window does it open in    | `same` · `opposite` · `named:<role>` · `new-split`     |
| Trigger   | what fires it                   | manual action · on file open · on tab selection        |

Constraints: link-induced opens must be distinguishable from user opens; window targeting
needs stable window identity (constraint 2); focus must not move; and cycles such as
`.cpp` → `.h` → `.cpp` need a visited set.

Undecided: `opposite` is ambiguous beyond two windows; window roles are workspace state and
must not leak into shared project config; and when a link and a group rule disagree on
placement, one must win by decision rather than accident.

Staging — stage 1 needs almost none of the machinery stages 3–4 do:

1. Extension pairs (`.cpp` ↔ `.h`/`.hpp`), same directory, manual action.
2. Directory swap (`src/` ↔ `include/`) and configurable regex rules.
3. Window targeting — not before window identity is solved for grouping.
4. Automatic triggering — every constraint above must hold first.

## Reference

### Source layout

| Package      | Holds                                             |
|--------------|---------------------------------------------------|
| `action`     | action registrations only, no logic               |
| `editor`     | editor window models                              |
| `extensions` | `<Type>Extensions` — static helpers over one type |
| `util`       | IntelliJ-free helpers                             |
| root         | `SoraTabGroupBundle` — user-visible strings       |

An extension class is named for the type it extends and holds nothing else, so
`GetFrame(JBTabs)` belongs to `JBTabsExtensions`, not to `EditorWindowExtensions`.
JSON is built with `JsonData`, a single record wrapping an insertion-ordered map, so every
object in the dump uses one type rather than a type per shape. Keys are therefore plain
strings and not checked by the compiler. A Gson type adapter unwraps nested `JsonData`,
which would otherwise serialize as its one component, and `serializeNulls` keeps absent
values as explicit nulls rather than dropping the keys.

Java has no extension methods of its own, so helpers over a platform type are collected in
a `<Type>Extensions` class of `static` methods. Lombok's `@ExtensionMethod` then allows
call sites to read `window.GetTabs()` instead of `EditorWindowExtensions.GetTabs(window)`.

It compiles to `invokestatic` — the receiver becomes the first argument, so a null receiver
is passed rather than dereferenced and cannot throw. `tabInfo.getTabColor().ToHex()` is
therefore safe even when the colour is null, which is worth knowing before it looks like a
bug. The annotation is source-retention and Lombok is `compileOnly`, so neither appears in
the built artifact.

The plugin ships **no third-party dependencies**. JSON is produced by the Gson the platform
already bundles (`lib/intellij.libraries.gson.jar`, present in both IDEA and Rider) rather
than by a hand-written serializer, so escaping and formatting are not maintained here.
Bundled libraries are not a documented API contract, which is why `verifyPlugin` runs
against both IDEs.

Lombok is `compileOnly` plus `annotationProcessor`, so it never reaches `runtimeClasspath`
and contributes nothing to the jar. Development-time tooling may be added freely on those
configurations; anything on `implementation` would ship, and should not be.

### Prior art

Read for behaviour — what each feature does and how it presents to the user — never for
code. The maps below locate that behaviour; nothing is copied from it.

| Plugin                                                                  | Ver.  | Last commit | State                        |
|-------------------------------------------------------------------------|-------|-------------|------------------------------|
| [TabOrder](https://github.com/diakovidis/intellij-tab-groups-java)      | 2.0.0 | 2026-06-11  | current; APIs still valid    |
| [CustomizableTabs](https://github.com/tktonjy/customizable_editor_tabs) | 1.11  | 2021-11-05  | abandoned; core APIs removed |

**TabOrder** — root `com/diakovidis/tabgroups/`. Ordering only; no colours or labels.

| Feature                  | Where                             | Notes                                  |
|--------------------------|-----------------------------------|----------------------------------------|
| Group model              | `model/TabGroup`                  | name, order, regex, enabled            |
| Path matching            | `service/TabGroupMatcher`         | regex `find()`, falls back to glob     |
| Pure ordering            | `service/TabSorter`               | group order, then filename             |
| Reorder engine           | `service/TabReorderExecutor`      | reflective `sortTabs()`, close/reopen  |
| Auto-place on open       | `listener/TabAutoSorterListener`  | **broken across windows**              |
| Manual action + shortcut | `action/ReorderTabsAction`        | tab popup, <kbd>Ctrl+Shift+Alt+O</kbd> |
| Per-project persistence  | `settings/TabGroupsSettings`      | `.idea/tabGroups.xml`                  |
| Settings UI              | `settings/TabGroupsSettingsPanel` | table + detail form                    |
| JSON import/export       | `settings/TabGroupsPorter`        | 8 presets in `resources/presets/`      |
| First-run balloon        | `notification/FirstRunNotifier`   | —                                      |

**CustomizableTabs** — root `tabs/`. Appearance only; no ordering. Its feature surface is
exactly the 20 fields of `settings/AppSettingsState`, an *application*-level service, so
settings are global rather than per project.

| Feature                       | Where                            | Modern status                   |
|-------------------------------|----------------------------------|---------------------------------|
| Truncation, ellipsis, tooltip | `asm/Main`, `asm/MethodReplacer` | **Dead** — patches bytecode     |
| Vertical borders              | `asm/Main`                       | **Dead** — edits user config    |
| Startup wiring                | `startupActivity/*`              | **Dead** — `*Component` removed |
| Tab background / alternating  | `selectedTab/editor/TabsPainter` | `TabInfo.setTabColor`           |
| Text colours, bold selected   | `.../TabChangedListener`         | see the defect below            |
| Font family / size / offset   | `.../TabChangedListener`         | `JBTabs` `UiDecorator`          |
| Settings UI + persistence     | `settings/AppSettings*`          | Rewrite — `ServiceManager` gone |

Two defects not to repeat: `TabChangedListener.getEditorIndex` returns the *last* index when
a file is absent from a window, so every window not holding the opened file recolours the
wrong tab and leaks listeners; and `EditorWindow.editors` / `findFileComposite` are now
`DeprecationLevel.ERROR`, so it cannot compile against a current platform at all.

### IntelliJ Platform constraints

Platform behaviour that dictates how this plugin must be built — window enumeration,
drag-event ambiguity, reflective reordering, and what the API does *not* expose — lives in
[PLATFORM.md](PLATFORM.md). Read it before touching tab ordering or window targeting.

## License

[GNU General Public License v3.0 or later](LICENSE) — Copyright (C) 2026 SoraTehk.

Derivatives must remain free: anyone distributing a modified version must publish their
source under the same terms and keep the copyright notice.

Every source file carries the SPDX short-form notice, and new files must carry it too:

```java
// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later
```

The full licence text lives in [LICENSE](LICENSE) rather than being repeated per file.

## Changelog

<!-- Keep a Changelog guide -> https://keepachangelog.com -->

### [Unreleased]

**Added**

- Initial project scaffold for IntelliJ Platform 262 (2026.2).
- `Debug Editor Tabs` action copying a JSON snapshot of all editor windows and tabs to the
  clipboard.
