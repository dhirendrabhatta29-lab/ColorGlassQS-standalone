# Changelog

All notable changes to **Glass QS (`dev.colorcc` / `com.android.glassui.qs`)** are documented in this file.

---

## [v4.5] - 2027-01-02

### Added
- **GlyphBar Status Bar Icons & Battery FX (`dev.colorcc.glyphbar`):** Integrated custom icon packs for Signal, Wi-Fi, 5G, 4G/LTE, and System status icons with per-category size sliders, live status bar preview in the companion app, full-charge/battery-protection indicators, charging chip, and charging ripple.
- **ColorOS 17 Long-Press Popups (`PanelRuntimePatches.java`):** Added blurred long-press sheets for Volume and Brightness sliders with unified corner radius (including action buttons), DND toggle, configurable earbuds app shortcut, and redesigned `ModernSpeakerDrawable` icons.
- **Cold-Open AGSL Shader Pre-Warm (`Glass.prewarm()`):** Pre-compiles and runs a `1x1` `RuntimeShader` pass after System UI startup to eliminate first-pull stutter.
- **10 Glass Presets & Plain Minimal Border:** Reworked one-tap presets and added optional glass border controls to `Plain Minimal`.

### Improved
- **Unified Corner Radius (`0–48 dp`):** Fixed `Glass.PROPORTIONAL` scaling so QS tiles, QS music tile (`Panel$Media`), expanded music popup (`Panel$Player`), volume/brightness sliders, popup buttons, and notifications all follow the same corner radius down to `0 dp`.
- **Motion & Status Bar Alignment (`StatusBarTransitionHelper.java`, `FluidMotion.java`):** Kept the status bar static during pull-down, removed first-open slider spring jumps, and smoothed Control Centre pull-down into a single-surface glide.
- **Companion App UI (`LiquidQsActivity.kt`):** Updated to a Material 3 4-tab layout (`Style`, `Layout`, `Notifs`, `Icons`) with smooth shared-axis transitions.

### Removed
- Removed obsolete `WidgetGlass`, `DynamicIsland`, `LivingClock`, and experimental shade media player hooks.

---

## [v4.0] - 2026-12-21

### Added
- **Unified status bar transition & MetroTaptic notification swipe haptics (`NotifSwipeHaptics.java`).**
- **Critically-damped panel swipe settle (`SideSlide.java`)** and **Disable Panel Swiping** developer toggle.
- **App launch on long-press (`TileLongPressHelper.java`)** for non-popup tiles.
- **GitHub Update Checker & Diagnostic Log Exporter (`SystemTools.kt`).**

---

## [v3.5.0-glass] - 2026-12-03

### Added
- **Liquid Glass Bento Hub (`LiquidQsActivity.kt`, `GlassComponents.kt`, `Theme.kt`)** and **Live Home Wallpaper Backdrop (`WallpaperBackdrop.kt`)**.
- **Separate Portrait & Landscape Layouts (`FreeformLayoutHelper.java`, `LandscapeHelper.java`).**
