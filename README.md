<div align="center">

# Open Gallery

**An open-source, privacy-first Samsung One UI 9 Android gallery wired to [System Intelligence](https://github.com/Nessuno6/system-intelligence).**

*An unofficial fork of [Photon Gallery](https://github.com/Bn5prS/Photon_Gallery) by [Bn5prS](https://github.com/Bn5prS), redesigned from the ground up in One UI 9 with [oneui-icons](https://github.com/thatjoshguy67/oneui-icons) and integrated with on-device NPU indexing.*

<br/>

[![Latest Release](https://img.shields.io/github/v/release/Nessuno6/OpenGallery?style=for-the-badge&color=387AFF)](https://github.com/Nessuno6/OpenGallery/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-25B871?style=for-the-badge)](LICENSE)
[![Android 12+](https://img.shields.io/badge/Android-12%2B%20(API%2031–37)-17171A?style=for-the-badge)](https://developer.android.com)
[![One UI 9](https://img.shields.io/badge/Design-One%20UI%209-387AFF?style=for-the-badge)](https://github.com/Nessuno6/oneui-design-skill)

<br/>

[**Download Latest APK →**](https://github.com/Nessuno6/OpenGallery/releases/latest)

</div>

---

## What's Different in This Fork

Open Gallery starts from the rock-solid media engine of **Photon Gallery** (Room + MediaStore sync, Ultra HDR, RAW/DNG decoding, burst stacks, Private Vault, Duplicate Cleaner, Photo Editor, Video Trimmer, Stitch, Collage) and transforms both the **interface** and the **AI architecture**:

### Samsung One UI 9 Design System
- **Strict Samsung One UI 9 Visuals**: Neutral Samsung gray surfaces (`#F3F3F5` / `#FCFCFF` light; true-black `#010102` / `#17171A` dark), `#387AFF` / `#528BFF` accent, flat `26dp` cards, `999dp` capsules, on-device `OneUISans-VF` variable typography, and 120Hz touch-boosted rendering — with Material 3 Expressive chrome and dynamic surface tinting completely removed.
- **Glass Chrome & Progressive Edge Veils**: Powered by Haze (`1.7.3`) backdrop blur (`24dp`) with top (`statusBar + 35dp`) and bottom (`117dp`) progressive edge veils over full-bleed photo grids.
- **One UI 9 Gallery Navigation**:
  - **Phone (`<600dp`)**: Floating `56dp` glass bottom pill (**Pictures · Albums · Collections · Menu**) with mandatory 350ms semantic tab-icon micro-animations and recoil press feedback, floating `4×2` circular-button **Menu** modal sheet, top-right **Search** / actions glass pill, and floating `40dp` **Go-to-Top** button.
  - **Tablet / Large Screen (`≥600dp`)**: Floating `26dp`-radius collapsible left navigation drawer (`~292dp` ↔ `72dp` icon rail) with expandable Albums sub-list and a **floating left-anchored `26dp` Gallery settings panel** over the live Gallery canvas.
  - **Android 16/17 Adaptive Resizability**: Zero orientation or aspect-ratio locks across the entire manifest (`resizeableActivity="true"`), automatic hero collapse on short landscape windows (`<480dp`), and full multi-window / DeX support.
- **Authentic One UI Icons**: Uses official-style Samsung One UI vector icons from [`thatjoshguy67/oneui-icons`](https://github.com/thatjoshguy67/oneui-icons).
- **Decelerate-Dominant Motion**: Samsung's decoded `CubicBezierEasing(0.22, 0.25, 0, 1)` default / `(0.22, 0.5, 0, 1)` 450ms page push / 400ms pop transitions and press recoil (`0.96` / `0.98` / `0.99`) across every interactive element.

### Deep [System Intelligence](https://github.com/Nessuno6/system-intelligence) Integration
Instead of downloading duplicate AI model packs or draining daytime battery inside the gallery app, Open Gallery connects over a Zero-Trust `ContentProvider` (`com.nessuno6.systemintelligence.provider`) guarded by the `ACCESS_INDEXED_FILES` runtime permission and System Intelligence's per-app **Connected Apps** allowlist:

- **Unified NPU Semantic + OCR Search**: Queries System Intelligence's nighttime-indexed `EmbeddingGemma` (AICore NPU) vectors, PP-OCRv5 text index, and FTS5 BM25 index right alongside instant local filename/date/album/EXIF filters — complete with `NPU`, `OCR`, and `AI + OCR` badges and highlighted OCR snippets inside the thumb-zone iridescent Search capsule.
- **Zero Duplicate Face Scanning (ArcFace People Graph)**: Reads System Intelligence's 512-d ArcFace People clusters, upright-cropped portrait avatars (`content://.../person_avatar/<id>`), and photo links directly, and routes person renames, merges, and hide actions back to System Intelligence (automatically syncing across paired devices via Better Ecosystem Services).
- **Ask System Intelligence & Photo Descriptions**: In the full-screen Photo Viewer (`DetailScreen`) and EXIF sheet, inspect AI photo descriptions and copyable indexed OCR text, or tap the Galaxy AI sparkle action to ask questions about any photo via System Intelligence's local AICore Gemini Nano, charging peer VLM offload, or opt-in Cloud Gemini broker.
- **Zero Bloat Onboarding**: Removes Photon Gallery's 4-step local OCR/Face model-download wizard and automatically pauses redundant local background AI workers when System Intelligence is connected (with seamless standalone local fallback if System Intelligence is not installed).

### In-App Auto-Updates
- Checks [`Nessuno6/OpenGallery` GitHub Releases](https://github.com/Nessuno6/OpenGallery/releases) every **24 hours** via `WorkManager` (plus a manual **Check for updates** option in **Gallery settings → About Open Gallery**), shows release notes in a One UI 9 dialog, and downloads + installs the matching ABI APK via `FileProvider`.

---

## Core Gallery Features (Inherited from Photon Gallery)

- **Pictures Timeline**: Full-bleed edge-to-edge photo & video grid (pinch-to-zoom columns, burst photo stacks, inline date + city headers, sticky date capsule, fast scroller).
- **Albums & Collections**: 5:6 portrait album cards, smart `Recent` / `Favorites` covers, Memories / Stories, Screenshots quick filters, People, Places (OpenStreetMap), Documents, Videos, and folder exclusions.
- **Viewer & Video Player**: Edge-to-edge deep zoom, Ultra HDR support, filmstrip scrubber, Motion Photos, 360° Photo Spheres, Subject Cutout, QR/barcode link pills, EXIF metadata viewer & stripper, and Media3/ExoPlayer playback.
- **Creative & Utility Tools**: True-black One UI Photo Editor (adjustments, filters, crop, markup & redaction), Video Trimmer, Video Frame Extractor, Collage, Photo Stitch, Perceptual Duplicate Cleaner, Trash with retention tracking, and Biometric/PIN-locked Private Vault.

---

## Setup with System Intelligence

1. Install **Open Gallery** (`com.nessuno6.opengallery`) from [GitHub Releases](https://github.com/Nessuno6/OpenGallery/releases/latest) (installs side-by-side with upstream Photon Gallery).
2. Install [**System Intelligence**](https://github.com/Nessuno6/system-intelligence) (for direct ArcFace People clusters & avatars, use commit `6d55b3e` or newer).
3. In Open Gallery, open **Gallery settings → System Intelligence**:
   - Grant the **`Access indexed files`** runtime permission.
   - Tap **Open System Intelligence** and approve **Open Gallery** under **Connected Apps** (and unlock external access if locked).
4. Semantic NPU search, OCR text search, AI photo summaries, Ask AI, and People clusters will activate automatically.

---

## Permissions & Privacy

Open Gallery contains **no ads, no analytics, and no telemetry**.

| Permission | Purpose |
|---|---|
| `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` / `ACCESS_MEDIA_LOCATION` | Display local photos/videos and read EXIF GPS metadata. |
| `MANAGE_EXTERNAL_STORAGE` *(optional)* | Move, rename, delete across albums/SD cards, and lock items in Private Vault. |
| `com.nessuno6.systemintelligence.permission.ACCESS_INDEXED_FILES` *(optional)* | Query your local System Intelligence index, People graph, and on-device AI broker. |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Check `Nessuno6/OpenGallery` GitHub Releases for updates and load optional OpenStreetMap tiles. |
| `REQUEST_INSTALL_PACKAGES` | Install downloaded APK updates from GitHub Releases after confirmation. |
| `USE_BIOMETRIC` / `POST_NOTIFICATIONS` | Unlock Private Vault / App Lock and display update/indexing notifications. |

---

## Building from Source

### Prerequisites
- JDK 17+ and Android SDK (API 37 / `compileSdk = 37`, `minSdk = 31`)
- Set `ANDROID_HOME` (or `sdk.dir` in `local.properties`)

```bash
git clone https://github.com/Nessuno6/OpenGallery.git
cd OpenGallery

# Run unit tests
./gradlew testDebugUnitTest

# Build arm64-v8a debug or release APK
./gradlew assembleDebug -PabiOnly=arm64-v8a
./gradlew assembleRelease -PabiOnly=arm64-v8a
```

---

## Attribution & License

This project is an **unofficial fork** of [**Photon Gallery**](https://github.com/Bn5prS/Photon_Gallery) by **Bn5prS**:

> Photon Gallery  
> Copyright (C) 2024–2026 Bn5prS (`https://github.com/Bn5prS/Photon_Gallery`)

Licensed under the **GNU General Public License v3.0 (GPL-3.0)** with the original Section 7 terms preserved — see [LICENSE](LICENSE) for full details.

### Additional Credits
- [**Bn5prS / Photon_Gallery**](https://github.com/Bn5prS/Photon_Gallery) — Original gallery engine, Room/MediaStore pipeline, editor, decoder, and vault architecture.
- [**thatjoshguy67 / oneui-icons**](https://github.com/thatjoshguy67/oneui-icons) — Official-style Samsung One UI icon set (MIT License).
- [**Nessuno6 / oneui-design-skill**](https://github.com/Nessuno6/oneui-design-skill) — Measured & decoded Samsung One UI 9 design system specifications (MIT License).
- [**chrisbanes / haze**](https://github.com/chrisbanes/haze) — Real-time Jetpack Compose backdrop blur and progressive edge veils (Apache-2.0).
- [**Nessuno6 / system-intelligence**](https://github.com/Nessuno6/system-intelligence) — Unified on-device nighttime & charging NPU indexing service.

*Samsung, Galaxy, and One UI are trademarks of Samsung Electronics Co., Ltd. This is an independent open-source project with no affiliation with or endorsement by Samsung.*
