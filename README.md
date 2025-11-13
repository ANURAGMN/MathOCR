# EduAppOCR

A compact Android app (Kotlin/Java, Jetpack Compose, Room) for extracting text and math from images using on-device ML Kit with Cloudflare AI fallback. 
Integrated features: database tables for ads analytics, scans and app usage; screens for Math OCR, Text OCR and History; ad-driven free OCR gating and history management.

## Key Features
- Math and Text OCR (camera or gallery)
- Cloudflare AI vision fallback plus on-device ML Kit
- Local storage of scans
- Ads analytics
- Usage/session tracking (daily aggregation)
- View/delete saved scans with dialog viewer

## Database (Room) - Tables overview
- `ads_analytics` (AdsAnalytics)
  - id, totalWatchTimeMillis, totalAdsCount, freeOcrRemaining
- `scans` (ScanEntry)
  - id, imageName, imagePath, resultText, timestamp, tag
- `app_usage` (AppUsage)
  - id, date, appOpenedCount, appClosedCount, activeSessionTime, passiveSessionTime

## Core Components
- `ImageProcessor` — orchestrates CloudflareAI call, falls back to on-device OCR.
- `CloudflareAI` — HTTP client to Cloudflare AI vision model (uses `BuildConfig` tokens).
- `AdsRepository` / `AdsAnalyticsDao` — award/consume free OCR credits by watch time.
- `ScanRepository` / `ScanDao` — save/delete compressed images + metadata.
- `SessionManager` — lifecycle observer to aggregate daily usage via `AppUsageRepository`.
- `InterstitialAdHandler` — Compose integration to load/show interstitials and notify ViewModel.

## UI Screens
- `MathOCRScreen` — camera/gallery, show image, extract math, show result, triggers ads flow.
- `TextOCRScreen` — similar for text extraction with ML Kit decoder helpers.
- `HistoryScreen` — list saved scans, open `ScanViewerDialog` (view/delete).
- `ScanViewerDialog` — image + metadata + selectable recognized text.
  
## Setup & Run
1. Clone and open in Android Studio
2. Add Cloudflare credentials to `local.properties` or `BuildConfig`:
   - `CLOUDFLARE_AI_TOKEN`
   - `CLOUDFLARE_ACCOUNT_ID`
3. Ensure Google Mobile Ads SDK configured (Ad unit in `InterstitialAdHandler`).
4. Build & run: `./gradlew assembleDebug` or run from IDE.
5. Grant camera/storage permissions at runtime when prompted.

## Notes & Tips
- Images saved under app files/\images; scans compressed for storage.
- Room DB versioning uses `fallbackToDestructiveMigration(false)` — plan migrations if schema changes.
- Privacy: OCR text and images are stored locally; Cloudflare AI calls send image base64 — secure tokens required.
- If target SDK layout issues, prefer `LocalWindowInfo.containerSize` via `LocalDensity` over `Configuration.screenHeightDp`.
