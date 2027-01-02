# Glass QS (`com.android.glassui.qs`)

[![Version](https://img.shields.io/badge/version-v4.5-0A84FF?style=flat-square)](https://github.com/dhirendrabhatta29-lab/ColorGlassQS-standalone/releases/tag/v4.5)
[![Platform](https://img.shields.io/badge/Android-13%2B%20(One%20UI%208)-34C759?style=flat-square)](https://github.com/dhirendrabhatta29-lab/ColorGlassQS-standalone)
[![Xposed](https://img.shields.io/badge/Xposed-libxposed%20API%20101--102-AF52DE?style=flat-square)](https://github.com/dhirendrabhatta29-lab/ColorGlassQS-standalone)
[![Build](https://img.shields.io/badge/Build-Single--DEX%20R8-FF9500?style=flat-square)](https://github.com/dhirendrabhatta29-lab/ColorGlassQS-standalone)

Standalone **LSPosed / Vector (libxposed API 101–102)** System UI module and Jetpack Compose companion app for Samsung One UI. It replaces Quick Settings, notification cards, volume/brightness sheets, and status bar icons with AGSL optical glass shaders, separate portrait/landscape layouts, and progressive swipe haptics.

> **Project status & handoff:** Samsung's December security patch locked temporary root on the author's Galaxy S23, so active on-device development and testing are paused. This repository contains a cleaned-up copy of the `v4.5` source tree (without leftover decompiled scratch files or build artifacts) so others can fork, maintain, or extend it.

---

## Screenshots (v4.5)

| Portrait Quick Settings | Portrait Notifications | Landscape Quick Settings |
| :---: | :---: | :---: |
| ![Portrait Quick Settings](screenshots/qs_v45.png) | ![Portrait Notifications](screenshots/notif_v45.png) | ![Landscape Quick Settings](screenshots/qs_landscape.png) |

| Companion App — Style | Companion App — Icons | Volume Popup (ColorOS 17) | Brightness Popup |
| :---: | :---: | :---: | :---: |
| ![Style Tab](screenshots/m3_style.png) | ![Icons Tab](screenshots/m3_icons.png) | ![Volume Popup](screenshots/verify_volume_popup.png) | ![Brightness Popup](screenshots/verify_brightness_popup.png) |

---

## Features

### Optical Glass & Shaders
- **Three glass materials:** `Liquid` (refractive AGSL `RuntimeShader` with specular edge), `Plain Minimal` (flat surface with optional glass border), and `Glass Outline` (dark clear tint with luminous rim).
- **10 one-tap presets** plus granular tuning for tint, edge shine, rim width, edge glow, frost/diffusion, colour strength, and thickness/depth.
- **Cached live blur:** `GpuBlur` caches `RenderEffect` across frames when radius is unchanged. `Glass.prewarm()` runs a tiny `1x1` `RuntimeShader` pass shortly after System UI startup (`Start.java`) to avoid cold-open shader stutter.
- **Unified corner radius (`0–48 dp`):** Scales QS tiles, the QS music tile (`Panel$Media`) and its expanded popup (`Panel$Player`), volume/brightness sliders (via proportional scaling), popup action buttons, and notification cards together—including `0 dp` for sharp rectangles.

### Quick Settings & Popups
- **ColorOS 17–style long-press popups:** Long-pressing the volume or brightness slider opens a blurred multi-slider/control sheet with matching corner radius, DND toggle, earbuds ANC/app shortcut (configurable target package), and redesigned speaker/mute icons (`ModernSpeakerDrawable`).
- **Wide pill tiles:** Optional wide Wi-Fi, Bluetooth, and Mobile Data pills with split interactions—tap the icon button to toggle immediately, tap the label area for the inline sheet, or long-press an already-wide tile to jump straight to system settings.
- **App launch on long-press:** Long-pressing non-popup tiles opens the corresponding app instead of App Info (`TileLongPressHelper.java`).
- **Separate Portrait & Landscape layouts:** `FreeformLayoutHelper` and `LandscapeHelper` store independent tile arrangements, row counts, and wide-pill toggles for portrait and 2-pane landscape.

### Notifications, Status Bar & Motion
- **Independent notification glass:** Optionally use a separate glass look, tint, shine, refraction, and clock-to-first-notification gap for the notification shade (`NotifCards`, `NotifLayout`, `NotificationFooterClip`).
- **Static status bar & single-surface glide:** `StatusBarTransitionHelper` keeps status bar icons aligned without horizontal or vertical drift during pull-down, while `FluidMotion` and `PanelRuntimePatches` drive a single-surface Control Centre glide without first-open slider spring jumps.
- **Critically-damped panel swipe & haptics:** `SideSlide` uses critically-damped springs (`bounce = 0.0f`) scaled by swipe speed, paired with `NotifSwipeHaptics` (progressive `PRIMITIVE_LOW_TICK` → `PRIMITIVE_CLICK` → `PRIMITIVE_THUD` on dismiss) and `TouchHaptics`. Panel swiping can also be disabled in Developer Settings.

### Status Bar Icons & Battery FX (GlyphBar)
- **Custom status bar icon packs:** Replace Signal, Wi-Fi, 5G, 4G/LTE, and System status icons via `dev.colorcc.glyphbar` with independent per-category size sliders (`70%–130%`) and a live status bar preview in the companion app.
- **Battery & charging indicators:** Custom battery glyph (`PercentText` / `GlyphBattery`), full-charge and battery-protection indicators, charging chip, and charging ripple (`GlyphRippleView`).

### Companion App (`LiquidQsActivity.kt`)
- Material 3 4-tab layout (`Style`, `Layout`, `Notifs`, `Icons`) over a live home wallpaper backdrop (`WallpaperBackdrop.kt`).
- **System & Developer Settings:** Tap the app version in the top bar to reveal animation/swipe tuning; open the System page for the GitHub update checker, diagnostic logcat exporter, and one-tap System UI restart.

---

## How the Hybrid Build Works

This project combines clean Java/Kotlin sources with pre-extracted runtime DEX jars patched at build time via ObjectWeb ASM:

```text
ColorGlassQS-standalone/
├── screenshots/                                   # Curated v4.5 screenshots
├── tools/
│   └── RemoveGlassFoldersAndDynamicIsland.java    # ASM bytecode injector & feature stripper
└── GlassUI-decompiled/
    ├── build.gradle                               # AGP 9.3.1 / Kotlin 2.3.21 / Compose
    └── app/
        ├── build.gradle                           # Single-DEX R8 + compileRuntimeReplacements + stripRemovedFeatures
        ├── proguard-rules.pro                     # Shrink-only R8 rules for libxposed / Vector
        ├── libs/
        │   ├── glassui-classes.dex.jar
        │   ├── glassui-classes2-nor8tag.jar
        │   ├── glassui-classes3.dex.jar
        │   └── xposed-api-82.jar
        ├── src/
        │   ├── main/
        │   │   ├── AndroidManifest.xml
        │   │   ├── META-INF/xposed/               # libxposed API 101–102 scope (com.android.systemui)
        │   │   └── java/dev/colorcc/
        │   │       ├── app/                       # Compose UI, QsStoreBridge, SystemTools
        │   │       └── glyphbar/                  # Status bar icon & battery hooks
        │   ├── stubs/                             # Compile-only CompositionSamplingListener stub
        │   └── rebuilt/java/                      # Clean Java overrides injected into runtime jars
        │       ├── kr/sampple/glasspanel/hook/GlassModule.java
        │       └── dev/colorcc/
        │           ├── PanelRuntimePatches.java   # Core runtime Xposed hooks & ColorOS 17 popups
        │           ├── Glass.java / GlassEffects.java / GpuBlur.java / Palette.java / TouchLight.java
        │           ├── FreeformLayoutHelper.java / LandscapeHelper.java / HeaderLayoutHelper.java
        │           ├── StatusBarTransitionHelper.java / TileLongPressHelper.java / WideTileTextPopup.java
        │           ├── SideSlide.java / PageSwipe.java / SheetPopupMotion.java
        │           ├── NotificationFooterClip.java / NotifCards.java / NotifLayout.java
        │           ├── feedback/ (TouchHaptics.java, NotifSwipeHaptics.java)
        │           ├── settings/ControlSettings.java / app/CcStore.java
        │           └── unified/ (Start.java, Control.java, FluidMotion.java, WallpaperBlur.java, NotificationBlurFix.java)
```

During `:app:assembleRelease`:
1. `compileRuntimeReplacements` compiles the Java files in `app/src/rebuilt/java/` against `libs/*.jar`, `android.jar`, and `libxposed:api:102.0.0`.
2. `stripRemovedFeatures` runs `tools/RemoveGlassFoldersAndDynamicIsland.java` to replace those classes inside copies of `libs/glassui-*.jar` and strip obsolete features.
3. R8 (`minifyEnabled true`, shrink-only) packages everything into a **single `classes.dex`** APK—required by Vector / libxposed.

---

## Building from Source

### Prerequisites
- **JDK 17**
- **Android SDK** with `ANDROID_HOME` set, platform **API 36 or 37** (`platforms/android-36/android.jar`), and Android SDK **build-tools** (for `aapt2`).

### Windows (PowerShell)
```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$aapt2 = (Get-ChildItem "$env:ANDROID_HOME\build-tools" -Filter "aapt2.exe" -Recurse | Sort-Object FullName -Descending | Select-Object -First 1).FullName
cd GlassUI-decompiled
.\gradlew.bat :app:assembleRelease "-Pandroid.aapt2FromMavenOverride=$aapt2" --console=plain
```

### Linux / macOS
```bash
cd GlassUI-decompiled
./gradlew :app:assembleRelease --console=plain
```

Output APK: `GlassUI-decompiled/app/build/outputs/apk/release/app-release.apk`

> **Single-DEX note:** Vector requires the module APK to contain only `classes.dex` (no `classes2.dex`). Keep `minifyEnabled true` and avoid adding heavy dependencies that push method counts past the single-DEX limit.

---

## Installation (Rooted / LSPosed / Vector)

1. Install `app-release.apk` from [Releases](https://github.com/dhirendrabhatta29-lab/ColorGlassQS-standalone/releases).
2. Enable **Glass QS** in **Vector** or **LSPosed** and verify `com.android.systemui` is checked in module scope.
3. Force-stop or restart System UI:
   ```bash
   adb shell "su -c 'killall com.android.systemui'"
   ```

---

## Credits

- **Original Glass UI / ColorCC base & libxposed API (`io.github.libxposed`)**
- **Status bar icon packs & battery FX:** Adapted from [Glyphbar](https://github.com/q444222/Glyphbar)
- **Liquid Glass components:** Inspired by [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
- **Notification swipe haptics:** Based on [MetroTaptic](https://github.com/dhirendrabhatta29-lab/MetroTaptic)
- **Bytecode tooling & maintenance:** ObjectWeb ASM, Jetpack Compose, and `dhirendrabhatta29-lab`
