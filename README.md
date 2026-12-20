<div align="center">

# Badlock

Reimagining the Good Lock experience.

A fast, lightweight client for managing Samsung Good Lock modules, built with Jetpack Compose and tuned for smooth performance across Galaxy devices — including mid-range and budget chipsets.

</div>

## Features
- **Liquid Glass UI (Adaptive Quality)**: Real-time frosted glass navigation and top controls with a One UI-inspired dark & light palette. Pick **Lite** (zero blur, max FPS & battery), **Frosted** (smooth default for mid-range phones), or **Full Lens** (AGSL refraction for flagships).
- **Live Automatic App Icons**: Installed modules load their real icons directly from Android `PackageManager` (automatically respecting One UI & Theme Park icon packs). Uninstalled modules use crisp zero-asset gradient vector badges — no manual icon files required.
- **Smart Update Checker**: Checks APKMirror RSS feeds first with an HTML fallback, caches results safely, and avoids locking out failed checks.
- **Instant Cached Startup**: Opens straight from cached module state while syncing in the background.
- **Auto Refresh & Search**: Filters across **All / Installed / Available**, searches globally, and refreshes automatically when modules are installed or updated.
- **Dedicated Updates Hub & Details Sheet**: Shows version diffs, device architecture tips, copyable package names, and one-tap App Info / APKMirror shortcuts.

## Build & Deploy (Local)
Using the included `Makefile` (Windows PowerShell):
- `make deploy` (or `make run`) — builds the R8-minified **release** APK, installs it via `adb`, and launches it
- `make debug` — builds and installs the debug APK
- `make logs` — streams Badlock logcat tags

## Special Thanks
- Samsung Electronics
- APKMirror

## Disclaimer
Badlock is an independent, fan-made project and is not affiliated with, endorsed by, or sponsored by Samsung or APKMirror. All Good Lock module names and trademarks belong to Samsung Electronics Co., Ltd. Version metadata is retrieved from APKMirror.com, and all download links redirect to the official APKMirror pages.

## License
MIT License — see `LICENSE` for details.
