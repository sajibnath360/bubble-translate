# BubbleTranslate

Translate any selected text, instantly, entirely offline.

BubbleTranslate is an Android app that shows a floating bubble whenever you select text in any app — a browser, email, PDF, chat. Tap the bubble to see the translation in a card, without leaving the current app. All processing runs on-device via ML Kit. No internet required. No data ever leaves your phone.

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
![Min SDK](https://img.shields.io/badge/minSdk-26-green)
![Target SDK](https://img.shields.io/badge/targetSdk-34-green)

---

## Features

- **System-wide** — works in any app: Chrome, WhatsApp, Gmail, PDFs
- **Fully offline** — ML Kit on-device translation, zero cloud calls
- **Non-intrusive** — bubble appears only on text selection, dismisses on tap-outside
- **Privacy-first** — no analytics, no ads, no data collection of any kind
- **Persistent preferences** — remembers your language pair across restarts
- **Open source** — Apache 2.0

---

## Screenshots

_Coming after Phase 2 (overlay service)_

---

## Getting Started

### Prerequisites

- Android Studio (latest stable)
- Min SDK: API 26 (Android 8.0)
- Target SDK: API 34 (Android 14)

### Clone and build

```bash
git clone https://github.com/vipin25/BubbleTranslate.git
cd BubbleTranslate
./gradlew test           # run unit tests
./gradlew assembleDebug  # build debug APK
```

### Permissions required on first launch

BubbleTranslate needs two permissions that cannot be granted at install time:

| Permission | Why it's needed | How to grant |
|---|---|---|
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Draws the floating bubble above all other apps | Settings → Apps → BubbleTranslate → Display over other apps |
| Accessibility Service | Detects text selection events across all apps | Settings → Accessibility → Installed apps → BubbleTranslate → On |

The app explains both permissions with a rationale screen before redirecting you to Settings.

---

## Architecture

```
AccessibilityService
        |
        | TYPE_VIEW_TEXT_SELECTION_CHANGED
        v
  MutableSharedFlow<String>
        |
        | debounce(300ms) + filter(length 2..500)
        v
TranslationViewModel  ──────────────────────────────────┐
        |                                                |
        | StateFlow<TranslationUiState>                  |
        v                                                |
BubbleOverlayService                         TranslationRepository (interface)
(WindowManager + ComposeView)                           |
        |                                                |
        v                                     MlKitTranslationRepository
  BubbleComposable                            (on-device, no network)
  TranslationCard
```

**Rules this codebase enforces:**

- `TranslationViewModel` has zero `android.*` imports — fully unit-testable with plain JUnit
- All Composables are stateless — they accept `UiState` as a parameter, never reference the ViewModel
- `TranslationRepository` is an interface — `FakeTranslationRepository` in tests, `MlKitTranslationRepository` in production
- `BubbleOverlayService` manually sets `ViewTreeLifecycleOwner` on the `ComposeView` — required because there is no Activity context

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Repository pattern |
| Concurrency | Kotlin Coroutines, StateFlow, SharedFlow |
| Translation | Google ML Kit (on-device) |
| Persistence | Jetpack DataStore |
| Testing | JUnit4, coroutines-test, Turbine, MockK |

---

## Project Structure

```
app/src/main/java/com/yourname/bubbletranslate/
├── domain/
│   ├── model/TranslationUiState.kt        # sealed class — 5 states
│   ├── TranslationRepository.kt           # interface
│   └── TranslationViewModel.kt            # StateFlow, debounce, no Android deps
├── data/
│   ├── MlKitTranslationRepository.kt      # production ML Kit impl
│   ├── FakeTranslationRepository.kt       # test double
│   └── PrefsDataStore.kt                  # language pair persistence
├── service/
│   ├── BubbleOverlayService.kt            # WindowManager + ComposeView host
│   ├── OverlayLifecycleOwner.kt           # custom LifecycleOwner for overlay
│   └── TranslationAccessibilityService.kt # text selection → SharedFlow
└── ui/
    ├── bubble/
    │   ├── BubbleComposable.kt            # stateless, routes on UiState
    │   └── TranslationCard.kt             # stateless result card
    ├── settings/SettingsScreen.kt
    └── onboarding/OnboardingScreen.kt
```

---

## Development Phases

| Phase | Scope | Status |
|---|---|---|
| 1 | Domain layer — UiState, Repository interface, ViewModel, unit tests | ✅ Complete |
| 2 | Overlay service skeleton — WindowManager, ComposeView, drag | ✅ Complete |
| 3 | AccessibilityService wiring | 🔄 In progress |
| 4 | ML Kit + DataStore persistence | ⬜ Pending |
| 5 | Permissions, onboarding, Play Store prep | ⬜ Pending |

---

## Known Limitations

- Text selection in apps using custom render pipelines (Flutter apps, some games, React Native) may not fire standard `AccessibilityEvent`s — the bubble will not appear in those apps
- Each ML Kit language model is ~30 MB. Users are prompted to download on Wi-Fi

---

## Contributing

Contributions, issues, and feature requests are welcome.

1. Fork the repo
2. Create a branch: `git checkout -b feat/your-feature`
3. Commit your changes: `git commit -m "feat: describe your change"`
4. Push and open a pull request

Please run `./gradlew test` before opening a PR.

---

## License

[Apache 2.0](LICENSE) — Copyright 2026 Vipin