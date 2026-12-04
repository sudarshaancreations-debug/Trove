# Trove — AI Lifestyle, Inspiration & Smart Spending Hub

Trove is a native Android app built with Kotlin, Jetpack Compose (Material 3), Firebase Firestore, Google Sign-In (Jetpack Credential Manager), and Firebase AI Logic (Gemini). It captures reels, screenshots, photos, videos, PDFs, voice notes, links, and ideas, automatically organizes them into collections, generates actionable budget-aware plans, and tracks Safe-to-Spend finances with instant bank card discount comparisons.

## Key Features

- **Multimodal Capture & AI Organization**: Share or import Instagram reels/links, screenshots, photos, videos, PDFs/docs, voice dictations, audio files, or text notes. Gemini extracts entities, tags, costs, locations, and assigns smart collections with user-editable review before saving.
- **Collections & Custom Folders**: Pre-configured core folders (Travel, Food & Recipes, Fashion & Shopping, Movies, Street Food) plus custom folders with user-defined AI extraction rules, search, item editing, moving, merging, and category-specific Gemini deep actions.
- **AI Plan Studio & Personal Life Calendar**: Turn saved ideas and Safe-to-Spend limits into structured checklists for Trips, Shopping Lists, Meal Plans, Routines, and Budgets, then save directly to your calendar or planned expenses with automatic time-conflict checks and external calendar export.
- **Safe-to-Spend & Spending Analytics**: Monthly donut chart, strict Planned vs. Actual expense separation, per-category monthly caps, savings goals, AI Smart Expense Allocation, AI Contingency Planner, and privacy-first Instant Card Discount comparisons (bank & variant only — never card numbers, CVV, PIN, or OTP).
- **Editorial Material 3 Experience**: Light, Dark, and System theme switcher, interactive onboarding carousel, responsive `NavigationBar` / `NavigationRail` adaptive layout for phones and tablets, animated transitions, and per-account cloud sync.

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — App entry point, Firebase App Check bootstrap, share intent handling, theme state, and adaptive navigation shell.
- `app/src/main/java/com/example/core/` — Local preferences (`TrovePreferences`), notification channel & reminder helper (`TroveNotificationHelper`).
- `app/src/main/java/com/example/data/model/` — Firestore & domain models (`TroveModels`).
- `app/src/main/java/com/example/data/domain/` — Deterministic Safe-to-Spend, duplicate detection, conflict detection, and instant card discount engine (`FinancialEngine`).
- `app/src/main/java/com/example/data/repository/` — Cloud Firestore CRUD & snapshot streams (`TroveRepository`) and Gemini structured AI pipelines (`GeminiAiService`).
- `app/src/main/java/com/example/ui/theme/` — Material 3 palette, typography (`Playfair Display` + `Plus Jakarta Sans`), `LocalTroveColors`, and adaptive light/dark color tokens.
- `app/src/main/java/com/example/ui/screens/` — Compose screens (`AuthScreen`, `HomeScreen`, `SpendingScreen`, `AddContentScreen`, `CollectionsScreen`, `LifeCalendarScreen`, `ProfileScreen`).
- `app/src/main/java/com/example/ui/viewmodel/` — Reactive MVVM state orchestration (`TroveViewModel`).

## Building & Running

1. Provision Firebase and place the generated `google-services.json` at `app/google-services.json`. Enable Authentication (Google), Firestore, App Check, and Firebase AI Logic. The checked-in app can compile without this file, but cloud sign-in and sync require it.
2. Run a debug build with Gradle:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Run unit & Robolectric tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. Run lint:
   ```bash
   ./gradlew :app:lintDebug
   ```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
