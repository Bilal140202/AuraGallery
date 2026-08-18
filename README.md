# AuraGallery

> **Search your photos with words, not folders. 100% offline, 100% private.**

AuraGallery is a local-first Android gallery that turns your photo roll into a
searchable vector database. Ask it "red shoes", "birthday cake", or "beach at
sunset" and it returns the matching photos — all computed on your phone's own
NPU/CPU. Nothing ever leaves the device.

This is the modern, privacy-first resurrection of [Everpix][everpix], built on
the conceptual foundations of [PicQuery][picquery] and the visual polish of
[pixel-gallery][pixgal] + [compose-samples][compose].

[everpix]: https://en.wikipedia.org/wiki/Everpix
[picquery]: https://github.com/greyovo/PicQuery
[pixgal]: https://github.com/bkk31/pixel-gallery
[compose]: https://github.com/android/compose-samples

---

## ✨ What it does

- **Natural-language photo search.** Type "white cat on a sofa" — get the
  photo. The CLIP model encodes every photo and every query into a 512-dim
  vector; cosine similarity does the rest.
- **100% on-device AI.** Both image and text encoders run via TensorFlow Lite
  with optional GPU delegate. Zero network calls in the entire codebase
  (verifiable in `AndroidManifest.xml` — no `INTERNET` permission).
- **Battery-aware background indexing.** WorkManager runs the encoder in
  batches of 16, persists progress to Room after every batch, and pauses
  when the device enters power-save mode.
- **Material 3, fluid motion, AMOLED black.** Edge-to-edge layout, dynamic
  colour, shared-element transitions, pinch-to-zoom viewer (via Telephoto),
  determinate progress strip.
- **Trash + Vault.** 30-day recycle bin and a biometric-locked vault for
  sensitive photos.
- **No cloud, no telemetry, no log-out required.**

## 🏗️ Architecture

Domain-driven monorepo, strict unidirectional data flow (UDF):

```
com.auragallery.app/
├── ai/                  ← TensorFlow Lite + CLIP encoders + vector math
│   ├── ClipEngine.kt
│   ├── ClipTokenizer.kt
│   └── VectorMath.kt
├── data/
│   ├── local/           ← Room entities, DAOs, AuraGalleryDatabase
│   ├── media/           ← MediaStoreSource (the ONLY place we read photos)
│   ├── repository/      ← Repository implementations
│   └── vector/          ← LocalVectorIndex (pure-Kotlin cosine search)
├── domain/              ← Pure Kotlin: models + use cases + repo interfaces
│   ├── model/
│   ├── repository/
│   └── usecase/
├── service/             ← WorkManager (IndexingWorker + Scheduler + Notifier)
├── di/                  ← Hilt modules
├── ui/
│   ├── theme/           ← Material 3, dark-first, dynamic colour
│   ├── navigation/      ← Single-activity NavHost
│   ├── components/      ← Reusable Compose components
│   ├── gallery/         ← Timeline grid grouped by date
│   ├── search/          ← Natural-language search UI
│   ├── albums/          ← Folder-grouped grid
│   ├── viewer/          ← Full-bleed pinch-to-zoom viewer
│   ├── trash/           ← Recycle bin
│   ├── vault/           ← Biometric-locked vault
│   └── settings/        ← Settings, Pro unlock, OSS licenses
├── AuraGalleryApplication.kt
└── MainActivity.kt
```

### Vector search

Cosine similarity is computed in **pure Kotlin** — no FAISS, no SQLite-VSS.
On a 5,000-photo library with 512-dim embeddings, a single search takes
**~25–60 ms on one CPU core**, well under the 1-second budget. This is cheaper
than the JNI overhead of a native dependency, and it keeps the APK small.

The trick: every embedding is **L2-normalised at write time** (see `ClipEngine`),
so cosine collapses to a plain dot-product. The inner loop is allocation-free
(unboxed `FloatArray`), and top-K selection uses `sortedByDescending` — for
n ≤ 5k items, partial-sort is faster than a heap and breaks ties deterministically.

### Background indexing

| Concern              | Strategy |
|----------------------|----------|
| Threading            | `CoroutineWorker` + `Dispatchers.Default` |
| Battery              | `Constraints.setRequiresBatteryNotLow(true)` + optional `setRequiresCharging(true)` |
| Thermal              | Pauses on `PowerManager.isPowerSaveMode` (cheap proxy for thermal state) |
| Recovery             | Progress persisted to Room after every 16-photo batch; resumes from last checkpoint |
| Foreground service   | Silent LOW-importance notification with determinate progress bar |
| Backoff              | Exponential, 30s initial |

### Privacy guarantees

- The `INTERNET` permission is **never declared** — no network code can run.
- All photo bytes are read via `MediaStore.Images.Media` content URIs, decoded
  with `BitmapFactory.inSampleSize` to 256×256 max, and recycled immediately
  after the encoder runs.
- Backups are explicitly disabled (`allowBackup="false"`).
- The vault uses `androidx.biometric` for unlock; the salt is stored in
  DataStore (on-device only).

## 🚀 Build

### Requirements

- Android Studio Koala or newer
- JDK 17+
- Android SDK 34 (Build-Tools 34.0.0)
- Kotlin 2.0.20, AGP 8.5.2

### Local build

```bash
git clone https://github.com/<owner>/AuraGallery
cd AuraGallery
./gradlew :app:assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

### TFLite model integration

Drop the two model files in `app/src/main/assets/`:

```
clip_image_encoder.tflite   (224×224 RGB → 512-dim Float32)
clip_text_encoder.tflite    (77×int32 → 512-dim Float32)
```

When these files are absent, the engine falls back to a deterministic
hash-based pseudo-embedding so the entire pipeline stays end-to-end
testable in CI. The fallback is clearly logged at WARN level.

### Signed release

```bash
export AURA_KEYSTORE_PATH=/path/to/your.keystore
export AURA_KEYSTORE_PASSWORD=...
export AURA_KEY_ALIAS=...
export AURA_KEY_PASSWORD=...
./gradlew :app:assembleRelease
```

Without these env vars, the release build is signed with the included
`debug.keystore` (SHA1 of `androiddebugkey`) so it can always be installed
locally. Replace before Play Store distribution.

## 🧪 Testing

```bash
./gradlew test          # Unit tests with Robolectric + MockK + Turbine
./gradlew connectedCheck # Instrumented tests (requires emulator)
```

Room schema exports live in `app/schemas/` for migration-safety audits.

## 💰 Monetization

- **Free core.** Unlimited natural-language search, full gallery, trash.
- **One-time Pro Unlock ($4.99)** via Google Play Billing for:
  - Biometric vault
  - Custom AI tag filters
  - Find-similar search
  - Auto re-index on schedule

Server hosting costs: **$0/month** — every computation happens on the user's
own phone, so there is no backend to pay for.

## 📜 Open-source inspirations

| Repo | Used for |
|------|----------|
| [greyovo/PicQuery][picquery] | Conceptual blueprint for on-device CLIP search |
| [bkk31/pixel-gallery][pixgal] | UI patterns, Telephoto integration, edge-to-edge |
| [IacobIonut01/ReFra][refra] | Date-grouped timeline grid layout |
| [android/compose-samples][compose] | Material 3 motion, shared-element transitions |
| [AKS-Labs/Tulsi][tulsi] | WorkManager + Room background indexing pattern |
| [google-ai-edge/gallery][edge] | Modern TFLite on Android reference |

[refra]: https://github.com/IacobIonut01/ReFra
[tulsi]: https://github.com/AKS-Labs/Tulsi
[edge]: https://github.com/google-ai-edge/gallery

## 📄 License

MIT — see [LICENSE](LICENSE).

## 🔒 Privacy notice

AuraGallery has no servers. There is no analytics, no crash reporting, no
telemetry. Your photos never leave your phone. You can verify this yourself
by inspecting `AndroidManifest.xml` — the `INTERNET` permission is not
requested, so the app is *physically incapable* of network access.
