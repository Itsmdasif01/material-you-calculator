# Material You Calculator

A fast, offline-first, ad-free Android calculator built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room DB**, **DataStore**, and arbitrary-precision **`BigDecimal` / `BigInteger`** math.

<p>
  <a href="https://github.com/Itsmdasif01/material-you-calculator/releases/latest">
    <img alt="Latest Release" src="https://img.shields.io/badge/release-v5.0.2-F7A780?style=flat-square" />
  </a>
  <img alt="Android" src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024--35)-3E4D1D?style=flat-square" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square" />
  <img alt="Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-553A2C?style=flat-square" />
  <img alt="APK Size" src="https://img.shields.io/badge/APK-1.7%20MB-281D17?style=flat-square" />
  <img alt="License" src="https://img.shields.io/badge/license-MIT-blue?style=flat-square" />
</p>

**[⬇️ Download Latest APK (v5.0.2 — 1.7 MB)](https://github.com/Itsmdasif01/material-you-calculator/releases/latest)**

---

## Screenshots

> Clean device screenshots will be added in `screenshots/` shortly.

---

## Features

### Standard & Scientific Calculator
- **100% Full-Round 1:1 Circular Keypad** — Dynamically sized edge-to-edge circular buttons that stay geometrically round across compact 320dp phones, tall 21:9 devices, tablets, foldables, landscape, and split-screen.
- **Arbitrary-Precision Math Engine (`BigDecimal` + `BigInteger`)** — Eliminates floating-point bugs (`0.1 + 0.2 = 0.3`), handles exact `BigInteger` factorials up to `1000!`, smart parentheses, implicit multiplication (`2(5+3) = 16`, `5π`), and compound percentages (`200 + 10% = 220`, `(100+20%)+10% = 132`).
- **Clear Inline Error Messages** — Explains issues directly (`Can't divide by 0`, `Missing number after +`, `Undefined: tan(90°)`, `Square root of negative`, `Unmatched ')'`).
- **Dedicated Scientific Mode** — Accessible from Switch Mode (keeps Home clean): `DEG`/`RAD` (`DEG` default & persisted), `√`, `π`, `e`, `^`, `INV` (`sin⁻¹`, `cos⁻¹`, `tan⁻¹`, `eˣ`, `10ˣ`, `x²`), `log`, `ln`, and `x!`.
- **Optional Memory Bar** — `MC`, `MR`, `M+`, `M−` toggled from Settings or the 3-dot overflow menu.

### Everyday Utility Tools (Switch Mode Sheet)
- **Unit Converter** — Length, Weight, Area, Volume, Speed, Data, Time, Temperature, and Currency (offline fallback + live refresh from `open.er-api.com`).
- **GST Calculator (+ / −)** — Exact `BigDecimal` math guaranteeing `CGST + SGST == Total GST` to the exact paisa/cent (5%, 12%, 18%, 28%).
- **Discount / Markup** — Optional tax calculation with saved/added breakdown.
- **Bill Split & Tip** — Exact remainder distribution (e.g., `₹100 ÷ 3` → `33.34 × 1 + 33.33 × 2`).
- **EMI / Loan** — Years/Months tenure toggle, handles `0%` interest cleanly.
- **Date & Age Difference** — Leap-year aware `y/m/d`, exact days, weeks, and weekdays (`Mon–Fri`).

### Design, Themes & UX
- **5 Themes + 4 Accents** — Warm Cocoa (default), AMOLED Black, Ocean Slate, Light Material (high-contrast `accentInk`), and Material You Dynamic (Android 12+), paired with Peach, Olive, Sky, or Coral accents.
- **Bundled Variable Fonts** — **Outfit** (tabular numerals `tnum`) for display & keys + **Plus Jakarta Sans** for clean UI typography.
- **Unified Material Symbols Rounded Icons & M3 Switches** — Crisp outlined OFF / solid accent ON switches with check-mark thumbs.
- **Room SQLite History Tape** — Indexed live search (expressions, results, notes), date-grouped sections (`PINNED`, `TODAY`, `YESTERDAY`), inline notes, pin/unpin, copy, swipe-left-to-delete + Undo Snackbar, and Clear All with confirmation dialog.
- **Gestures & Feedback** — Pull down display handle for History, swipe left to backspace, long-press display or `=` to copy, long-press `⌫` to clear, smart Paste pill on resume (strips `₹ $ € £ ¥`, commas, spaces, Unicode minus), haptic tick, synthesized soft sine click (`AudioTrack` on background thread), and Reduce Motion support.
- **Extras** — Theme-synced **Floating Mini-Calculator** overlay and resizable **Home-Screen Widget**.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin `2.0.21` |
| UI | Jetpack Compose + Material 3 (`compose-bom:2024.12.01`) |
| Architecture | MVVM (`AndroidViewModel` + `StateFlow`) |
| Icons & Fonts | Material Symbols Rounded (`material-icons-extended`), **Outfit** & **Plus Jakarta Sans** variable fonts |
| Math | Custom recursive-descent parser + `BigDecimal` (`DECIMAL128`) + `BigInteger` |
| Persistence | **Room DB** `2.6.1` (KSP) + **DataStore Preferences** `1.1.1` |
| Build | Gradle `8.8`, AGP `8.5.2`, R8 minification & resource shrinking (`1.7 MB` release APK) |

---

## Building from Source

```bash
git clone https://github.com/Itsmdasif01/material-you-calculator.git
cd material-you-calculator
gradle testDebugUnitTest assembleDebug
```

For a signed release APK, configure `local.properties` (never committed):

```properties
sdk.dir=/path/to/android-sdk
signing.storeFile=/path/to/release.jks
signing.storePassword=YOUR_STORE_PASSWORD
signing.keyAlias=YOUR_KEY_ALIAS
signing.keyPassword=YOUR_KEY_PASSWORD
```

Or pass `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` as environment variables, then run:

```bash
gradle assembleRelease
```

---

## Changelog

### v5.0.2
- Removed main-thread clipboard IPC jank (checks once on `ON_RESUME`)
- Switched `=` pop and blinking cursor animations to GPU-only `graphicsLayer`
- Memoized theme palettes for instant 1-frame theme switching
- Moved `SoundPlayer` audio synthesis/playback off the main UI thread
- Unified display swipe gestures and fixed History swipe direction (`EndToStart` only)
- Swapped bottom row keys to `[ ".", "0", "⌫", "=" ]`
- Cleaned up all Kotlin/Compose deprecation warnings

### v5.0.0
- Full rewrite from native Android Views/Java to **Kotlin + Jetpack Compose + Material 3 + Room + DataStore**
- Bundled **Outfit** & **Plus Jakarta Sans** variable fonts
- Exact `BigInteger` factorials up to `1000!` and exact `BigDecimal` financial tools

---

## License

Released under the [MIT License](LICENSE).
