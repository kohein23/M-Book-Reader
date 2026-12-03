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

## Tablets, rotation, e-ink behaviour
- Rotation is free. Screens are centred in a max-width column on tablets; Home has a split landscape layout;
  Reader uses wider side margins and a larger default font on 600dp+ screens.
- No animations: window/dialog transitions are off, toasts are replaced by instant `EInkToast`,
  lists don't drag/fling (use the page buttons), cursors don't blink. Only the 80ms refresh flash remains
  (page turns, screen changes, dialog opening).
- Background is a procedurally generated matte paper texture (`PaperDrawable`), tinted for Paper/Warm mode.

## Myanmar text
Rendering uses the system Myanmar font via per-glyph fallback (Android 7+ ships Noto Sans Myanmar).
To force a specific font, drop e.g. Padauk into `res/font/` and set it in `ReaderActivity.makePaint()`.
