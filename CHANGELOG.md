# TRUE NAIN — CHANGELOG

All APKs are signed with the same certificate:
SHA-256 `328c046496e1c22a93d014da6346eee2244b5889e8d5917442456b33f0a0138b` (v2 key + v3 lineage).
APK files are attached to **Git/GitHub Releases only** — never committed to the source tree.

---

## v2.8.3 (2803) — 2026-12-28 — FIX 1+2+3: 4GB open, filter persistence, drag backlog
**CODE REVIEWED** — ✅ YES (owner verified each fix location)
**BUILD VERIFIED** — ✅ YES (assembleRelease: R8 + shrinkResources + lintVitalRelease)
**DEVICE VERIFIED** — ❌ NO (runtime tests NOT RUN — emulator unavailable; see FIX_V283_VERIFY/FINAL_REPORT.md for status)

### FIX 1 - 4GB+ video open regression
- `isLargeFile()` + file-size reroute removed — 4GB+ videos now open in GL engine
- `ensureDirectSurface()` added `gl.setVisibility(GONE)` for DIRECT-from-start 4K
- `fallbackListener.onFallbackToDirect()` clears stale `playerPrepared`/`mediaPlayer`
- Guards: transform calc, scrub seek, replay-from-end, GL→DIRECT fallback
- **Known Issues #3: 4K ~15min still device-specific** — needs phone logcat

### FIX 2 - Filter persistence across videos
- `onVideoOpened` filter reset removed — look/custom survive video switch
- `applyFrameState()` now checks `ColorGrade.customActive()` (was `frameGradePreset>0` only)
- `confirmResetSettings()` calls `regradeFrameForCorrection()` after clear
- `showLookPopup()` shows DIRECT hint toast (no popup) for hardware decode
- **Runtime check needed:** Next/Prev barkarar — test #5 pending

### FIX 3 - Color Correction drag backlog
- Per-tick `regradeFrameForCorrection()` removed — drag causes decoder backlog
- `onStopTrackingTouch()` re-grade only (sheet-panel pattern)
- Coalescing: `regradePending/cdirty` AtomicBoolean ensure ≤1 pending task
- **Runtime check needed:** slider drag frames stuck nahi — test #10 pending

---

## v2.7.3 (2703) — 2026-12-10 — UI/UX RESTYLE-ONLY: naya look, PURANI JAGAH
**CODE REVIEWED** — ✅ YES (owner verified design spec)
**BUILD VERIFIED** — ✅ YES (assembleRelease: R8 + shrinkResources + lintVitalRelease)
**DEVICE VERIFIED** — ❌ NO (owner self-test pending — checklist P1–P12)

### UI/UX RESTYLE (v2.7.3) — Modern minimal gesture-first player (MX Player Pro / Infuse style)
- **Media Player:**
  - Top bar: ‹ + title + ⋮ (minimal) — ⛶ ↻ 360 → bottom sheet View tab
  - Bottom: 2 slim rows — Row1: time/seek/duration (12sp tabular) | Row2: ⏮ ▶/⏸ ⏭ | 1.0x | ≡ sheet
  - REMOVED: ⏪⏩ (double-tap covers), ▣/📷/− ＋ 🎨 (→ sheet)
  - Double-tap = ±10s (seek_step pref 5s/10s) · Long-press = 2x HW boost
- **Bottom Sheet (4 tabs, 60% height):** Playback (speed chips 0.05–2x, A-B repeat, auto-next, seek-step) | View (FIT/FILL/1:1, zoom slider+reset, ↺↻/360/⛶) | Color (6 presets + Color Correction sliders — dialog reuse) | Tools (📷 Shot, ▣ Frame, ✂ Trim, Library, Extract, New, Customize, Gesture Lock, Clean, Reset All, Reset Settings, Find Sharper) — ALL items registerControl() + Customize dialog EXTEND
- **Frame Mode:** Top ‹ + title F 6/508·30fps + ⋮ + ⛶🎨↻360 + ◀▶ (frame_prev/next) | Bottom: slim seek + [-1][▶][+1] + [FPS chip][≡] (frame_fps/frame_sheet registerControl) | −10/+10/SAVE/360/rotate/◀▶ → sheet
- **Home:** Flat glass cards + line-icons (gradient fills removed), spacing/typography refined
- **Auto-hide 3s** (both modes) · tap toggle · scrim visibility tied to controls
- **Gestures:** Double-tap = ±seekStep (pref 5/10s) · Long-press = 2x HW boost (release = clean restore) · Scrub/Brightness/Volume/Pinch/Double-tap/Long-press preserved · A-B loop + auto-next + seekRefine guards (Safety #4) · Seek-step pref (5/10s) from prefs (Safety #5) · Photo Editor fit/rotate/no black · Customize Controls hide/reorder works (Safety #6)

### 6 SAFETY FIXES (v2.7.3)
1. **SPEED INDEX:** PLAYBACK_SPEEDS 7→9 entries. 1.00x index 4→5. Default speedIndex=5. Remap persisted speedIndex.
2. **LOW-SPEED PIPELINE:** 0.05/0.10/0.25x → slow-decode pipeline (slowActive/renderSlowFrame). long-press 2x → HW path; release → clean restore.
3. **LONG-PRESS 2x:** Stationary finger only; cancel on move/scrub/pinch/double-tap; no conflict.
4. **A-B LOOP:** B→seekTo(A). A-B active → auto-next OFF, seekRefine clamp.
5. **SEEK-STEP:** double-tap amount + flashSeek text from seek_step pref (5/10s default 10s). Hardcoded ±5 REMOVED.
6. **CUSTOMIZE CONTROLS:** Sheet items hide works. applyControlOrder safe. Order prefs no crash.

### v2.7.1/v2.7.2 FIXES RETAINED
- **v2.7.1:** Sheet color fix (0xF20B0F14), empty fix (rebuildSheet after show), sheet openSheet only
- **v2.7.2:** Frame bar row2 (on-display controls), frame_fps/frame_zoom register

### v2.7.3 CHANGES
- **RESTORE v2.6.9 positions:** 
  - MP Top: ⛶ ↻ 360 wapas (sheet View tab)
  - MP Bottom: ⏮ ⏪ ▶/⏸ ⏩ ⏭ transport row + [▣ 📷] + [− ＋ 1.0x 🎨] pills wapas
  - Frame Top: ⛶ 🎨 ↻ 360 + ◀▶ frame_prev/next wapas
  - Frame Panel: nav pill [-10 -1 ▶ +1 +10] + actions pill [FPS SAVE − ＋] wapas
  - showPlayerMenu/showFrameMenu: sab original items wapas
- **MENUS:** "Controls Sheet" ADD (showPlayerMenu + showFrameMenu Tools)
- **SPEED:** speedIndex=5 + 9 speeds (HEAD) qaim — 1.0x label CURRENT array se
- **frameInfo:** SIRF buildFramePanel mein assign (top bar mein duplicate NAHI)
- **Visual:** flat glass buttons, slim seek + tnum, scrims, 3s auto-hide, COLOR_BG 0xFF0B0F14

### 6 SAFETY FIXES (v2.7.0→v2.7.3 qaim)
1. **SPEED INDEX:** 7→9 entries, 1.00x index 5 (HEAD qaim)
2. **LOW-SPEED PIPELINE:** 0.05/0.10/0.25x → slow-decode pipeline, long-press 2x → HW path
3. **LONG-PRESS 2x:** Stationary finger only; cancel on move/scrub
4. **A-B LOOP:** B→seekTo(A); completion/seekRefine guard auto-next
5. **SEEK-STEP:** double-tap amount + flashSeek from seek_step pref (5/10s)
6. **CUSTOMIZE CONTROLS:** Sheet items hide works, applyControlOrder safe

### v2.6.9 FIX RETAINED
- SharpScale R/B swap (blue flash FIX) — v2.5.13 se mojood tha

---

## v2.6.9 (2609) — 2026-12-08 — FIX: zoom blue flash — SharpScale.unsharp() R↔B channel swap
**CODE REVIEWED** — ✅ YES (owner ka verified diagnosis; exact one-line diff + objective pixel test)
**BUILD VERIFIED** — ✅ YES (assembleRelease: R8 + shrinkResources + lintVitalRelease)
**DEVICE VERIFIED** — ❌ NO (owner self-test pending — checklist Z1–Z5)

### Root cause (v2.5.13 se mojood)
`SharpScale.unsharp()` ka ch-loop: ARGB int mein `ch=0` = BLUE byte hai, lekin code usay `r`
(RED slot) mein store kar raha tha → **har unsharp-touched pixel par R↔B swap**. unsharp sirf
`magnification > 1.02` par chalta hai → is liye sirf ZOOM-IN par dikhta tha (settled sharp-crop
Frame Mode + MP zoom-overlay dono) — "1 second blue phr normal, phr ata phr chala jata".

### Fix
- `if (ch == 0) bl = nv; else if (ch == 1) g = nv; else r = nv;` — SIRF yehi line.
- Objective pixel test (standalone exact-math harness): OLD = flat RED → (0,0,255) BLUE ❌ /
  flat BLUE → (255,0,0) RED ❌ / skin (210,160,130) → (130,160,210) ❌ · NEW = teeno exact ✅.
- Audit: `sharpenCrispTile()` explicit R/G/B extraction + packing SAHI hai → koi change nahi.
  ColorGrade.grade/gradeCustom verified sahi → untouched. v2.6.8 fixes (regionCopy, Photo
  Editor fit, ZoomController engine) intact.

### Chhote
- `SOURCE_SHA256.txt` regenerated · `docs/mapping/2.6.9/mapping.txt` (R8) added.

---

## v2.6.8 (2608) — 2026-12-07 — New zoom engine (v2.6.0) + blue-flash + Photo Editor fit
**CODE REVIEWED** — ✅ YES
**BUILD VERIFIED** — ✅ YES (assembleRelease: R8 + shrinkResources + lintVitalRelease)
**DEVICE VERIFIED** — ❌ NO (owner self-test pending — checklist Z1–Z9 below)

### 1) NEW ZOOM ENGINE (v2.6.0 rewrite ported — branch `v2.6.0-zoom-engine`, commit 5b6b3c1)
- `ZoomController.java` (386 → 507 lines) + `ZoomableImageView.java` (217 lines) replaced.
- Engine state = **zoom + rotation + centre content-point** → pan / matrix / visible-rect usi se
  nikalte hain. Rotate screen-centre ke gird hota hai (pehle rotate par pan jump hota tha).
- `MainActivity.applyPlayerViewTransform()` ab engine-driven: `setContent(fitted rect)`,
  `setRotation(90-steps + fine)`, `setBaseScale`, `setMaxZoom` (ZOOM UNITS mein), pan from
  `getPanX()/getPanY()`. Purana alag clamp (`playerPanX/playerPanY` + rotatedW/H) hata —
  wahi ZC se desync hota tha.
- **MP rotation SHADER se qaim hai** (v2.5.5) — engine sirf clamp/zoom math ke liye rotation
  jaanta hai → koi double-rotation nahi.
- Frame Mode: `viewer.setDisplayRotation/setFineRotation` → engine ke andar jaate hain
  (`syncZc()`), v2.5.11 ka Frame ↻ fix waise hi kaam karta hai.

### 2) BLUE FLASH on zoom FIXED (owner: "1 second ke liye blue shade phr normal")
- **Frame Mode crop:** `Bitmap.createBitmap(bmp, l, t, w, h)` partial crop CACHED frame ke
  pixels **share** karta hai → `region.recycle()` cache corrupt karta tha → display garbage.
  Ab hamesha independent copy (shared wrapper recycle nahi hota).
- **Media Player zoom overlay:** same shared-pixel issue + cached frame ko `BitmapPool.release()`
  se chhod diya jata tha (baaki holders ko recycled bitmap milta tha). Ab: copy + cache chhoda.

### 3) PHOTO EDITOR: poori photo nahi dikh rahi thi (black) — FIXED
- Fit-to-screen matrix view **layout se PEHLE** lag rahi thi (imageView 0×0 → matrix skip) →
  photo top-left par natural size mein, baaki screen black. Ab fit matrix layout ke baad
  lagta hai (`post` + `OnLayoutChangeListener`).

### 4) Chhote
- `SOURCE_SHA256.txt` regenerated · `docs/mapping/2.6.8/mapping.txt` (R8 mapping) added.

---

## v2.6.7 (2607) — 2026-12-06 — Photo Editor bug-fix pack + Next/Prev in editor
**CODE REVIEWED** — ✅ YES (each fix verified against the v2.6.7 source)
**BUILD VERIFIED** — ✅ YES (assembleRelease: R8 + shrinkResources + lintVitalRelease)
**DEVICE VERIFIED** — ❌ NO (owner self-test pending — checklist P1–P12 below)

Base: v2.6.5 (commit `90995fd`) — built in an isolated worktree so the parallel
v2.6.6 work (GL/ColorGrade/Trim in flight) stayed untouched.

### Photo Editor (full-screen) — 7 big bugs fixed
1. **FIT-TO-SCREEN** — image hamesha screen mein fit hoti hai (`fitScale` +
   `computeFit()`); pehle native pixel size se top-left se dikhti thi.
2. **SAVE = WYSIWYG** — crop ab VIEW-SPACE → PHOTO-SPACE inverse matrix se nikalta
   hai (`Matrix.invert()` + `mapRect`), jo screen par dikhta hai wahi save hota hai;
   zoom-out par khaali kinare nahi (min zoom = fit, `clampScale` ≥ 1).
3. **EXIF** — `android.media.ExifInterface` se orientation padhi jati hai aur decode
   ke baad pixels mein bake hoti hai → Samsung photos sideways nahi khulengi.
4. **DOUBLE-SAVE** — `saving` guard + buttons disable → 2 save thread nahi, image skip nahi.
5. **CRASH DURING SAVE** — save ke dauran rotate/reset/zoom/next/touch block; bitmap
   recycle nahi hota (`onDestroy` bhi saving state check karta hai).
6. **MEMORY LEAK** — next/prev image par purane bitmap RECYCLE (pehle ~26 MB/image leak).
7. **RESOLUTION** — pehle full-res decode; memory na bane par hi 4096px fallback AUR
   user ko toast se BATAYA jata hai. Save ab JPEG 95 (chhoti file; PNG sirf alpha wale image).

### Naya: Photo Editor mein ◀ Previous / ▶ Next
- Bottom row mein ◀ ▶ buttons (multi-select mein images ke beech jump, bina save).
- End par disabled; unsaved edits par toast ("changes save nahi hue").

### Chhote fixes
- `promptGalleryRotateAngle()` + `rotateGalleryPhoto()` REMOVED (dead code — rotate/zoom/save
  ab PhotoEditorActivity karta hai).
- `SOURCE_SHA256.txt` regenerated (naye files ke saath).
- `docs/mapping/2.6.7/mapping.txt` (R8 mapping) added.

---

## v2.6.5 (265) — 2026-12-06 — Next/Previous Navigation Pack
**CODE REVIEWED** — ✅ YES (all fixes verified with line refs)
**BUILD VERIFIED** — ✅ YES (assembleRelease + assembleDebug successful, R8 + shrinkResources + lintVital)
**DEVICE VERIFIED** — ❌ NO (owner self-test pending — checklist N1–N16)

### 1) Playlist Index Tracking (Foundation)
- `hasNext()` / `hasPrevious()` helpers on existing `videoLibrary` + `currentVideoIndex`
- `nextVideo()` / `previousVideo()` updated: no wrap-around, Toast "Last video" / "First video" at boundaries
- Library scan order preserved; index synced in `onVideoOpened()`

### 2) Media Player Prev/Next + Auto-Next
- Transport row added: **⏮  ⏪  ▶/⏸  ⏩  ⏭** (bigTransportIcon, YouTube-style)
- Buttons registered in Customize Controls (`player_prev`, `player_next`, `player_play`)
- Auto-next on completion: 0.8s delay, toggleable in Player Menu ⋮ → Tools → "Auto-play next"

### 3) Frame Mode Navigation
- Top bar: **◀  ▶** buttons (pillIcon) left of title for video-level prev/next
- Registered in Customize Controls (`frame_prev`, `frame_next`)

### 4) Keyboard (Physical / DeX)
- `MEDIA_NEXT` / `MEDIA_PREVIOUS` → next/prev video
- `PAGE_DOWN` / `PAGE_UP` → next/prev video
- Preserves existing: arrows = seek ±5s (player), frame step ±1 (frame); volume = frame nav

### 5) Mouse Click Zones (DeX)
- Player fallback touch listener: left 1/3 click → previous, right 1/3 → next, center → play/pause
- Only when zoom ≤ 1x (not zoomed); mouse wheel = zoom (unchanged)

### 6) Swipe Gestures (Optional)
- Horizontal fling → next/prev when zoom=1x, fast velocity, no gesture lock
- Skips if conflicts with seek zones / pinch-zoom

### Known Limitations
- Photo Rotate next/prev: **NOT IN THIS PACK** — will be separate future pack
- Mouse wheel = zoom only (no seek) — avoids conflict with ZoomController
- Swipe gestures disabled if conflict detected
- Auto-next default ON; user can disable in Player Menu

---

## v2.6.4 (264) — 2026-12-06 — 4K LIVE LOOK complete + pause/start fix
**CODE REVIEWED** — ✅ YES (all fixes verified with line refs)
**BUILD VERIFIED** — ✅ YES (assembleRelease + assembleDebug successful, R8 + shrinkResources + lintVital)
**DEVICE VERIFIED** — ❌ NO (owner self-test pending — checklist T1–T11)

### 1) 4K/8K LIVE LOOK — complete implementation (GradedVideoView)
- **GL_MAX_SOURCE_PIXELS = 8K (7680×4320)** — sirf is se upar DIRECT engine.
- **GL_MAX_SURFACE_PIXELS = 4K (3840×2160)** — output surface is se upar DIRECT.
- **HEAVY_OUT_PIXELS = 2.5K (2560×1440)** — is se upar bicubic OFF.
- **uBicubic CPU par decide**: `srcPerScreen = videoW / (viewportW * zoom)`; bicubic = `srcPerScreen < 1.0 && outPx <= HEAVY_OUT_PIXELS`.
- Shader mein `uBicubic` uniform (bool) use hota hai, `uZoom>1.3` hata diya.
- **setDirectMode() = no-op** (deprecated) — MainActivity 4K par `true` bhejta tha, ab ignore.
- **forceDirect()** naya method — zabardasti DIRECT engine.
- **Watchdogs**:
  - `glReadyWatchdog` (4s): surface create timeout → DIRECT.
  - `firstFrameWatchdog` (2s): prepared par arm; playing par pehla draw na ho → DIRECT; paused par cancel, start par arm.
- **Shader compile/link fail**: `onSurfaceCreated` mein try/catch, `program=0`, post `fallbackToDirect()` → graceful DIRECT, crash nahi.

### 2) GL shader aur bitmap pipeline ab ek hi source (ColorGrade constants) se chalte hain
- `ColorGrade.java` = master. GL shader isi file ke `static final` constants se **string mein build** hota hai.
- Future mein dono paths dobara alag nahi ho sakte (drift impossible).

### 3) Canonical pipeline (dono paths par EXACT same)
```
1) 3x3 neighbourhood — EK hi gather (9 samples):
   box   = mean(9)
   gauss = [1 2 1; 2 4 2; 1 2 1] / 16
   cD    = mix(centre, box,   denoise)
   blurD = mix(gauss,  box,   denoise)
2) unsharp:  c = cD + sharp * (cD - blurD)
3) bright -> contrast (pivot 0.5) -> saturation -> warm
4) shadow / highlight  (masks POST-warm CLAMPED luma se)
5) vignette: MULTIPLICATIVE, LINEAR radius, smooth(0.20, 0.80)   [crops par OFF]
6) ek hi round + clamp — koi intermediate int truncation nahi
```

### 4) pause/start watchdog fix (CRITICAL)
- `pause()`: `cancelFirstFrameWatchdog()` — always cancel.
- `start()`: `armFirstFrameWatchdog()` — always arm.
- Watchdog khud `isPlaying()` check karta hai → pause par cancel safe, GL stuck par play se fallback.

### 5) setVideoURI fix — GL→GL path fixed
- `glReady=false` sirf `if(directMode)` block ke ANDAR — GL→GL path par surface recreate nahi, `glReady` preserve.
- `cancelGlReadyWatchdog()` + `cancelFirstFrameWatchdog()` on every URI.
- `gl.onPause()` + `gl.queueEvent(releaseSurface)` + `gl.onResume()` on DIRECT→GL switch only.
- `glReady=false` sirf `if(directMode)` block ke ANDAR — GL→GL path par `glReady` preserve, watchdog arm.

### 6-13) [Same as v2.6.3 items 2-13 — color parity + 4K live look + custom look parity]

### Expected VISUAL change (approval point — bug nahi):
1. Vignette ab multiplicative → corners pehle se **kam dark** (blacks crush nahi).
2. Zoom par sharpen kam → 6x crop pehle se **soft** lagega (ringing kam).
3. Truncation fix → saved frames ~2–4 levels **brighter**.
4. 4K/8K par live look ab ON hai (GL attempt), auto-fallback DIRECT on error/timeout.
5. WARM/COOL live == saved (dono unsharpened).
6. pause/start cycle par black screen fix hua.

---

## v2.6.3 (263) — 2026-12-05 — 4K LIVE LOOK + color parity (superseded by v2.6.4)
**NOTE:** v2.6.3 build kiya gaya tha lekin pause/start watchdog bug + setVideoURI GL→GL regression tha. v2.6.4 uska complete superset hai.
**CODE REVIEWED** — ✅ | **BUILD VERIFIED** — ✅ | **DEVICE VERIFIED** — ❌

### 1) 4K/8K LIVE LOOK — asli implementation (GradedVideoView)
- **GL_MAX_SOURCE_PIXELS = 8K (7680×4320)** — sirf is se upar DIRECT engine (line 107).
- **GL_MAX_SURFACE_PIXELS = 4K (3840×2160)** — output surface is se upar DIRECT (line 108).
- **HEAVY_OUT_PIXELS = 2.5K (2560×1440)** — is se upar bicubic OFF, bilinear only (line 109).
- **uBicubic CPU par decide**: `srcPerScreen = videoW / (viewportW * zoom)`; bicubic = `srcPerScreen < 1.0 && outPx <= HEAVY_OUT_PIXELS` (lines 362-366).
- Shader mein `uBicubic` uniform (bool) use hota hai, `uZoom>1.3` hata diya (lines 172, 204, 368).
- **setDirectMode() = no-op** (deprecated, line 122-125) — MainActivity 4K par `true` bhejta tha, ab ignore.
- **forceDirect()** naya method — zabardasti DIRECT engine (line 64-67).
- **Watchdogs**:
  - `glReadyWatchdog` (3s): surface create timeout → DIRECT (lines 298-302).
  - `firstFrameWatchdog` (2s): prepared par arm; playing par pehla draw na ho → DIRECT; paused par re-arm (lines 386-398, 582-585, 588-591).
- **Shader compile/link fail**: `onSurfaceCreated` mein try/catch, `program=0`, post `fallbackToDirect()` → graceful DIRECT, crash nahi (lines 278-283, 345-347).

### 2) GL shader aur bitmap pipeline ab ek hi source (ColorGrade constants) se chalte hain
- `ColorGrade.java` = master. GL shader isi file ke `static final` constants se **string mein build** hota hai.
- Future mein dono paths dobara alag nahi ho sakte (drift impossible).

### 3-13) [Same as v2.6.4 items 3-13 — color parity + 4K live look + custom look parity]

### Expected VISUAL change (approval point — bug nahi):
1. Vignette ab multiplicative → corners pehle se **kam dark** (blacks crush nahi).
2. Zoom par sharpen kam → 6x crop pehle se **soft** lagega (ringing kam).
3. Truncation fix → saved frames ~2–4 levels **brighter**.
4. 4K/8K par live look ab ON hai (GL attempt), auto-fallback DIRECT on error/timeout.
5. WARM/COOL live == saved (dono unsharpened).

---

## v2.6.2 (262) — 2026-12-05 — Color parity (superseded by v2.6.3)
**NOTE:** v2.6.2 build kiya gaya tha lekin 4K live look implement nahi hua tha. v2.6.3 uska complete superset hai.
**CODE REVIEWED** — ✅ | **BUILD VERIFIED** — ✅ | **DEVICE VERIFIED** — ❌

### 1) 4K/8K LIVE LOOK — asli implementation (GradedVideoView)
- **GL_MAX_SOURCE_PIXELS = 8K (7680×4320)** — sirf is se upar DIRECT engine (line 107).
- **GL_MAX_SURFACE_PIXELS = 4K (3840×2160)** — output surface is se upar DIRECT (line 108).
- **HEAVY_OUT_PIXELS = 2.5K (2560×1440)** — is se upar bicubic OFF, bilinear only (line 109).
- **uBicubic CPU par decide**: `srcPerScreen = videoW / (viewportW * zoom)`; bicubic = `srcPerScreen < 1.0 && outPx <= HEAVY_OUT_PIXELS` (lines 362-366).
- Shader mein `uBicubic` uniform (bool) use hota hai, `uZoom>1.3` hata diya (lines 172, 204, 368).
- **setDirectMode() = no-op** (deprecated, line 122-125) — MainActivity 4K par `true` bhejta tha, ab ignore.
- **forceDirect()** naya method — zabardasti DIRECT engine (line 64-67).
- **Watchdogs**:
  - `glReadyWatchdog` (3s): surface create timeout → DIRECT (lines 298-302).
  - `firstFrameWatchdog` (2s): prepared par arm; playing par pehla draw na ho → DIRECT; paused par re-arm (lines 386-398, 582-585, 588-591).
- **Shader compile/link fail**: `onSurfaceCreated` mein try/catch, `program=0`, post `fallbackToDirect()` → graceful DIRECT, crash nahi (lines 278-283, 345-347).

### 2) GL shader aur bitmap pipeline ab ek hi source (ColorGrade constants) se chalte hain
- `ColorGrade.java` = master. GL shader isi file ke `static final` constants se **string mein build** hota hai.
- Future mein dono paths dobara alag nahi ho sakte (drift impossible).

### 3) Canonical pipeline (dono paths par EXACT same)
```
1) 3x3 neighbourhood — EK hi gather (9 samples):
   box   = mean(9)
   gauss = [1 2 1; 2 4 2; 1 2 1] / 16
   cD    = mix(centre, box,   denoise)
   blurD = mix(gauss,  box,   denoise)
2) unsharp:  c = cD + sharp * (cD - blurD)
3) bright -> contrast (pivot 0.5) -> saturation -> warm
4) shadow / highlight  (masks POST-warm CLAMPED luma se)
5) vignette: MULTIPLICATIVE, LINEAR radius, smooth(0.20, 0.80)   [crops par OFF]
6) ek hi round + clamp — koi intermediate int truncation nahi
```

### 4) Vignette dono taraf multiplicative + linear radius + same edges
- Purana: bitmap subtractive (`r -= v*120`), GL multiplicative (`c *= 1-v`).
- Naya: dono multiplicative + LINEAR radius (`length(d)/VIG_CORNER`) + smooth(0.20, 0.80).
- Corners ab **kam dark** (blacks crush nahi hote).

### 5) GL mein denoise pass add (single 3x3 gather, bitmap jaisa)
- Purana: GL mein denoise pass tha hi nahi → live mein blocks, saved smooth.
- Naya: same 9-tap gather + mix formula.

### 6) sharpenScale() ab zoom ke saath KAM hota hai (comment ke mutabiq)
- Purana: `1.0 + 0.04*(zoom-1)` → zoom ke saath **barhta** tha (6x par 1.25 → ringing).
- Naya: `clamp(1 - 0.06*(zoom-1), 0.55, 1.0)` → zoom ke saath **kam** hota hai.
- 6x zoom par ab **0.70×** (pehle 1.25×) → ringing/halos kam.

### 7) GL ka forced `max(uSharp, 0.30)` floor REMOVED
- Purana: WARM/COOL (sharp=0) mein bhi 0.30 sharpen lagta tha → live ≠ saved.
- Naya: dono taraf unsharpened (0) → WARM/COOL live == saved.

### 8) Shadow/highlight masks POST-warm CLAMPED luma se (dono paths)
- Purana: bitmap pre-warm luma, GL post-warm clamped luma → HDR+/Cinematic midtone shift.
- Naya: dono post-warm clamped → exact match.

### 9) Bitmap mein intermediate int truncation KHATAM (float + single round)
- Purana: `r += bright*255f`, `r += warm*20f`, `r -= v*120f` — compound assignment par int cast → cumulative darkening ~2–4 levels.
- Naya: float math throughout, ek hi `Math.round(r*255f)` at end → saved frames **~2-4 levels brighter**, live ke barabar.

### 10) Contrast pivot 127.5 → 127.5 (0.5), warm 20/255, shadow/high 26/255 — EXACT match
- Purana: pivot 128 vs 0.5, warm 0.08 vs 0.07843, shadow 0.10 vs 0.10196.
- Naya: sab same constants se.

### 11) PERF: Original look par shader EARLY-OUT (1 tap); vig=0 par per-pixel sqrt SKIP
- Original look (`uActive=0`): ab **1 tap** (pehle 20 taps) → massive perf win.
- VIVID/WARM/COOL (vig=0): `smoothstep` + `sqrt` skip → 4K save faster.

### 12) ExactTrimTranscoder$TextureRender shader bhi ColorGrade constants se build
- Trim export ab bhi same pipeline: denoise + unsharp (single 9-tap gather) + colour + vignette.
- Params table same (`ColorGrade.params(preset)`), `sharpenScale(1.0)`, `denoiseFor(1.0)`.
- Shader compile fail → program=0, passthrough render (no crash).

### 13) Color Correction (custom) — v2.5.12 preserved
- 6 sliders: Brightness, Contrast, Saturation, Temperature, Shadows, Highlights (lines 2294-2300).
- **8-param layout**: [0]bright [1]contrast [2]sat [3]warm [4]shadow [5]high [6]vig [7]sharp.
- `setCustom()` 6 args leta hai (bright, contrast, sat, warm, shadow, high) — slot 6,7 zero (no vig/sharp from UI).
- `gradeCustom()` denoise/unsharp **skip** karta hai (by design — custom look mein denoise/sharpen sliders nahi).
- GL shader `ColorGrade.active(preset)` se `custom` array padhta hai → live = saved parity.
- **Trim export** uses `params(preset)` only, **NOT** `active()` → custom correction trim par apply nahi hota (KNOWN_ISSUE).

### Expected VISUAL change (approval point — bug nahi):
1. Vignette ab multiplicative → corners pehle se **kam dark** (blacks crush nahi).
2. Zoom par sharpen kam → 6x crop pehle se **soft** lagega (ringing kam).
3. Truncation fix → saved frames ~2–4 levels **brighter**.
4. 4K/8K par live look ab ON hai (GL attempt), auto-fallback DIRECT on error/timeout.
5. WARM/COOL live == saved (dono unsharpened).

---

## v2.6.2 (262) — 2026-12-05 — Color parity (superseded by v2.6.3)
**NOTE:** v2.6.2 build kiya gaya tha lekin 4K live look implement nahi hua tha. v2.6.3 uska complete superset hai.
**CODE REVIEWED** — ✅ | **BUILD VERIFIED** — ✅ | **DEVICE VERIFIED** — ❌

### 1) GL shader aur bitmap pipeline ab ek hi source (ColorGrade constants) se chalte hain
- `ColorGrade.java` = master. GL shader isi file ke `static final` constants se **string mein build** hota hai.

### 2) Canonical pipeline (dono paths par EXACT same)
```
1) 3x3 neighbourhood — EK hi gather (9 samples):
   box   = mean(9)
   gauss = [1 2 1; 2 4 2; 1 2 1] / 16
   cD    = mix(centre, box,   denoise)
   blurD = mix(gauss,  box,   denoise)
2) unsharp:  c = cD + sharp * (cD - blurD)
3) bright -> contrast (pivot 0.5) -> saturation -> warm
4) shadow / highlight  (masks POST-warm CLAMPED luma se)
5) vignette: MULTIPLICATIVE, LINEAR radius, smooth(0.20, 0.80)   [crops par OFF]
6) ek hi round + clamp — koi intermediate int truncation nahi
```

### 3-10) [Same as v2.6.3 items 3-10 above — color parity fixes]

### 11) 4K LIVE LOOK — ❌ NOT IMPLEMENTED in v2.6.2 (only isDirectMode() getter added)
- Fixed in v2.6.3 with full watchdogs, guards, forceDirect(), uBicubic CPU decision.

---

## v2.5.13 (2513) — 2026-12-02 — colour fidelity + filters back to v2.5.6
**BUILD VERIFIED** (assembleDebug + assembleRelease, R8 + shrinkResources + lintVitalRelease pass).
Cert SHA-256 `328c0464…0138b` unchanged → installs over v2.5.12 as UPDATE.
APK: `TRUE_NAIN_ESSENTIAL\TRUE_NAIN_v2.5.13_RELEASE\TRUE_NAIN_v2.5.13_FINAL.apk`
SHA-256 `62e72fc22d953bc5e01b0429f0a066f944ab12f25bf2338ec204bf22f5882258`
**DEVICE VERIFIED: NO — S9+ self-test pending.**

### 1) Colour fidelity — Media Player live == saved PNG / Frame
- `ColorGrade.grade()`: Color Correction ON = preset REPLACE (`preset<=0` check se PEHLE,
  is liye correction "Original" par bhi lagta hai).
- Canonical order **brightness → contrast** (GL shader reference). Pehle Java
  contrast→brightness tha → farq = `brightness × (contrast−1)`; slider extremes par
  **127 levels** (aadhi range) tak MP-vs-SAVE ka farq.
- Shadow/Highlight mask ab **nayi luminance** par (saturation + temperature ke BAAD
  recompute) — pehle purani luminance par tha → mask galat pixels par.
- **warm (p[3]) RESTORED**: v2.5.8 ne 16-param extension mein warm chhod diya tha →
  "Warm"/"Cool" presets mein koi warmth/coolness nahi tha. Ab `warm = p[3] + p[14]`.
- Coefficients exact: warm `20f → 20.4f`, shadow/high `26f → 25.5f` (= GLSL 0.08 / 0.10).
- `ColorGrade.gradeCustom()` poora GL shader ka **exact mirror** (0..1 float space).

### 2) Filters → v2.5.6 jaisa wapas (owner: "sare filter kharab ho gaye")
- PRESETS table wapas v2.5.6 ki **8-param** values (Original, HDR+, Cinematic, Vivid,
  Warm, Cool). v2.5.8 ke 15 creative presets (Sepia/Black&White/Cyberpunk/…) AUR
  classic presets ke extended params (exposure/vibrance/grain/tint/highlights/shadows)
  REMOVE — woh MP-live se match nahi karte the.
- GLSL sharpen v2.5.6 formula par restore:
  `effSharp = (uZoom > 1.5) ? max(uSharp, 0.30) : uSharp;` → `c = c + (c - blur) * effSharp;`
  (pehle `uSharp*0.35` + halo-clamp tha → preset sharpening **2.86× kam**, filters soft/kharab).
- NEW (zoom quality): magnification-driven **EXTRA** sharpen, sirf zoom par —
  `magAmt = clamp((uMag−1)*0.55, 0, 0.85)`, halo-guarded. 1x par `magAmt=0` → filters
  bilkul v2.5.6 jaisa.
- `uMag` = magnification (screen px per source px) = `liveZoom × (letterboxWidth / sourceWidth)`,
  renderer ke andar khud compute → MainActivity unchanged.

### 3) Color Correction — LIVE, non-modal (owner: "Done se lock mat karo")
- AlertDialog (modal + screen dim) ki jagah **non-modal bottom panel**: `dim=0`,
  `FLAG_DIM_BEHIND` clear → video upar poori tarah dikhta hai.
- Slider chhate hi turant LIVE apply (MP GL shader + Frame background re-grade).
- **"Done" button REMOVE** — koi commit/lock nahi. Buttons: Reset + Close
  (Close panel chhupata hai, values live rehti hain).

### 4) SharpScale / Frame Mode zoom
- Naya 4-arg overload `scale(src,dw,dh,magnification)` + magnification-driven adaptive
  unsharp (halo guard); 3-arg overload `magnification=1` par delegate karta hai.
- **4096 cap HATA** → byte budget (12M px) → DeX/4K par bhi chalta hai.
- `MainActivity.onFrameSettledSharp()`: `SharpScale.scale(region,dw,dh,screenScale)`.

### 5) Build hygiene
- versionCode 2512→2513, versionName 2.5.12→2.5.13.
- v2.6.1 "Photo Editor" feature ka WIP (doosre session ka kaam) build se EXCLUDE kiya
  gaya — files DELETE nahi, park ki gayi hain:
  `TRUE_NAIN_ESSENTIAL\.zwork\v261_photoeditor_parked\`

### Known remaining divergence (report mein note kiya gaya)
- GLSL **vignette multiply** karta hai (`c *= 1−uVig·…`), Java **subtract** karta hai
  (`r -= v·120f`) → HDR+ (vig 0.10) / Cinematic (vig 0.20) par MP-live vs SAVE ke
  frame-edges alag. v2.5.6 faithful rakha gaya hai — fix alag task.

---

## v2.4.7 (247) — 2026-11-20 05:12 commit (FINAL, this build)
**What changed (zoom-matrix fix + 3 pack bug fixes):**
- **BUG1 rotate-black**: Frame Mode rotate black-screen fix — visible-rect intersect check, settled refresh, same-rotation crop reuse
- **BUG2 auto-zoom**: relayout never schedules settle; no-op when unchanged; stable zoom across layout changes
- **BUG3 4K**: error toast with what/extra + codec/resolution/fps info + auto Frame-mode fallback when Media Player cannot play
- **Zoom matrix order fix** (Frame draw + getBitmapVisibleRect) — the "zoom ajeeb" shift
- 360 button addView fix (both bars) + rotate resets zoom
- TN360 debug logging

**Known bugs:** see `docs/KNOWN_ISSUES.md` (Bug 1 second-video crash UNCONFIRMED, ghosting UNCONFIRMED, 4K long-video OPEN, landscape pill clip OPEN)

**Status:** CODE REVIEWED + BUILD VERIFIED (this release). DEVICE VERIFIED pending (03_LIVE_TEST_CHECKLIST.md).

---

## v2.4.6 — intermediate builds A/B/C/D + next (2026-11-20)
Build A `ca79cc9f…c8c633` (shader-bug build) → build B `a94499bc…42fe8e` (shader fix) → build C `98c72cff…3356c` (TN360 logging) → build D `48478ee8…55526` (rotate-resets-zoom) → next `2f3eb34d…cc62` (zoom-matrix fix) — **superseded by v2.4.7** which contains all of these + BUG1/2/3 fixes. Details:

**What changed across A→next:**
- **Phase 1 Zoom:** ZoomController (single zoom/pan engine) integrated in BOTH modes; settled bicubic sharp crop (SharpScale); old pinch/pan/wheel removed; fallback keeps approved gestures
- **Phase 2 Quality Look:** ColorGrade denoise→sharpen(zoom-aware)→colour; GL bicubic when zoomed; GL lifecycle fixes
- **360/Fine Rotate:** drag-rotate mode; label changed ⟲ → font-proof `360`
- 360 button addView fix (both bars) + rotate-resets-zoom (came in D/next)

**Known bugs at build D/next:** rotate-black (fixed in 2.4.7 BUG1), auto-zoom loop (fixed 2.4.7 BUG2), 4K long-video (improved 2.4.7 BUG3), second-video crash Bug 1 (OPEN)

**Status:** CODE REVIEWED + BUILD VERIFIED. Gesture tests (±1/±5) PASSED on emulator (frame counter verified).

---

## v2.4.6 — build D (48478ee8…a55526, 2026-11-20 03:17)
**What changed:**
- **360 button FIXED + visible** in Frame Mode AND Media Player top pills — root cause: the button was created but `pill.addView(fineRot,…)` was never called (integration lines lost in an external file overwrite). Label is the font-proof text `360` (the old ⟲ glyph rendered blank on Samsung fonts)
- `cyclePlayerRotation` zoom-reset preparation
- TN360 debug logging groundwork

**Known bugs at this build:**
- Frame Mode zoom shift after seek + settle (fixed in next build, above)
- Rotate + zoom combo produced upside-down close-ups (fixed in next build, above)

**Status:** CODE REVIEWED + BUILD VERIFIED + DEVICE SEEN (owner recording shows the button now renders).

---

## v2.4.6 — build C (98c72cff…3356c, 2026-11-20 02:06)
**What changed:**
- **GL shader crash FIXED** — build D-1 (below) had a duplicate `vec3 c` declaration in the bicubic fragment shader; every video open crashed on the GL thread (`GL shader: ERROR: 0:35: 'c' : redefinition`). Owner hit this on their phone.
- Frame Mode 360 toggle troubleshooting groundwork (TN360 logging came later)

**Known bugs at this build:**
- 360 button still invisible on phone (addView fix not in this build yet — see v2.4.6 build D)

**Status:** CODE REVIEWED + BUILD VERIFIED + zero-crash verified on emulator (video open, GL compile, 10s soak).

---

## v2.4.6 — builds A/B (a94499bc…42fe8e shader-fixed, first build ca79cc9f…c8c633 shader-buggy, 2026-11-18)
**What changed (the pack — 3 phases):**
- **Phase 1 Zoom:** ZoomController (single zoom/pan engine) integrated in BOTH Media Player and Frame Mode; settled (300 ms) bicubic sharp crop (new `SharpScale.java`, Catmull-Rom); old pinch/pan/wheel code removed; fallback pattern keeps approved gestures
- **Phase 2 Quality Look:** ColorGrade reordered denoise → sharpen(zoom-aware) → colour + vignette; GL shader got Catmull-Rom bicubic sampling when zoomed (uZoom > 1.3); GL lifecycle fixes (glResume on activity resume, surface re-attach on recreate)
- **Phase 3 Seek/Memory:** keyframe-first seek (SYNC immediate + 350 ms CLOSEST refine with generation guard); onDestroy shutdown moved to a background thread (12 s main-thread ANR risk removed); onTrimMemory clears frame cache + bitmap pool; prefetch budget seeded with the REAL frame size (4K no longer assumes 1080p)
- **360/Fine Rotate:** drag-rotate mode (⟲ icon toggles; drag = free rotation; arrow keys ±1°)
- 360 button label later changed from the ⟲ glyph to the font-proof text `360`

**Known bugs at these builds:**
- Build A (ca79cc9f): duplicate `vec3 c` shader declaration → crash on every video open (owner hit it on their phone) — fixed in build B/C
- 360 top-pill button invisible on phone — the `pill.addView(fineRot,…)` line was missing in both top bars (fixed in v2.4.6 build D + the addView fix landed 2026-11-20)
- Zoom-shift after seek+settle (fixed 2026-11-20, see "next build")

**Status:** CODE REVIEWED + BUILD VERIFIED. Gesture tests (±1/±5) PASSED on emulator with the Phase-1 build (frame counter 7974↔7973→7968→7973).

---

## v2.4.5 (245) — 93cf68f0…f44642c (2026-11-18)
**What changed:**
- Fine Rotate drag mode (⟲ toggle, drag + arrow keys ±1°) — owner request after a Windows-Photos-style comparison
- Frame Mode fullscreen: nav controls hide (tap brings compact controls back)
- ±10/±5 instant movement: intermediate frames walk through the decode queue (no more stop-then-jump)
- The v2.4.5 state was audited statically by an external agent (no device test): findings recorded in `docs/rules/01_AUDIT_FINDINGS_v2.4.5.md` — including the then-missing `glUseProgram` call that made the whole Quality Look GL pipeline inert

**Known bugs at v2.4.5 (led to the v2.4.6 pack work):**
- Zoom/pan logic spread across MainActivity; no unified zoom engine
- Far seek (1 min → 6 min) could hang; 4K long videos could crash
- onDestroy awaited executors on the main thread (up to ~12 s ANR risk)
- No onTrimMemory handler; prefetch window assumed 1080p frame size
- GLSurfaceView lifecycle: no onResume path (black/frozen risk after home/back/screen-off)
- Quality Look sharpen ran on raw noisy pixels (amplified blocks at zoom)
- Trim & Merge audio retention unverified

**Status:** released + owner-tested on phone (recordings exist); the audit above is CODE REVIEWED only.

---

## v2.0.7 — TRUE_NAIN_v2.0.7_RELEASE (2026-10-21 era)
**What changed (from the audit-fix docs shipped with the source):**
- The four issues from `FOUR_ISSUES_AUDIT_2026-10-21.md` were fixed (see that file + `AUDIT_FIX_REPORT_2026-10-21.md` in the repo)
- Source hand-off notes in `START_HERE_SOURCE_HANDOFF.md` / `UPDATED_SOURCE_NOTES_2026-10-21.md`
- Security posture of the era: offline, minimal permissions, not debuggable, backup off, cleartext off

**Known limitations then:** documented in `REV3_AUDIT_STATUS.md` / `VERIFICATION.md` (repo files).

**Status:** historical release; APK + SHA live in the local release folders (see `TRUE_NAIN_v2.0.7_RELEASE\`).

---

## Earlier versions (v2.0.2 … v2.4.4)
Summaries live in `ADVANCED_UPDATE_NOTES.md`, `IMPLEMENTATION_SUMMARY.md`, `BUILD_STATUS_AND_REQUIREMENTS.md`, `FINAL_UI_UX_LOCK.md` (repo files) and the Git history. Per-version APKs are in the local `Desktop\ZCode\Apk\TRUE_NAIN_vX.X.X_RELEASE\` folders.
