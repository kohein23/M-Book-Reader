# E-Ink Reader (com.example.einkreader)

Minimalist pocket E-Ink style reader for Android (Kotlin, minSdk 24, no third-party libs).

## Build
- GitHub Actions: push the folder; `.github/workflows/android.yml` runs `gradle assembleDebug`
  and uploads `app-debug.apk`.
- Local: `gradle assembleDebug` (or run `gradle wrapper` once to generate `gradlew` + wrapper jar).

## Controls
- Reader: tap left 35% = previous, right 35% = next, centre = menu. Volume Up/Down = prev/next.
- Home bottom bar: Menu = bookshelf, Back = exit, Prev/Next = choose book on the Continue card.
- Bookshelf: tap to open, long-press to delete; bottom bar: Open | Back | page up | page down.

## Myanmar text
Rendering uses the system Myanmar font via per-glyph fallback (Android 7+ ships Noto Sans Myanmar).
To force a specific font, drop e.g. Padauk into `res/font/` and set it in `ReaderActivity.makePaint()`.
