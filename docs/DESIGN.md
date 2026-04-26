# DeAddictMe — Design Document

> Codename: **DeAddictMe**
> Package: `com.techheroes.de_addict_me`
> Platform: Android 7.0+ (API 24+), targetSdk 36
> Stack: Kotlin, Jetpack Compose (Material 3), Hilt, Coroutines/Flow, DataStore

---

## 1. Vision

DeAddictMe is a personal "self-defense" app that helps the user disengage from addictive apps (social media, short-video, infinite-scroll feeds) during periods when they want to focus or sleep — by quietly making those apps **feel broken** rather than locked.

Most digital-wellbeing apps lock you out with a hard wall. The hard wall triggers the user's "fight" reflex — they disable the timer, uninstall the app, or get a second device. DeAddictMe instead degrades the experience: random short connectivity drops on the user's chosen apps make scrolling feel sluggish, videos buffer, comments fail to post. The dopamine loop quietly dies. The user puts the phone down out of boredom rather than rebellion.

The same mechanism doubles as a sleep guard — a window from 11pm to 7am where Instagram simply doesn't load reliably, removing the temptation to "just check one thing".

---

## 2. Why the network-jammer approach?

Direct toggles of Wi-Fi or mobile data are blocked on stock Android since API 23. Without root or device-owner privileges, the only Play-Store-safe way to interfere with a specific app's network traffic is **`android.net.VpnService`**.

A local VpnService:
- Captures all device traffic into a TUN interface owned by our app.
- Lets us **selectively allow or disallow specific package names** from using that tunnel (`Builder.addAllowedApplication` / `addDisallowedApplication`).
- Drops packets we don't forward, which from the target app's point of view is indistinguishable from "no internet".
- Does **not** require root. Requires a one-time user consent dialog ("VPN connection").
- Coexists with the user's actual Wi-Fi/mobile data — we do not turn anything off.

This is the same primitive used by NetGuard, RethinkDNS, AdGuard, and Blokada. It's the right tool.

### Why "intermittent" not "always blocked"

Hard blocks have a known failure mode: the user notices, gets angry, disables the app. Intermittent drops on a 30s–90s random schedule create the impression that the **target app itself** is broken or has a bad connection. The user's frustration is directed at Instagram, not at DeAddictMe. Behaviorally this is much stickier — and it matches the user's stated vision.

---

## 3. Core mechanism (technical model)

```
+--------------------------+     +-------------------------------+
|  User selects:           |     |   FocusSessionController      |
|  - target apps           |---->|   - holds active session      |
|  - duration              |     |   - emits StateFlow<...>      |
|  - intensity             |     +-------------------------------+
+--------------------------+                  |
                                              v
                              +-------------------------------+
                              |   DeAddictVpnService          |
                              |   (extends VpnService,        |
                              |    runs as foreground svc)    |
                              |                               |
                              |   - establishes TUN with      |
                              |     disallowed = target apps  |
                              |   - JammerScheduler toggles   |
                              |     tunnel up/down on a       |
                              |     randomized schedule       |
                              +-------------------------------+
                                              |
                                              v
                                  Target apps see flaky/no net
                                  for short bursts during the
                                  active focus or sleep window.
```

### Two ways to "drop" traffic

There are two implementation choices for the actual disruption inside the VPN. We use option A in MVP because it's simpler and battery-friendlier; we keep option B as a Phase 2 upgrade for finer control.

**A. Tunnel-toggle (MVP).** The TUN is established with the target app packages **disallowed from bypassing** the tunnel. While we do not forward their packets, those apps lose connectivity. We bring the tunnel **up for N seconds, then down for M seconds** on a randomized schedule. While up: target apps offline. While down: full normal connectivity for everyone. Result: target apps experience repeated short outages.

**B. Per-packet drop (Phase 2).** Keep the tunnel up the whole time and selectively forward or drop each captured packet in a worker thread. Allows per-app, time-of-day, even per-domain control. Higher complexity, more battery use.

### Intensity profiles (Phase 1 ships only one; profiles unlocked in Phase 2)

| Intensity | Drop window | Up window | Behavioral effect |
|-----------|-------------|-----------|-------------------|
| Gentle    | 15s every 2–3 min | full | "Slow internet" feeling |
| Strict (default) | 60s every 60–90s | 30–60s | Buffering, failed loads, scrolling stutters |
| Chaos     | 90s every 45–60s | 10–20s | App is essentially unusable |

---

## 4. Permissions and platform constraints

| Permission / API | Why we need it | When prompted |
|---|---|---|
| `BIND_VPN_SERVICE` (system-managed) | Run our `VpnService` | First time user starts a session. One-time dialog. |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SPECIAL_USE` (API 34+) | Keep the jammer alive in the background | Declared in manifest |
| `POST_NOTIFICATIONS` (API 33+) | Show the active-session notification | Onboarding |
| `QUERY_ALL_PACKAGES` | Enumerate installed apps for the picker | Declared in manifest |
| `RECEIVE_BOOT_COMPLETED` (Phase 2) | Re-arm scheduled sessions after reboot | Declared in manifest |
| `SCHEDULE_EXACT_ALARM` (Phase 2) | Precise sleep-window starts | Runtime, API 31+ |

**No accessibility, no device admin, no root.** This keeps the app installable from Play Store with minimal review friction.

### Foreground service type

We declare `android:foregroundServiceType="specialUse"` with a `<property>` documenting the rationale ("personal digital-wellbeing app that interrupts user-selected apps' connectivity during user-defined focus/sleep windows"). This is the correct category given Android 14's stricter rules — `connectedDevice` and `dataSync` don't fit, and Google's guidance is `specialUse` for digital-wellbeing tools.

---

## 5. Architecture (single module, clean layering)

```
com.techheroes.de_addict_me
├── DeAddictApp.kt                  # @HiltAndroidApp
├── MainActivity.kt                 # Single Compose entry point
├── core/
│   ├── design/                     # Color, Theme, Type, common composables
│   └── util/                       # Time, formatting, RandomDuration
├── data/
│   └── preferences/
│       └── PreferencesRepository.kt   # DataStore wrapper
├── domain/
│   └── model/                      # BlockedApp, FocusSession, BlockIntensity, JammerState
├── service/
│   └── blocker/
│       ├── DeAddictVpnService.kt   # The VPN foreground service
│       ├── JammerScheduler.kt      # Random tunnel up/down loop
│       ├── SessionController.kt    # App-wide session state holder
│       └── BlockerNotifications.kt # Channel + builder
├── ui/
│   ├── navigation/                 # NavGraph, Routes
│   └── screens/
│       ├── onboarding/
│       ├── home/
│       ├── apps/                   # App picker
│       └── active/                 # Active session
└── di/                             # Hilt modules
```

We keep this as a single Gradle module for the MVP. We will split into `:core-design`, `:core-data`, `:feature-focus`, `:feature-blocker` in Phase 2 once the surface area justifies the build-graph cost.

---

## 6. Screens (Lean MVP)

```
+-----------------+       +--------------+       +----------------+
|  Onboarding     | --->  |   Home       | <-->  |  App Picker    |
|  (first run)    |       |  (start)     |       |  (multi-select)|
+-----------------+       +--------------+       +----------------+
                                |
                                v
                        +-----------------+
                        | Active Session  |
                        |  (countdown)    |
                        +-----------------+
```

**Onboarding** (one-time): Three short slides — what the app does, the "broken net" honest explanation, then two consent CTAs (notification permission, VPN consent). Skippable from Settings later.

**Home**: One big primary card — "Start a Focus Session". Below it: duration chooser (25 / 50 / 90 min — Pomodoro-friendly), and a row showing how many apps are currently armed with a "Change" link to App Picker.

**App Picker**: Searchable list of installed user-visible apps. Pre-checked suggestions for known social/short-video packages (Instagram, TikTok, YouTube, Twitter/X, Facebook, Reddit, Snapchat, Threads). User toggles checkboxes. Save returns to Home.

**Active Session**: Full-screen countdown. Subtle live indicator showing whether the jammer tunnel is currently *up* (dropping) or *down* (passing). A "Stop early" button that requires a 10-second countdown confirmation (Phase 1's only tamper-resistance). Persistent foreground notification mirrors the same.

---

## 7. Anti-bypass philosophy (graduated)

The app is meant to help, not to be a prison. We use **graduated friction** rather than hard locks. This grows across phases:

- **MVP**: Stop-early requires 10s countdown confirmation. Notification can't be swiped (foreground). That's it. The user can still uninstall — and that's fine in MVP because we want them to feel in control while testing.
- **Phase 2**: "Tamper guard" mode (opt-in) — typing a prescribed sentence to stop early, optional cooldown before stopping again, prevent uninstall while session active using DeviceAdmin (opt-in only — never required).
- **Phase 3**: Streak-based commitment, accountability buddy notification when session is broken early.

Hard locks (PIN, parental-control style) are explicitly rejected — they trigger the "fight" reflex.

---

## 8. State model

```kotlin
sealed interface JammerState {
    data object Idle : JammerState
    data class Active(
        val sessionId: String,
        val startedAt: Instant,
        val endsAt: Instant,
        val intensity: BlockIntensity,
        val blockedPackages: Set<String>,
        val tunnelUp: Boolean,
    ) : JammerState
}
```

A single `SessionController` owns this `MutableStateFlow<JammerState>`, exposed as `StateFlow<JammerState>` to the UI. The VPN service writes to it; ViewModels read.

Persistence in MVP is intentionally light — DataStore stores user preferences (selected packages, default duration, intensity, onboarding-done flag) but we do **not** persist active sessions across process death. If the OS kills the foreground service, the session ends. We add Room + crash recovery in Phase 3.

---

## 9. Visual design language

A focused, calming palette — not a productivity-warrior aesthetic. The app's job is to lower stimulation, so its surfaces shouldn't shout.

- Primary: deep teal (`#0E5A5A` light / `#7DD3CC` dark)
- Surface: warm off-white / charcoal
- Accent: muted amber for "session active"
- Type: Material 3 Inter (default Compose Type), generous line height
- Motion: avoid bouncy/spring animations during active session; ease-in-out only

---

## 10. Risks & open questions

| Risk | Mitigation |
|---|---|
| Google Play VPN policy: apps using VpnService for non-VPN purposes need to declare it and demonstrate user benefit | Declare honestly in store listing as "digital wellbeing"; reference precedent set by NetGuard, RethinkDNS |
| Battery drain from constant tunnel toggling | Use AlarmManager (inexact) for toggle wake-ups, not a wakelock-held loop. Profile in Phase 2. |
| User has another VPN active (work VPN, Tailscale) | Detect with `VpnService.prepare()` returning Intent + check `ConnectivityManager` for existing VPN; show a polite "another VPN is active, pause it first" dialog |
| OEM aggressive battery killers (Xiaomi/Realme/OnePlus) silently terminate foreground services | Add an OEM-specific guidance screen in Phase 2 (`dontkillmyapp.com` style) |
| Manifest-merger / `QUERY_ALL_PACKAGES` Play review | We use it for the app-picker UX; alternative is a static curated list, which we ship as fallback |
| User uninstalls app to bypass | By design, allowed in MVP. Phase 2 opt-in DeviceAdmin makes uninstall require disabling admin first. |

---

## 11. Out of scope (deliberately)

- iOS — different platform model, separate effort.
- Cloud sync of settings — local-only in MVP.
- Per-app schedules (Instagram only at night, YouTube only in mornings) — Phase 3.
- Web-content blocking (DNS-level) — possible later but not the goal.
- Parental controls / blocking other people's devices — different product.

---

## 12. Definitions of "done" for MVP

The MVP is shippable to a small group of testers when:

1. User can pick installed apps and start a focus session of N minutes.
2. While the session is active, those apps experience repeated short network outages and the user observes scrolling/feed-loading degradation in real use.
3. Other apps (banking, maps, work email) continue to work normally throughout.
4. Stopping the session — either by countdown completion or by user "Stop early" + 10s confirm — fully restores normal connectivity within 5 seconds.
5. Closing the app does not stop the session; the foreground notification persists and the countdown remains accurate.
6. Re-opening the app while a session is active jumps directly to the Active Session screen.
