# BubbleTranslate

# BubbleTranslate

**[▶ Live Demo](https://vipinthakur25.github.io/bubble-translate/)**

Translate any selected text and detect phishing links — instantly, entirely offline.

BubbleTranslate is an Android app that shows a floating bubble whenever you select text in any app. Tap it to translate, or select a URL to instantly check if it's a phishing link. All processing runs on-device. No internet required. No data ever leaves your phone.

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
![Min SDK](https://img.shields.io/badge/minSdk-26-green)
![Target SDK](https://img.shields.io/badge/targetSdk-34-green)
![Version](https://img.shields.io/badge/version-2.0.0-blue)

---

## Features

- **System-wide translation** — works in any app: Chrome, WhatsApp, Gmail, PDFs
- **LinkShield** — select any URL to instantly check for phishing, typosquatting, and suspicious patterns
- **Text selection menu** — "Translate" and "Check Link" appear in Android's native text overflow menu, no Accessibility permission needed for this entry point
- **Fully offline** — ML Kit on-device translation + heuristic link detection, zero cloud calls
- **Non-intrusive** — bubble appears only when you select text, dismisses on tap-outside
- **Privacy-first** — no analytics, no ads, no data collection of any kind
- **Persistent preferences** — remembers your language pair across restarts
- **Open source** — Apache 2.0

---

## How it works

### Translation
Select any text in any app → bubble appears → tap to see instant translation → language picker to switch target language.

### LinkShield (phishing detection)
Select any URL → bubble shows shield icon → verdict card appears in under 500 ms:

| Verdict | Meaning | Action |
|---|---|---|
| ✅ SAFE | No risk signals detected | Open freely |
| ⚠️ SUSPICIOUS | One or more medium-risk signals | Open with caution |
| 🚫 PHISHING | Two or more high-risk signals | Blocked — second confirmation required |

**Detection signals (all offline):** typosquatting · HTTP-only · IP address as host · suspicious TLD · excessive subdomains · brand keyword in non-brand domain · long URL · URL shortener · punycode/homograph domain

### Text selection menu
Both features also appear in Android's native "More" overflow menu when you select text — no Accessibility permission needed for this entry point.

---

## Getting Started

### Prerequisites

- Android Studio (latest stable)
- Min SDK: API 26 (Android 8.0)
- Target SDK: API 34 (Android 14)

### Clone and build

```bash
git clone https://github.com/vipinthakur25/bubble-translate.git
cd bubble-translate
./gradlew test           # run unit tests
./gradlew assembleDebug  # build debug APK
```

### Permissions required on first launch

BubbleTranslate needs two permissions that cannot be granted at install time:

| Permission | Why it's needed | How to grant |
|---|---|---|
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Draws the floating bubble above all other apps | Settings → Apps → BubbleTranslate → Display over other apps |
| Accessibility Service | Detects text selection events across all apps | Settings → Accessibility → Installed apps → BubbleTranslate → On |

The app explains both permissions with a rationale screen before redirecting you to Settings. The text selection menu ("Translate" / "Check Link") works without Accessibility permission.

---

## Architecture

```
Text selected in any app
         │
         ├─── AccessibilityService ──────────────────────────┐
         │    TYPE_VIEW_TEXT_SELECTION_CHANGED                │
         │                                                    │
         └─── ProcessTextActivity (PROCESS_TEXT menu) ───────┤
              "Translate" or "Check Link" tapped              │
                                                              │
                                            MutableSharedFlow<String>
                                                              │
                                          debounce(300ms) + isUrl() check
                                                    ┌─────────┴──────────┐
                                                    │                    │
                                               plain text              URL
                                                    │                    │
                                         TranslationRepository   LinkCheckRepository
                                         (ML Kit, on-device)    (Heuristic engine)
                                                    │                    │
                                                    └─────────┬──────────┘
                                                              │
                                              StateFlow<TranslationUiState>
                                                              │
                                                  BubbleOverlayService
                                                (WindowManager + ComposeView)
                                                              │
                                               ┌─────────────┴──────────────┐
                                               │                            │
                                        TranslationCard              LinkShieldCard
                                        (translate result)    (SAFE / SUSPICIOUS / PHISHING)
```

**Architecture rules this codebase enforces:**

- `TranslationViewModel` has zero `android.*` imports — fully unit-testable with plain JUnit
- All Composables are stateless — they accept `UiState` as a parameter, never reference ViewModel directly
- `TranslationRepository` and `LinkCheckRepository` are interfaces — Fake impls in tests, real impls injected
- `BubbleOverlayService` manually sets `ViewTreeLifecycleOwner` on the `ComposeView` — required because there is no Activity context
- URL routing decided in `ViewModel.isUrl()` — plain text goes to translation, `https://` URLs go to link checking

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Repository pattern |
| Concurrency | Kotlin Coroutines, StateFlow, SharedFlow |
| Translation | Google ML Kit (on-device) |
| Link detection | Custom heuristic engine (offline, 9 signals) |
| Persistence | Jetpack DataStore |
| Testing | JUnit4, coroutines-test, Turbine, MockK |

---

## Project Structure

```
app/src/main/java/com/vipinthakur/bubbletranslate/
├── domain/
│   ├── model/
│   │   ├── TranslationUiState.kt   # sealed class — 9 states (translation + link)
│   │   └── LinkCheckResult.kt      # RiskSignal, Weight, Verdict, SignalType
│   ├── TranslationRepository.kt    # translation interface
│   ├── LinkCheckRepository.kt      # link check interface
│   └── TranslationViewModel.kt     # URL routing, debounce, StateFlow
├── data/
│   ├── MlKitTranslationRepository.kt       # ML Kit production impl
│   ├── HeuristicLinkCheckRepository.kt     # 9-signal offline detection engine
│   ├── FakeTranslationRepository.kt        # test double
│   ├── FakeLinkCheckRepository.kt          # test double
│   └── PrefsDataStore.kt                   # language pair persistence
├── service/
│   ├── BubbleOverlayService.kt             # WindowManager + ComposeView host
│   ├── OverlayLifecycleOwner.kt            # custom LifecycleOwner for overlay
│   └── TranslationAccessibilityService.kt  # text selection → SharedFlow
└── ui/
    ├── ProcessTextActivity.kt              # PROCESS_TEXT menu entry point
    ├── bubble/
    │   ├── BubbleComposable.kt             # stateless, routes all UiState variants
    │   ├── TranslationCard.kt              # stateless translation result card
    │   └── LinkShieldCard.kt               # stateless link verdict card (3 states)
    ├── settings/SettingsScreen.kt
    └── onboarding/OnboardingScreen.kt
```

---

## Development History

| Phase | Scope | Status |
|---|---|---|
| 1 | Domain layer — UiState, Repository interface, ViewModel, unit tests | ✅ Complete |
| 2 | Overlay service skeleton — WindowManager, ComposeView, drag | ✅ Complete |
| 3 | AccessibilityService wiring | ✅ Complete |
| 4 | ML Kit + DataStore persistence | ✅ Complete |
| 5 | Permissions, onboarding, Play Store prep | ✅ Complete |
| A | PROCESS_TEXT menu — Translate + Check Link | ✅ Complete |
| B | URL detection + ViewModel routing | ✅ Complete |
| C | LinkShield domain models + Repository | ✅ Complete |
| D | Heuristic engine (9 signals) | ✅ Complete |
| E | LinkShieldCard composable | ✅ Complete |
| F | Tests + V2 regression | ✅ Complete |

---

## Known Limitations

- Text selection in apps using custom render pipelines (Flutter apps, some games, React Native) may not fire standard `AccessibilityEvent`s — use the text selection menu ("More → Translate") as a fallback in those apps
- Each ML Kit language model is ~30 MB — users are prompted to download on Wi-Fi
- LinkShield offline detection uses heuristics and a bundled blocklist — it does not guarantee 100% accuracy. An optional Safe Browsing API integration is planned for a future release
- URL shorteners (bit.ly, t.co) are flagged as LOW risk since the destination cannot be verified offline

---

## Contributing

Contributions, issues, and feature requests are welcome.

1. Fork the repo
2. Create a branch: `git checkout -b feat/your-feature`
3. Commit your changes: `git commit -m "feat: describe your change"`
4. Push and open a pull request

Please run `./gradlew test` before opening a PR. All existing tests must pass.

---

## License

[Apache 2.0](LICENSE) — Copyright 2026 Vipin