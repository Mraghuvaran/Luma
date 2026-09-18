# Luma — Working Todos

Ground rules: **real implementations only** (no stubs/fakes outside test data), **crafted not vibecoded** (one accent, typographic hierarchy, no emoji in UI chrome, human copy, restraint), **every change validated on device**.

---

## 1. One agent chat (dedupe) — DONE
- [x] Rewrite `LumaAgentDialog` as the single agent surface, wired to `LumaViewModel`:
  - persistent history (`chatMessages`), personas that actually route (`setChatRole`), model indicator
  - real mic voice input (`startAudioRecording` / `stopAndTranscribeAudio`) with runtime permission
- [x] Update `LumaApp.kt`: remove GeminiStudio state/dialog, single agent entry
- [x] `HomeScreen.kt`: merge the two agent pills into one
- [x] `QuickCaptureMenuDialog.kt`: remove "Gemini Intelligence Studio" section
- [x] Delete `GeminiStudioDialog.kt` + `AgentQuerySection.kt`
- [x] Crafted redesign of this surface: serif voice, mono ledger data, hairline rules, no emoji chips, copy with tone
- Verified: `compileDebugKotlin` + `testDebugUnitTest` green (DeepSeek 4.1 worker)

## 2. Real device integrations — DONE
- [x] Manifest: `READ_CALENDAR` + `READ_SMS` with rationale comments
- [x] `DeviceCalendarReader`: real `CalendarContract` reader → `TimeActivityEntity`, marker `Calendar:<eventId>`
- [x] `DeviceSmsReader`: real `Telephony.Sms` inbox → `parseBankSms`, keeps successes only, marker `<source> · sms:<address>:<date>`
- [x] `LumaViewModel`: `syncDeviceCalendar(): Int` / `scanDeviceSms(): Pair<Int,Int>` + `scanDeviceSource()` wrapper, permission-gated
- [x] `IntegrationsHubDialog`: permission launchers + "Scan device now" with real counts; Teams/Slack/Notes relabeled honestly as manual paste-in
- [x] Tests: 8 parser + 5 SMS mapping + 6 cursor mapping, all green (DeepSeek 4.1 worker)
- [x] Follow-up fix (found on-device): conduit cards never appeared on fresh installs — `seedInitialData` only runs via opt-in sample-data load, so the sources table stayed empty and the scan flow was unreachable. `InitialDataSeeder.defaultConduits()` now seeds 5 inert slots (disconnected, zero counts) from `LumaViewModel.init` when the table is empty. Config, not journal data — pristine launch preserved.

## 3. Bottom scroll gap — DONE (code)
- [x] Tune `bottomDockClearance`: 140/150/140/130dp → 112/120/116/112dp (measured from dock: 68dp body + ~24dp nav bars + ~20dp breathing)
- [ ] Verify with on-device screenshots (moved to item 4)

## 4. Validation — DONE (emulator)
- [x] Unit tests green (79 tests, 0 failures — incl. 9 council, 8 parser, 5 SMS mapping, 6 cursor)
- [x] `./gradlew assembleDebug` green
- [x] E2E on emulator-5554 via android-mcp (migrated off flaky adb taps after proving 1:1 mapping):
  - agent turn: live `query_expenses` → "₹50 on Food" + TOOLS RUN ledger
  - calendar scan: toggle → "Scan device now" → system permission dialog → Allow → "Calendar is already current" + synced timestamp
  - **SMS scan on real inbox: 15 genuine expenses imported** (HDFC/ICICI/SBI/UPI formats, correct categories, dedupe markers) — banner "15 signals" verified against DB, not faked
  - conduit cards render from seeded slots; toggle/permission/scan/notice chain fully working
- [x] Honesty fixes from device findings: `legacySourceBump` random increments removed (→ `markSourceSynced`, timestamp only); conduit card duplicate note lines removed
- [ ] Bottom-gap pixel check (code tuned 140→112dp)
- [ ] Mic permission flow on device
- [ ] Re-verify on physical RZCX80GX0YL when available (incl. parser "Other"-category + caps-normalization polish)

## 5. Multi-agent council (AGENT.md Phase 2) — DONE
- [x] `AgentCouncil.kt`: Wealth Architect / Cognitive Philosopher / Chronos Engine / Life Biographer, all grounded in real DAO reads (empty domains stated plainly, never invented)
- [x] Router (keyword → 2–3 voices; "council/weekly review/full review/second opinion" → all four) + synthesis with tension + one concrete next step
- [x] `convene_council` tool (#22) + offline intent detection; `consult_specialist` untouched, all 8 pre-existing tests green
- [x] `AgentCouncilTest`: 9 tests reusing shared `FakeLumaDao` — suite now 79 tests, 0 failures (DeepSeek 4.1 worker)

## 6. Craft-copy pass (new) — IN PROGRESS
- [x] `QuickCaptureMenuDialog`: 9 tiles rewritten ("Ask the agent", "Log expense", "Log time", "Write a thought", "Record a decision", "Start a chapter", "Monthly review", "Connections", "Vault & export")
- [x] Home header subtitle: live week spend ("Good Evening · ₹50 this week") instead of "Sovereign OS"
- [x] Agent welcome line (2 spots): "Records stay on this phone" — honest local/cloud wording
- [x] Build + tests green after copy edits (79 tests, 0 failures)

## Design standards (apply everywhere)
- ONE accent per surface (ultramarine = agent/synthesis); mint only for success ticks
- Serif (Newsreader) = voice/headlines · Mono = numbers, tool calls · Sans = body
- Hairline dividers over boxed cards; no emoji in UI chrome; no "Sovereign"/marketing copy in labels
