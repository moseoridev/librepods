# Android development

Use this guide for local setup and builds. It describes the maintainer's environment; other machines can use their own SDK location.

## Toolchain and local storage

Use the checked-in Gradle wrapper. The rewrite daemon requests JDK25 (`/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home`); Android bytecode targets Java21. Consult these files for current requirements rather than copying their version values into this guide:

- [App build configuration](../android/app/build.gradle.kts): SDK, NDK, CMake, flavors, and signing configuration.
- [Version catalog](../android/gradle/libs.versions.toml): plugins and dependencies.
- [Gradle wrapper properties](../android/gradle/wrapper/gradle-wrapper.properties): Gradle distribution.

On the maintainer's Mac, the active SDK/NDK/CMake root is the internal `/Users/moseoridev/Library/Android/sdk`. Builds, the comparison fixture, ASC and retained reference evidence run from internal storage without TESSERACT. Gradle caches remain in `~/.gradle`.

Each worktree needs an ignored `android/local.properties` containing:

```properties
sdk.dir=/Users/moseoridev/Library/Android/sdk
```

Preserve other existing properties when setting this value. If necessary, set `JAVA_HOME` for the build command to the Homebrew JDK at `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`. Keep local configuration and signing credentials untracked. Installing a newer SDK does not require changing the project's selected versions.

## Build and verify

Choose tasks for the changed behavior; the commands below are options, not a checklist. To produce a FOSS debug APK, from the repository root:

```sh
cd android
./gradlew :app:assembleFossDebug --console=plain --no-daemon --max-workers=2 \
  '-Dorg.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8'
```

The worker and heap limits reduce pressure on the maintainer's laptop; adjust them to the machine when appropriate. The APK is written to `android/app/build/outputs/apk/foss/debug/app-foss-debug.apk`, relative to the repository root. Local debug builds do not need release signing credentials. Building does not install the APK on a device.

The maintainer's default local validation scope is **FOSS only**. Run Play build, compile, or test tasks only when the user explicitly requests them. Use explicit FOSS task names instead of all-flavor aggregate tasks such as `assemble` or `test`.

Choose the validation scope as follows:

| Change or unresolved risk | Useful local check |
| --- | --- |
| Documentation only | Review the diff and relevant references; no Gradle task. |
| A lifecycle helper or its host tests | `:app:testFossDebugUnitTest`, optionally filtered with `--tests 'me.kavishdevar.librepods.bluetooth.ConnectionSessionTest'` (substitute the affected class). No APK packaging is needed for test-only edits. |
| Android service/UI integration or build configuration | `:app:assembleFossDebug`, plus affected host tests when they cover changed behavior. Combine needed tasks in one Gradle invocation. |
| Android API compatibility, permissions, manifest, or resource risks | Review the changed declarations/API guards; use `:app:lintFossDebug` when static analysis can resolve an outstanding risk. This is a broad, slower variant analysis, not an automatic gate after every edit. |

Keep the same worker/heap limits for these commands. Preserve Gradle's incremental outputs; do not use `clean` or `--rerun-tasks` without a cache or stale-output problem. Reuse relevant successful results until a change invalidates them. A failed broad lint run does not justify repeating every build/test after an unrelated fix; investigate the relevant finding and rerun only what can establish the correction. Do not suppress existing findings merely to obtain a green report.

Host tests protect cancellation, stale callbacks, ordered writes, retry limits, and presence-observation cleanup using fake resources and virtual time. They do not execute Android service bindings, broadcasts, real Bluetooth I/O, or power behavior. Add coverage for a concrete failure that the existing tests would miss, not to increase the count or check incidental collection order. Cleanup performed by a test harness does not prove the production caller performs that cleanup. A Gradle task reporting `NO-SOURCE` does not validate behavior.

The existing narrow `UseAppTint` exclusions cover framework RemoteViews and the framework overlay button. Preserve their required `android:tint`; do not replace them with AppCompat attributes or broaden the exclusions just to silence lint. Runtime evidence and open limits belong in the [lifecycle](android-background-lifecycle.md) and [widget](android-widgets.md) notes, not in a mandatory test checklist.

## Physical-device verification and emulator removal

The maintainer removed the `librepods-ui` AVD, its Android 17 Google APIs system image, the Android Emulator SDK package and its auto-start job on 2026-11-04 to recover disk space. **Do not assume this AVD exists or reinstall/start an emulator without a new explicit request.** Preserve the SDK platforms/build tools, source tree and pinned evidence.

Use local JVM/Compose compilation for source checks. For Samsung One UI rendering comparisons, use the already authorized physical Galaxy S25 with an explicit ADB serial and the separate `:settings-ui` reference harness. AOSP emulator renders do not establish Samsung-native pixel parity. When permitted, keep comparisons bounded to independently observed source state, display configuration and card coordinates; retain exact pixel deltas and non-matching states.

The physical S25 may have temporarily loaded KernelSU root. Do not reboot it just for validation. Stop temporary Frida processes and port forwards after investigations, restore any replaced standalone preview APK by hash, and follow the active rewrite migration for product integration; device installation is a separate authorization. The current private capture supervisor is `/Users/moseoridev/programming/android/librepods/evidence/compose-residuals-cold-20261113/safe_run.py`: finally/atexit and SIGINT/SIGTERM cleanup are backed by a separate-session owner-death/stall watchdog. Serial-qualified wait-for-device and restore precede any resumed atomic capture. The supervisor uses the established finally/signal/owner-death restoration path; old destructive contract-run outputs have been retired. Every run must finish with display overrides reset, original navigation/locale/fonts/night/Bluetooth/APK hashes read back, helpers stopped and forwards removed; a lost transport is a restoration wait, not permission to end with test state.

## Reverse engineering and local evidence

Use the existing ASC wrapper for targeted APK/JAR code queries:

```sh
ASC=/Users/moseoridev/programming/android/tools/ASC/bin/droidasc
"$ASC" --help
"$ASC" getclass "$APK" 'Lfully/qualified/Class;' --threads 4 -o "$OUTPUT"
```

Set `APK` to the specific input and `OUTPUT` to its investigation output path. The [ASC guide](/Users/moseoridev/programming/android/tools/ASC/README.md) owns installation/version details and command examples. `disassemble` returns smali (optionally one `--method`) when decompiled Java is ambiguous, and `findrefs extends|impl` maps class hierarchies without a code scan. ASC's DAD output can contain inferred-type/control-flow errors; follow references and inspect related classes rather than treating generated Java as recompilable truth. Fuzzy or empty reference results do not prove an exact match or absence. Use aapt2 for compiled resources and archive/extraction tools for firmware inputs; do not silently substitute JADX for code decompilation.

Maintainer-local data is under `/Users/moseoridev/programming/android/librepods`; the main checkout is `/Users/moseoridev/programming/android/librepods/repo`. Shared ASC remains `/Users/moseoridev/programming/android/tools/ASC` and must not be moved with this project.

| Purpose | Current location |
| --- | --- |
| Current evidence, summaries and final captures | [evidence index](/Users/moseoridev/programming/android/librepods/evidence/README.md) |
| Manager9.0.10.1724, original Settings APK, experimental Frida bridge/server and source patches | [recovery inputs](/Users/moseoridev/programming/android/librepods/evidence/buds4-20261104/recovery/combined/README.md) |
| Native Settings-route launcher and current capture helpers | [nativeCapture](/Users/moseoridev/programming/android/librepods/nativeCapture/launcher/README.md) |
| Standalone Compose fixture | [settingsReferenceHarness](/Users/moseoridev/programming/android/librepods/settingsReferenceHarness/README.md); Gradle root `/Users/moseoridev/programming/android/librepods/evidence/buds4-20261104/recovery/fixture-build`, using the main checkout's library/catalog |
| Original device-restoration APKs and backdrop asset provenance | [device-baseline](/Users/moseoridev/programming/android/librepods/evidence/device-baseline) |
| User-supplied iOS screenshot/archive/OCR inputs | [designReference](/Users/moseoridev/programming/android/librepods/designReference/ios-airpods/2026-09-21/README.md) |
| Widget source tools and retained launcher/vendor inputs | [widget tools](/Users/moseoridev/programming/android/librepods/widgetReferenceHarness/README.md), [vendor index](/Users/moseoridev/programming/android/librepods/samsungBatteryInvestigation/README.md) |

The current private bridge uses Frida17.25.2 and reviewed, unmerged PR410/PR407 adaptations; Settings alone disables JVMTI. Its source/patches are retained, but these are experimental investigation tools, not product dependencies or proof of general Android17 stability.

Only current-reference summaries, final captures, source/inputs and required restoration APKs are retained.1704-era capture matrices, rejected/intermediate APKs, raw dumps whose conclusions are summarized, and the stale migration integrity listing were retired. Original path/hash fields in retained JSON are capture-time provenance, not live dependencies. Live scripts and README links use the current tree; no archived-path resolver is needed. No device operation is authorized merely by having these inputs available.

Vendor files remain private. Product artwork is upstream/local except the two expressly authorized native backdrop PNGs, whose exact APK/product hashes are recorded in the evidence index. Public component contracts and coverage belong in the topic documents; use Git for superseded implementation chronology.

## Settings UI without a Bluetooth connection

The debug APK includes `SettingsFixtureActivity`. It renders the **same** `BudsDeviceSettings` product composition with synthetic `AppleUiState` and an in-memory action adapter. The production adapter still forwards to `AppleViewModel`. Fixture actions do not create a device, bind the engine, persist settings or change system media volume. External feature destinations are inert. The fixture classes and activity registration live only in `src/debug`; they are excluded from release builds.

After installing a FOSS debug APK within authorized device work, open a fixture on a selected phone or emulator:

```sh
uv run python tools/settings_ui_fixture.py --serial DEVICE_SERIAL --scenario charging --theme dark
uv run python tools/settings_ui_fixture.py --serial DEVICE_SERIAL --scenario zero_unknown --width-dp 320 --font-scale 1.5
uv run python tools/settings_ui_fixture.py --serial DEVICE_SERIAL --scenario headset
uv run python tools/settings_ui_fixture.py --serial DEVICE_SERIAL --page Version
```

Use `--help` for pages, models and scenarios, including `pending` (requests never become acknowledgements), `disconnected` and `long_name`. Width and font overrides affect only this composition, including its layout configuration; they do not change the device's density/font settings. They simulate logical viewports, not different physical devices or OEM font renderers. The host application's ordinary Application initialization still runs; this entry does not instantiate the real connection route.

`BudsManagerFixtureActivity` is a second, separate debug entry: the installed Manager's Home or Head page rebuilt from settings-ui, for comparing that library against a native capture. It reads `theme` (`dark`/`light`) and `font_scale` (%f) from the intent. An omitted scale uses the system value; an explicit scale is preserved without a fixture clamp. It resolves reference text, drawables, illustration colour and Lottie assets from the installed `com.samsung.accessory.budsunitemgr` package at runtime, so it requires that package to be present and packages none of its content. It is not the product UI and is not a Bluetooth state; it draws fixed Manager content. `page` selects `Home` (default) or `Head`; Head uses the Buds4/One UI9/Bixby-enabled content, including its runtime-loaded looping illustration and four bullets. `checked` sets the initial Head master state (default true); tapping it updates only local fixture state. The fixed connected/non-updating Home inputs keep ordinary rows enabled (`rl.r.s/a → rl.x1/rl.b → n2.b.P`).

The Manager-resource activity applies `SettingsWindowTheme` for native lighting and loads its window background from installed Manager `color_background` (`AppThemeBase`’s explicit override). `MainActivity` and `SettingsFixtureActivity` inherit that lighting through `Theme.LibrePods`, with their preserved Material window background and general AppCompat/Material dialog contexts, clipping and dim0.6. These are app resource contracts, with no production renderer setters. Fixture Compose theme extras do not retheme Android resources: use System preference and matching system night for native comparisons. The product’s existing persisted Light/System/Dark preference now drives platform per-app night mode at startup and on distinct changes, before UI creation; activity Compose themes read the resulting configuration. Active popup/island Compose trees do not receive per-app-only night configuration invalidations on the measured firmware, so their existing direct preference derivation is retained; their Android resource contexts still follow the platform override. [Window/dialog source and verification](/Users/moseoridev/programming/android/librepods/evidence/compose-residuals-cold-20261113/shadow-dialog-final-20261115/README.md) retain the constructor-context rule and controlled host-shadow boundary.

The fixture dimensions mirror `dc.u.b/d` and the shared navigation token `kw.m1.a`; [literal size provenance](/Users/moseoridev/programming/android/librepods/evidence/compose-residuals-cold-20261113/head-manager-fixture/size-provenance.md) retains each source anchor. Mapping rows and Learn how are inert. The Head scroll state and normal portrait header expansion are shared with `SettingsScaffold`, including its scroll-dependent content fades. [Expanded/midpoint header, IME and live-night verification](/Users/moseoridev/programming/android/librepods/evidence/compose-residuals-cold-20261113/header-ime-night-20261115/README.md) records the source host-background contract. [Appearance/platform-night verification](/Users/moseoridev/programming/android/librepods/evidence/compose-residuals-cold-20261113/app-night-mode-20261115/README.md) closes the explicit-night resource gap and records per-app override restoration before the full baseline readback.

For full-window phone comparisons, the debug host mirrors Manager `BaseActivity.z`: landscape with `smallestScreenWidthDp < 420` hides the status bar, otherwise it forces the status bar visible. This harness policy has not been verified in DeX or Samsung pop-over windows.

```sh
adb -s DEVICE_SERIAL shell am start -n me.kavishdevar.librepods/.presentation.screens.apple.BudsManagerFixtureActivity \
  --es theme dark --ef font_scale 1.0
# Add --es page Head --ez checked false for the Head OFF comparison.
```

When comparing it with a Manager capture, hold the two capture sessions to the same conditions. `screencap` tags a frame with the profile of what it composited, so two frames from different sessions can arrive in different colour spaces and a raw diff then reports the colour transform as layout; compare within one session, or normalise both through their embedded ICC profile. Capture Samsung’s `settings get global font_size` and `settings get system font_scale` as a pair. On the current S25, the Settings slider sets steps 0–8 to scales 0.8, 0.9, 1.0, 1.08, 1.15, 1.3, 1.5, 1.7 and 2.0; default is step2/1.0. [UI changes and readback](/Users/moseoridev/programming/android/librepods/evidence/compose-residuals-cold-20261113/font-theme-matrix-20261114/font-steps/font-steps.json) retain the measured mapping. Use these pairs instead of inventing a scale/level combination.

`DeviceSettingsScreenTest` is the behavioral regression suite. Its17 checks cover battery alignment and zero/missing/headset states; request/acknowledgement separation; actual menu navigation and return paths; coupled call choices; independent long-press bits; disconnected EQ reset; committed Korean/blank/long name editing with the real IME visible, save/dismiss/cancel; media/tone command separation; horizontal/vertical touch, EQ reset and pending values on navigation; scroll-versus-tap behavior; grouped ear-detection and disconnect-when-not-wearing local-preference updates; the Head master state/mapping; the reduced Extras contents and the Accessibility transparency row's vendor-hook/hearing-aid gate; the ungated advanced controls; and the Home row hiding when no model has an Extras option. Name editing uses the source TextEntry dialog, including its separate window/IME insets. These checks use synthetic state/actions, not a fake Bluetooth engine. The system media-volume API is replaced by in-memory caller state.

Build `:app:assembleFossDebug :app:assembleFossDebugAndroidTest` with the options above, then run:

```sh
uv run python tools/settings_ui_fixture.py --serial DEVICE_SERIAL --run-tests
```

`DeviceSettingsCaptureTest` is a **separate evidence-generation job**, not a visual regression test. It renders16 pages at320/360/412/600dp × light/dark × font1.0/1.5:256 conditions,512 top/bottom captures and overlapping intermediate scroll frames for long pages. Capture-only checks bound scroll progress; they do not assert visual equality. Screenshots include native dialog/system windows through UiAutomation; the capture window sets status/navigation icon contrast for the selected theme without changing system theme. The system redraws those icons on a later traversal than the `WindowCompat` call, so the job now waits for Compose idle, the instrumentation idle sync and250ms before the first capture of a condition. Without that wait, the first light-theme capture after a dark condition can retain the previous light-on-light icons: reproduced 2026-11-07 on `R3CY406Y74P` (three dark→light transitions in one run), fixed by the wait (eight of eight light frames correct), and the product `MainActivity` path was verified correct throughout. Treat such a frame as a capture artifact, not product rendering. Name-dialog transitions wait400ms for the platform window animation, which Compose idle does not track. Inspect those captures against the retained iOS hierarchy and Buds source-role evidence; a successful render/capture does not establish correct pixels or absence of all clipping.

```sh
uv run python tools/settings_ui_fixture.py --serial DEVICE_SERIAL --run-tests --capture-matrix
# After a page-specific visual change:
uv run python tools/settings_ui_fixture.py --serial DEVICE_SERIAL --run-tests --capture-matrix --capture-page Name
```

Use `--test-method METHOD` to rerun one behavior while resolving a failure; it is mutually exclusive with `--capture-matrix`. The helper updates both APKs with `adb install -r -t`, invokes the selected instrumentation class directly and pulls captures to `android/app/build/outputs/settings-fixtures/` (`--output` overrides it). Both apps/data stay installed. Test windows hold `FLAG_KEEP_SCREEN_ON` only for their lifetime; no timeout, density or font setting is changed. The phone must be unlocked before starting. Do not use Gradle's `connectedFossDebugAndroidTest` on the maintainer's configured phone: this AGP runner uninstalls the target app after testing. Its first run removed the main app/local data on2026-11-06; the direct runner avoids that cleanup. Device execution requires authorized scope. UI results do not establish firmware command acceptance, connection lifetime, power savings or universal pixel parity.

## Simulated AirPods (debug)

Debug builds can install a simulated accessory so the real device screen can be opened and
exercised in a CONNECTED state without AirPods. The harness lives only in debug source sets
(`core/src/debug/.../core/simulation`, `app/src/debug/.../simulation`) and is absent from
release APKs. The only main-source hooks are `AACPManager.sender` being `internal`, the
`observeAppleDevice`/`addSimulatedAppleDevice`/`removeSimulatedAppleDevice` functions in
`LibrePodsService`, `AppleRepository.delete` with its `AppleDao` query, and
`testOptions.unitTests.isReturnDefaultValues` in core's build file so the JVM contract test can
run the parsers that log.

The simulated accessory uses the fixed locally administered address `02:11:22:33:44:55`.
`getRemoteDevice` only builds a handle for it: nothing bonds, scans, opens an L2CAP socket or
changes Bluetooth settings, and Nearby detection ignores the MAC because it has no BLE
snapshot. State is produced by feeding production-format AACP packets through
`AACPManager.processPacket`, so metadata, capabilities, battery, ear detection and control
state come from the real parsers. A loopback sender answers outgoing control commands with the
notification the accessory would send, which makes listening mode, conversational awareness,
adaptive volume, sleep detection and raw gestures round-trip in the UI.

```sh
adb shell am broadcast -a me.kavishdevar.librepods.debug.SIMULATED_AIRPODS \
  -n me.kavishdevar.librepods/me.kavishdevar.librepods.simulation.SimulatedAirPodsReceiver \
  --es command scenarios                      # list scenario keys
adb shell am broadcast ... --es command add --es scenario airpods5-wcc
adb shell am broadcast ... --es command status
adb shell am broadcast ... --es command remove
```

Results are logged under the `SimulatedAirPods` tag. `add` works from a cold start, including
after `am force-stop`: the receiver starts the service and binds it. The binding and the
session live in the app process that ran `add`, so `remove` must reach that process; restarting
or force-stopping the app first leaves the device uninstalled from the engine while its
`AppleEntity` row and `hasConnectedToAACP` stay set. Re-run `add` then `remove` after a force
stop if that happens.

Scenarios: `airpods5-wcc` (default, AirPods 5 with Wireless Charging Case, A3439), `pro3`,
`pro3-low-battery`, `airpods4-anc`, `max2`. The default mirrors the maintainer's real accessory,
so its row set is what a real AirPods 5 WCC shows; `pro3` remains the secondary check for
Pro-only rows such as hearing aid and heart rate. `airpods5-wcc` and `pro3` report the
unverified placeholder `version3` `9442784`, because the equalizer row is hidden below a first
digit of 9; `pro3-low-battery`, `airpods4-anc` and `max2` keep `8454371`. Replace the
placeholder when a real build number is available. `airpods5-wcc` builds its capabilities from the
`AIRPODS_5_WCC` spec because the phone held no cached real-device entity when it was written. `add` binds
`LibrePodsService`, publishes the device and keeps that binding until `remove`, so open the
device from the list (or let the connected-device route open it). `remove` disconnects, drops
the map entry, deletes the simulated MAC's `AppleEntity` row and restores `hasConnectedToAACP`
and `firstSuccessfulConnectionTime` to their previous values; the device's first AACP packet
sets `hasConnectedToAACP` through the normal path, which is why removal has to restore it.
Removal leaves the device list and the database as they were, but no screen is reopened.

Limits: not covered are hearing-aid ATT reads, the case/headset-only battery edge beyond the
`max2` scenario, real audio routing or media ownership (commands that need a peer MAC return
`false` like a device without a route), firmware thresholds beyond the simulated `version3`
values, ear-detection or stem-press notifications driven by physical input, heart-rate streaming,
Buds/Manager resource rendering, and release builds.

## S25 root access for authorized device investigation

The maintainer's Galaxy S25 (`SM-S931N`) can run root commands through the temporary `dev.moseori.ksuprobe` app. This is a diagnostic path for an already loaded KernelSU environment, not a rooting procedure or a LibrePods runtime dependency. A failed `adb shell su` does not establish whether this app can obtain root.

The helper source, build instructions and host runner are included in [`tools/ksu_probe`](../tools/ksu_probe/README.md). Use helper version code 10 or later for `KSUProbe` exception, stderr and exit-code logging. Build with its `build.sh` using an existing SDK `apksigner` (`APKSIGNER`) or existing `apksig` jar (`APKSIG_JAR`); install its generated `dist/KernelSUProbe.apk` only within authorized device work. The APK and signing key are ignored local outputs. A fresh checkout generates a different signing key unless the existing local key is supplied; consult the helper README before replacing an installed helper.

1. Select the phone explicitly with `adb devices -l` and record its model, firmware and installed KernelSU/helper versions. The wireless ADB address can change.
2. Check KernelSU's driver and manager **UAPI** versions, shown after the hyphen in their version labels. On the verified setup, driver `32601-2` worked with official manager `v3.2.5 (32525-2)`. Manager `v3.3.1 (32680-5)` showed “kernel update required” and hid the superuser menus because UAPI 5 differs from 2. Matching UAPI restores compatibility; it does not itself prove root access. See the official [menu condition](https://github.com/tiann/KernelSU/blob/v3.3.1/manager/app/src/main/java/me/weishu/kernelsu/Natives.kt) and [3.2.5 release](https://github.com/tiann/KernelSU/releases/tag/v3.2.5).
3. If a manager replacement is necessary, verify the official APK's release hash and signing certificate against the installed APK. Data-preserving `adb install -r -d` was rejected with `INSTALL_FAILED_VERSION_DOWNGRADE` on this phone. Removing the manager first can reset its app data/settings and requires explicit authorization; do not automate that removal or update the kernel as part of a root check. The verified replacement APK SHA-256 was `1417081413bf7ab1de8e440ecbcb62685037c8f28f048f0f8b79e305b31ab916`.
4. In KernelSU's **Superuser** tab, select **KernelSU Probe** (`dev.moseori.ksuprobe`) and enable its superuser permission. Have the maintainer operate the UI when needed.
5. Run the read-only identity probe from the LibrePods repository root, substituting the current serial:

   ```sh
   tools/ksu_probe/probe.sh --serial DEVICE_SERIAL --prime --wait-timeout 10 -- \
     'id; getenforce; cat /proc/1/attr/current'
   ```

On 2026-11-04, Android 17 build `S931NKSUCDZIF_OKRCDZIF` returned `uid=0(root) gid=0(root) groups=0(root) context=u:r:ksu:s0`, `Enforcing`, and completion marker `__KSU_PROBE_RC__=0`. The `/proc/1/attr/current` line was `u:r:init:s0`; that is PID 1's context, not the probe's. The helper and its grant were retained for follow-up verification. Recheck after firmware, KernelSU, helper reinstall or reboot; these observations do not establish persistent root across those changes or validate the old UI captures on the new firmware.

A timeout alone is inconclusive. Inspect the helper PID's `adb -s DEVICE_SERIAL logcat -d --pid=PROBE_PID` output for `KSUProbe` errors. Before permission was granted, both helper activities reported `Cannot run program "su": error=2, No such file or directory`. The script wraps each command with a unique output path and completion marker; the helper's additional static `ksu_probe.txt` redirection is not by itself a path mismatch. A timeout can leave a command running; do not blindly repeat mutating commands. Keep any required cleanup limited to the helper and the specific run's files. Root availability does not authorize captures, instrumentation or settings changes beyond the current task.

## CI and remotes

The current checkout uses `origin` for the maintainer's standalone public repository, `moseoridev/librepods`, and `upstream` for `librepods-org/librepods`. Verify the actual remotes and branch tracking when doing Git work; these are environment details, not fixed role names. The maintainer has authorized scoped commits and pushes to a working branch on the personal repository after proportionate verification. This is the default completion workflow and needs no repeated approval. Do not infer an upstream contribution, merge, release, or external notification from that authorization.

[Android CI](../.github/workflows/ci-android.yml) is manual-only (`workflow_dispatch`). Push, pull-request, and reusable-workflow triggers have been removed at the maintainer's request. Do not dispatch CI or restore automatic triggers as part of routine completion; use proportionate local validation, then commit and push. An explicitly requested manual fork run uses `:app:testFossDebugUnitTest :app:assembleFossDebug` and uploads a debug APK, without release signing secrets, Play compilation, or full lint.

The retained upstream signing/artifact steps are restricted to `librepods-org/librepods`. The release and Discord job also requires an upstream push, which this workflow no longer listens for. Recheck these guards if the workflow or remotes change. After pushing, verify the remote branch matches the intended commit; no Android CI run is expected for a normal push on this branch.
