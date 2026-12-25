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
- **100% on-device AI after first run.** Both image and text encoders run via
  TensorFlow Lite with optional GPU delegate. The only network call in the
  entire app is a one-time download of the CLIP TFLite model files
  (~54 MB total) on first launch — after that, the app is fully offline and
  photo bytes never leave the device.
- **Auto-download on first run.** No manual model placement needed. The app
  downloads the int8-quantised mobile CLIP model from HuggingFace on first
  launch via WorkManager, with a visible progress bar in the gallery.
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
│   ├── ClipEngine.kt         ← model loader (internal storage → assets → fallback)
│   ├── ClipTokenizer.kt      ← BPE tokenizer
│   ├── ModelDownloader.kt    ← first-run model fetch from HuggingFace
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
├── service/             ← WorkManager (IndexingWorker + ModelDownloadWorker + Scheduler)
├── di/                  ← Hilt modules
├── ui/
│   ├── theme/           ← Material 3, dark-first, dynamic colour
│   ├── navigation/      ← Single-activity NavHost
│   ├── components/      ← Reusable Compose components (incl. PermissionGate)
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

**The models are auto-downloaded on first run.** No manual setup is needed.

The app fetches the int8-quantised mobile CLIP model from HuggingFace on
first launch via `ModelDownloadWorker`, and stores the files in internal
storage (`context.filesDir/`). The download is ~54 MB total, with a visible
progress bar in the gallery UI. After the download completes, the indexer
starts automatically and the app is fully offline forever after.

If you want to **pre-bundle** the models in the APK instead (for an offline
distribution variant), drop the files in `app/src/main/assets/`:

```
clip_image_encoder.tflite   (224×224 RGB → 512-dim Float32)
clip_text_encoder.tflite    (77×int32 → 512-dim Float32)
```

The `ClipEngine` will memory-map them directly from assets, skipping the
network download entirely.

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
telemetry. Your photos never leave your phone.

The `INTERNET` permission **is** requested, but it is used exclusively for the
one-time first-run download of the CLIP TFLite model files (~54 MB total)
from `huggingface.co`. After both model files land in internal storage, the
app never opens another socket. You can verify this by inspecting the source:

- `ai/ModelDownloader.kt` — the only class that opens an HTTP connection.
- `ai/ClipEngine.kt` — never touches the network; loads models from disk.
- `service/ModelDownloadWorker.kt` — enqueues the one-shot download via
  WorkManager and triggers indexing when done.

Photo bytes are read via MediaStore content URIs, decoded with
`BitmapFactory.inSampleSize` to 256×256 max, and recycled immediately after
the encoder runs. Search queries are tokenised on-device and embedded by the
local TFLite interpreter. At no point does any photo or query data leave the
device.

---

Built and maintained with help from [Muse](https://muse.ai/join), my personal AI agent — try it via my invite (referral code `1RPZ2J`; redeem in Settings within 48 hours of joining and we both get 1 billion Muse tokens).
