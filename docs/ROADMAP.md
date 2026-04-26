# DeAddictMe — Roadmap

A phase plan from blank-activity to a small-public release. Each phase has a single, sharp purpose. Don't blur them.

---

## Phase 0 — Foundations *(in progress, this commit)*

**Goal:** Project skeleton and shared plumbing so feature work in Phase 1 doesn't touch infrastructure.

- Gradle: Hilt plugin + KSP, DataStore, Compose Navigation, Lifecycle ViewModel-Compose, Coroutines, Material Icons Extended.
- Manifest: VPN permission, foreground service permission with `specialUse` type, notifications, query-packages.
- DI: `@HiltAndroidApp` Application class.
- Package layout: `core/`, `data/`, `domain/`, `service/blocker/`, `ui/`, `di/`.
- Theme refresh (calmer palette per DESIGN §9).
- One placeholder screen wired through Compose Navigation.

**Exit criteria:** App builds, installs, opens, shows a Home screen. No real features.

**Effort:** ~½ day.

---

## Phase 1 — Lean MVP *(target: 1–2 weekends)*

**Goal:** Prove the network-jammer mechanism actually creates the "broken net" feeling on real social apps.

**In scope:**
- Onboarding (3 short screens, VPN consent, notification permission).
- Home screen — start a manual session (duration: 25 / 50 / 90 min).
- App Picker — multi-select from installed apps with curated suggestions.
- VPN jammer service (`DeAddictVpnService`) with **Strict** intensity only.
- Foreground notification with countdown.
- Active Session screen with 10-second-confirm "Stop early".
- DataStore-backed prefs (selected apps, last duration).

**Explicitly out of scope for Phase 1:**
- Scheduled / recurring sessions
- Multiple intensity profiles
- Stats / history
- Tamper guard / device admin
- Multiple profiles (Work / Sleep / Custom)
- Widgets, tiles, Wear

**Exit criteria — MVP is "done" when:**
1. On a real device, starting a 25-minute session with Instagram + YouTube selected makes those apps obviously sluggish (videos buffer, feeds fail to refresh) while WhatsApp, Maps, banking apps work normally.
2. Closing DeAddictMe doesn't stop the session.
3. Re-opening it returns straight to Active Session.
4. Stopping (countdown or 10s-confirm) restores normal connectivity within 5 seconds.
5. 5 friends can install the APK and complete the onboarding without help.

**Testing plan:**
- 1 week of personal dogfooding by you.
- 5 friends/family for 1 week with a structured feedback survey:
  - Did the apps feel broken? Did you want to disable DeAddictMe? Did you put the phone down?
  - Any banking / messaging app issues?
  - Battery noticeably worse?

---

## Phase 2 — Beta *(after MVP feedback, target: 2–3 weekends)*

**Goal:** Make it usable as a daily driver, not a manual toy.

**Adds:**
- **Scheduled sessions** — recurring Sleep window (e.g. 23:00–07:00) and Work windows (e.g. weekdays 09:00–12:00). AlarmManager + WorkManager combo, exact alarms on API 31+.
- **Multiple profiles** — Sleep / Focus / Custom, each with its own app list and intensity.
- **Three intensity levels** — Gentle, Strict, Chaos (per DESIGN §3).
- **Per-packet drop engine (option B)** — replaces tunnel-toggle so other apps stay fully connected at all times; only target apps see drops. Bigger code lift, much better UX.
- **Tamper guard (opt-in)** — typing a 30-character sentence to stop early; optional DeviceAdmin to make uninstall require disable-admin first.
- **OEM battery-killer guidance** — detection + `dontkillmyapp.com`-style screen for Xiaomi/Realme/OnePlus/Vivo/Oppo.
- **Boot-completed receiver** — re-arm scheduled sessions after reboot.
- **Settings screen** — manage profiles, intensity defaults, schedules, tamper guard.

**Exit criteria:**
- Beta has run continuously on your phone for 7 days without a manual restart.
- Schedules fire reliably across at least 2 OEMs.
- 10 testers in active use for 2 weeks.

---

## Phase 3 — V1 (public, lightweight Play Store) *(target: 3–4 weekends)*

**Goal:** Polish + retention loops + first public release.

**Adds:**
- **Room database** — session history, per-app blocked-time, weekly aggregates.
- **Stats screen** — "this week you avoided 4h 12m of Instagram" weekly digest.
- **Streaks** — N consecutive days hitting your sleep window without breaking.
- **Quick Settings tile** — one-tap start of last-used profile.
- **Home-screen widget** — current/next scheduled window, big toggle.
- **Modularize** — split into `:core-design`, `:core-data`, `:feature-focus`, `:feature-blocker`, `:feature-schedule`, `:feature-stats` now that surface area justifies it.
- **Crash recovery** — if foreground service is killed mid-session, restore session state from DataStore on next launch.
- **Play Store listing** — privacy policy, VPN-usage disclosure, screenshots.

**Exit criteria:**
- Closed-track Play Store release.
- 30 active users for 4 weeks.
- Crash-free rate > 99%.

---

## Phase 4 — V2 (network effects) *(speculative)*

**Goal:** Make accountability social, optionally.

Possible additions, all opt-in:
- **Accountability buddy** — FCM notification to a chosen contact when you stop a session early or break a streak.
- **Cloud backup of profiles** — Firebase or self-hosted; export/import for power users first.
- **Shared challenges** — small group "no Instagram after 10pm for a week" pact.
- **Wear OS companion** — countdown on watch, no quick-stop.
- **iOS** — separate codebase, same product. Requires Network Extension entitlement; harder approval.

Decisions for Phase 4 should be driven by Phase 3 user feedback. Don't pre-plan.

---

## Cross-cutting principles for every phase

- **Behavioral, not punitive.** Drops, not locks. Friction, not walls.
- **No dark patterns.** The app respects the user's right to stop. Friction grows in opt-in tiers.
- **Honest with Play Store.** VPN usage is disclosed clearly; no hiding the mechanism.
- **Local-first.** No cloud dependency for core functionality through V1.
- **Battery is sacred.** No always-on wakelocks. AlarmManager and JobScheduler everywhere.
- **One module until features earn separation.** Do not pre-modularize.
