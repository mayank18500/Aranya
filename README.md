# Aranya

**Aranya** is an offline-first AI travel companion for Android, built with Kotlin and Jetpack Compose. Designed for journeys beyond cellular coverage—mountain passes, forest reserves, and remote trails—Aranya brings together on-device multimodal AI, downloadable vector maps, offline A* navigation, regional field guides, and emergency safety readiness in one privacy-preserving app.

---

## Key Features

### 1. On-Device Multimodal AI Assistant
- **100% Offline Inference:** Powered by Google **LiteRT-LM** (`litertlm-android`) running `.litertlm` weights directly on-device (GPU with OpenCL fallback to multi-threaded CPU)—no cloud API keys or internet required once models are downloaded.
- **Text & Document Intelligence (`Qwen3 0.6B`):** Conversational travel planning, regional guidance, and local Q&A over user-attached `.pdf` and `.txt` files (via `PDFBox-Android`, up to 25 MB / 120 pages).
- **Camera & Photo Understanding (`Gemma 4 E2B`):** Ask questions about trail signs, plants, gear, or landmarks captured via camera or selected from the gallery.
- **In-App Model Manager:** Check device RAM/storage/ABI compatibility, download models in the background via a foreground service (`ModelDownloadService`) with Wi-Fi guardrails, pause/resume/cancel transfers, or delete weights cleanly.

### 2. Offline Vector Maps, Custom Areas & A* Navigation
- **Vector Maps Without Internet:** Built on **MapLibre Android SDK** and **OpenFreeMap** vector tiles with **OpenStreetMap** data.
- **4 Area Selection Modes:**
  1. **State** — Full state boundaries (built-in catalog + online Nominatim boundary lookup).
  2. **City / District** — Urban corridors and regional districts.
  3. **Radius** — Adjustable radius around any tapped coordinate or current GPS location.
  4. **Draw Polygon** — Tap custom vertices directly on the map.
- **3 Download Quality Profiles:**
  - **Standard (`z6–z11`):** Highways, district roads, towns, major waterways, lakes, and park/forest boundaries.
  - **Detailed (`z6–z13`):** Residential streets, walking paths, trekking trails, streams, forests, and landmarks.
  - **Maximum detail (`z7–z14`):** Building footprints, fine footpaths, dense street networks, and full POI labels.
- **Intelligent Estimation & Tile Reuse:** Computes area ($\text{km}^2$), tile count, storage footprint, and cached tile overlap savings against already-installed packages before downloading.
- **Resilient Background Downloads:** Uses a dedicated foreground service (`MapDownloadService`), 16-parallel HTTP connection pooling, background-thread SQLite checkpoints, exponential-backoff retries on transient tile timeouts, and automatic Overpass API mirror rotation.
- **Purely Offline Search & A* Routing:** Searches locally indexed OSM POIs (`OfflineSearchRepository`) and computes offline turn-by-turn routes (`OfflineRoutingRepository`) across **Walk**, **Trek**, **Cycle**, and **Drive** modes. Saved destinations and custom map markers are preserved even if map tile packages are deleted.
- **Play-Services-Free GNSS Positioning:** Tracks live GPS/GNSS coordinates, altitude, bearing, and speed via Android `LocationManager`.

### 3. Guided First-Time Onboarding
- Persistent step-by-step setup (`OnboardingFlow`): **Auth / Guest Mode → Welcome → Language (`English`, `हिन्दी`, `বাংলা`) → Device Compatibility Check → AI Model Setup → Traveller Preferences → Regional Knowledge Packs → Download Manager → Home**.
- Returning users skip directly to the main experience while onboarding progress persists across restarts.

### 4. Regional Field Guides & Safety Hub
- **Travel Packs:** Downloadable regional packs (Himalayas, Western Ghats, Rajasthan, Andaman, and more) organized into modular data components (Maps & navigation, Local knowledge, Language & culture, Safety essentials, Nature guide).
- **Safety & Preparedness:** Interactive pre-trip checklist, emergency contacts, mountain/wildlife hazard protocols, and a multilingual offline emergency phrasebook.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & UI** | Kotlin (`2.4.21`), Jetpack Compose (BOM `2026.02.01`), Material 3 |
| **Build System** | Android Gradle Plugin (`9.5.0`), Gradle Version Catalog, Compile/Target SDK `37`, Min SDK `26`, Java `11` |
| **On-Device AI** | Google LiteRT-LM (`com.google.ai.edge.litertlm:litertlm-android:0.19.1`), PDFBox-Android (`2.0.27.0`) |
| **Maps & Geospatial** | MapLibre GL Android SDK (`13.8.0`), OpenFreeMap vector styles, OSM Overpass & Nominatim APIs |
| **Networking & Storage** | OkHttp (`4.12.0`), Android SQLite (`AranyaMapDatabaseHelper`), `SharedPreferences`, Foreground Services (`dataSync`) |

---

## Project Structure

```text
app/src/main/java/com/example/aranya/
├── AranyaApplication.kt            # Lazy dependency container for repositories & services
├── MainActivity.kt                 # Single-activity Compose host & engine lifecycle cleanup
├── data/
│   ├── maps/                       # MapLibre init, custom area geometry, Overpass/Nominatim clients,
│   │                               # background downloader, SQLite storage, offline search & A* routing
│   ├── model/                      # Domain models for packs, AI models, onboarding, and settings
│   └── repository/                 # LiteRT-LM engine, model downloader, attachment processor,
│                                   # auth, onboarding, compatibility check, travel packs & safety
└── ui/
    ├── components/                 # Shared UI primitives, top/bottom bars, vector icons & dialogs
    ├── maps/                       # ExploreMapScreen, MapLibreComposeView, MapStateController, OfflineMapsScreen
    ├── navigation/                 # Screen routing & 5-tab bottom bar (Home, Explore, Map, Assistant, Safety)
    ├── onboarding/                 # Multi-step onboarding screens, ViewModel & unified download manager
    ├── screens/                    # Home, Explore, Assistant, Safety, PackDetail, OfflineReadiness, Settings
    └── theme/                      # Material 3 color palette, typography & theme definitions

docs/
├── OFFLINE_LLM_GUIDE.md            # LiteRT-LM integration notes, templates, CPU/GPU tuning & adb setup
└── MULTIMODAL_ASSISTANT.md         # Qwen3 + Gemma 4 E2B multimodal & document attachment details
```

---

## Getting Started

### Prerequisites
- **Android Studio** (supporting AGP `9.5.0` and Android SDK `37`)
- **JDK 11+**
- Physical Android device (recommended for on-device LLM inference and GNSS testing) or Android Emulator (API 26+)

### Build & Run Tests
```bash
# Build debug APK and execute JVM unit tests
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

To install onto a connected device:
```bash
./gradlew :app:installDebug
```

### Setting Up AI Models
You can download **Qwen3 0.6B** (~585 MB) and **Gemma 4 E2B** (~2.6 GB) directly inside the app via **Onboarding → AI Model Setup** or **Settings / Offline Readiness → Download Manager**.

For local development without waiting on a mobile download, you can push `.litertlm` files directly via `adb`:
```bash
adb push Qwen3-0.6B.litertlm /data/local/tmp/Qwen3-0.6B.litertlm
adb shell run-as com.example.aranya cp /data/local/tmp/Qwen3-0.6B.litertlm files/
adb shell rm /data/local/tmp/Qwen3-0.6B.litertlm
```

See [docs/OFFLINE_LLM_GUIDE.md](docs/OFFLINE_LLM_GUIDE.md) and [docs/MULTIMODAL_ASSISTANT.md](docs/MULTIMODAL_ASSISTANT.md) for detailed runtime, template, and memory configuration notes.

---

## Permissions

- `INTERNET` & `ACCESS_NETWORK_STATE` — Downloading AI model weights, vector map tiles, and OSM POI/routing packages while online.
- `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION` — Live GPS/GNSS positioning on offline maps.
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `POST_NOTIFICATIONS`, `WAKE_LOCK` — Reliable background model and map downloads with progress notifications.

---

## Attribution

- Map data & POIs © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright) (ODbL)
- Vector tiles & styles via [OpenFreeMap](https://openfreemap.org/)
- On-device inference powered by [Google LiteRT-LM](https://github.com/google-ai-edge/LiteRT-LM) with **Qwen3** and **Gemma 4** models
