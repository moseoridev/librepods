# Android background lifecycle

The rewrite port implements event-driven companion lifetime and idle shutdown. Source ownership now lives in core `bluetooth/ConnectionSession.kt`, `devices/AppleDevice.kt`, app `bluetooth/CompanionConnection.kt` and `services/LibrePodsService.kt`; the commented old AirPodsService is not the running engine. Nearby remains opt-in/default-off. Preserve nonroot connection use and optional privileged profile routing.

The source policies below are ported. The physical-device evidence at the end belongs to the preserved `moody-penguin` APKs and does **not** certify this rewrite APK, upgraded Compose, power use or long-term reconnect reliability. ATT is serialized, finite and session-owned; stem configuration/events are restored without a resident listener outside an active session. A host-customized press type covers both buds; default types remain native.

Ownership/Reverse/Reconnect events use per-device session checks. Profile acquisition waits at most1.5s per profile; late callbacks only close the proxy. Platform binder calls themselves depend on Android responding. Existing privileged policy changes require the corresponding granted permissions. Manual reconnect/reverse reuses saved valid self MAC or a permitted adapter address; it never fabricates the Android placeholder address. Automatic connected-session routing additionally requires the vendor hook, the existing per-trigger settings and a60s per-device cooldown; manual actions bypass the cooldown. This can delay another automatic routing attempt after a failed one. No fresh firmware/profile/assistant behavior is established.

Controls widget state and rendering are in [widget notes](android-widgets.md); tools/evidence are in the [development guide](android-development.md#reverse-engineering-and-local-evidence). Resume state is in [rewrite migration](rewrite-migration.md).

## Connection ownership

Paths below start at the Android modules' `src/main/kotlin/me/kavishdevar/librepods/` roots.

| Owner | Responsibility |
| --- | --- |
| core `core/bluetooth/ConnectionSession.kt` | In-flight/connected sockets, cancellation and bounded ordered writes. |
| core `core/devices/AppleDevice.kt` | Per-device sessions, finite recovery, settings and ATT ownership. |
| app `services/LibrePodsService.kt` | Bound engine, serialized consumers, scoped media/phone/overlay resources. |
| app `bluetooth/CompanionConnection.kt` | Actual classic queries, query generations and presence observations. |
| app `services/AirPodsCompanionService.kt` | Separate CDM binding while associated devices connect. |
| app `bluetooth/NearbyDetection.kt` | Optional system scan registration and finite takeover admission. |

Bluetooth audio/ACL connectivity, AACP session state, BLE proximity and playback are distinct. AACP failure does not itself mean the audio link disconnected. Duplicate events cannot create duplicate attempts or accept obsolete completions. Closing owned sockets interrupts blocked I/O; coroutine cancellation alone is insufficient. The AACP send result means acceptance into the queue; overflow or asynchronous write failure ends that session.

Session work includes initialization/takeover delays and ATT sockets. ATT uses serialized short child sockets with a four-second limit, and the UI reattaches its observer after reconnect. Session cleanup is repeatable across timeout, classic disconnect, Bluetooth shutdown, explicit app disconnect, EOF, I/O failure and service destruction. It clears local head tracking, notification and pending work. Service destruction also clears the singleton and cancels its scope.

The engine uses `START_NOT_STICKY`. Media/phone observers and runtime receivers run for a connection or a finite eligible Nearby attempt. Disconnection releases them and gesture feedback. UI and quick-settings bindings can access an idle engine without starting detection; UI subscriptions detach on stop. A cached process is not evidence of ongoing work. Default connection handling starts neither a foreground service nor an app BLE scanner.

Automatic session recovery allows at most three retries, delayed by 1, 3 and 10 seconds. Duplicate events do not refill the budget. Explicit app disconnect suppresses automatic recovery until a new classic link or manual retry.

## Companion and platform entry points

App settings requests a companion association for the selected AirPods. Without approval, the UI can connect while open; there is no resident fallback. Android's companion service owns its binding interface, so it remains separate from the engine's UI `LocalBinder`.

Manifest Bluetooth events, boot/unlock, package replacement, app resume and companion callbacks reconcile actual connectivity. Companion-service creation also requests a finite reconciliation: CDM can rebind after process loss without replaying appearance. Presence observation is enabled for the connected association and stopped for disconnected/other associations, including leases left by a previous process. Static inspection of the sampled One UI firmware found system BLE scanning for disconnected associations whose presence observation stays enabled. Ignoring callbacks alone would not stop that scan; transient scans during transitions remain possible.

On API 36.1+, queries use public per-device classic transport state. Older versions first accept an existing connected AACP socket for the same device, then use bounded A2DP/HEADSET probes; a second socket check handles a connection established during probing. This preserves control traffic when optional root features intentionally disconnect audio profiles. After process loss, a control-only link with neither an app-owned socket nor an audio profile is still not reliably discoverable on older APIs. Probes have a four-second asynchronous timeout, but synchronous platform calls depend on Android responding. Generations invalidate old results; explicit classic disconnect and adapter shutdown tear down the session.

Contracts: [Bluetooth sockets](https://developer.android.com/reference/android/bluetooth/BluetoothSocket), [connection broadcast exceptions](https://developer.android.com/develop/background-work/background-tasks/broadcasts/broadcast-exceptions), [CompanionDeviceService](https://developer.android.com/reference/android/companion/CompanionDeviceService). The address-based presence API remains for Android 13–15 compatibility. User force-stop is distinct from system process reclamation.

## Secondary work and popups

The notification updates for connection, battery, name and Reverse/Reconnect changes. Identical visible content is skipped while the notification exists; disconnect clears the cache. Accepted battery packets publish once through the shared battery path. Repeated packets still reach metadata/audio consumers; unchanged widget content is skipped. Widget publication skips building views when no controls widgets are installed.

Packet diagnostics retain at most64 packets per device, including battery packets. The old per-packet SharedPreferences archive is not restored; old `packet_logs` data remains untouched. The app no longer initializes Play billing on resume or on first UI access, because the fork has no paid tier; there is no billing client or connection to release. These are reductions in code-side work, not measured energy savings.

The bottom popup uses the first usable battery snapshot after physical connection, not BLE lid-open. A per-address marker survives service/process recreation. Retry, EOF and reconciliation failure do not clear it; classic disconnect, Bluetooth shutdown and boot do. A disabled, unpermitted or screen-off/locked request is consumed without deferral. Overlays close on disconnect, destruction and screen-off; their videos play once. The bottom popup reserves the bundled video aspect ratio before preparation and covers preparation with the bundled video’s initial background color until rendering starts, falling back to upstream AirPods artwork on playback failure. Entry starts after measurement and travels only the popup height. Normal dismissal retains playback through the short exit; final removal cancels both animators and releases playback. The screen-off receiver remains active during exit so teardown can still be immediate. These paths are statically reviewed and build-checked; smoother rendering and energy savings are not yet device-measured.

The Samsung theme shows a top-centred connection banner based on Easy Setup’s `battery_small_popup`. The settled layout reference is 11.1.24.8. Its resources specify a 268dp maximum width, 22dp horizontal padding, 12dp top padding, a weight-600 15dp title capped at 224dp, and a 14dp connected indicator followed by 11dp battery text. The title colors are `#E9E9EC` at night and `#010102` by day. Battery text is `#8C8C91`. On the S25 at 1080 × 2340, 480 dpi and font scale 1.0, the preview with the reference strings has a 187px backing and 26dp radius at (279,167)–(800,354). The indicator is drawn in LibrePods. Easy Setup uses a trusted window with background blur. LibrePods uses a flat overlay with a sampled dark backing. Android’s untrusted-touch occlusion applies under the LibrePods overlay while it is present.

Easy Setup 11.1.25.3 uses a 300 ms window translation with 150 ms entry alpha, 100 ms exit alpha, and a 5,000 ms dismissal timer. Live and preview Samsung banners share the same window animation and timer. The bottom card and Island have their own animation and dismissal paths in other themes. Samsung uses only the connection banner. Wear transitions and handoff requests do not start an overlay in Samsung. [Window source and S25 traces](/Users/moseoridev/programming/android/librepods/evidence/samsung-motion-package-5-20261207/README.md)

In other themes, the top connected island permits one memory-only, session-owned pending request for thirty seconds while the display is hidden. Screen-on/unlock consumes it only while interactive/unlocked and after rechecking session, preference and permission. Duplicates do not extend the deadline. Session end, teardown, both earbuds removed with ear detection enabled, or a superseding popup clears it; other island types are skipped while hidden. Screen-off removes an existing island and cancels its video, receivers, timeout and animations. The service retains the actual window until removal. Animations stay inside the window's bounds and system insets remain reserved. This adds no wake lock, alarm, polling or process-death persistence.

## Optional Nearby detection

Nearby remains opt-in. Boot/unlock, package replacement, app resume, Bluetooth and preference/key changes reconcile one explicit mutable PendingIntent targeting a non-exported receiver. The same identity stops it; engine teardown does not. Permissions, enabled Bluetooth/Nearby, selected-device IRK and controller batching support are required. Failure does not fall back to per-packet callbacks, foreground services or timed retry loops.

The scan requests LOW_POWER, five-second batches and an Apple proximity manufacturer filter. Own-device RPA verification precedes takeover work, but unrelated matching Apple advertisements can still wake the process. The newest verified observation uses its elapsed-realtime scan timestamp; stale/out-of-order data is rejected and at most sixteen verified addresses are cached. Meaningful state changes exclude timestamps/private-address rotation. AACP takes precedence over the thirty-second BLE snapshot shared with UI/widgets. Reads reject expired values. A cancellable in-process expiry can clear rendered state when scheduled, but does not keep the process alive; frozen/killed processes can leave a widget until its next system update.

Disconnected scan handling does not create the engine. Eligible takeover checks current system media/call state on each own-device batch and queues an interruptible `services/NearbyTakeoverService.kt` job. It carries the raw verified observation, original timestamp, boot identity and key digest, then revalidates target device/keys, freshness, preferences, phone state and manual-disconnect suppression. A newer observation takes precedence.

A job binds for at most ten seconds. It releases its exact session on cancellation/timeout, preserving any replacement manual session, or hands ownership to CDM after connection. An association is required. Persisted admission and actual-attempt intervals are each at least sixty seconds. At most three actual attempts are allowed per selected device and observed eligibility; rejected/expired queued work does not consume them. Budgets are per device; global intervals survive device changes. There is no periodic job or idle media/phone listener. Batching, job delay and missing advertisements can miss short transitions; immediate takeover/disappearance detection is not promised. See [Android background BLE guidance](https://developer.android.com/develop/connectivity/bluetooth/ble/background).

## Evidence and remaining work

Host tests cover session cancellation/ownership, ordered writes, stale callbacks/queries, retry and presence-observation limits, and BLE identity/freshness/replay. They do not exercise Android binding, broadcasts, real sockets or power. Choose checks for the changed behavior using the [development guide](android-development.md#build-and-verify).

Historical device trials on the preserved implementation have been retired with their superseded captures. Current source/JVM checks establish finite ownership, cancellation, state normalization and publication contracts, not current OEM reconnect behavior or battery savings. Association removal, repeated reconnect/lifecycle cycles, process-loss recovery, root audio-profile transitions, long-term reliability, power and jank still need explicitly scoped runtime work. Watch support remains excluded by maintainer choice.
