# TRUE NAIN — Known Issues

Status labels: OPEN / FIXED (in build X, needs device verify) / WONT-FIX (owner decision) / UNCONFIRMED.

| # | Issue | Status |
|---|---|---|
| 1 | **Frame Mode: black screen after rotate** — owner-reported; suspected draw-matrix composition (v2.4.6 matrix-order fix may have corrected it — needs repro on the latest build) | OPEN (needs repro on latest build) |
| 2 | **Zoom changes by itself** — zoom loop suspected between ZC relayout and the settle path when regions change | OPEN (needs repro; v2.4.6 matrix fix removed one known contributor) |
| 3 | **4K ~15 min video does not play in Media Player** — >1440p routes to the DIRECT engine; long 4K files still fail on the owner's device | OPEN (device-specific; needs phone logcat) |
| 5 | **Second video open after a full first video → crash (Bug 1)** — never reproduced on the emulator; needs phone logcat | FIXED in v2.8.3 (regrade coalescing + stale player state clear) |
| 10 | **Player bottom-right actions pill clipped in landscape** (FPS/SAVE merged, ＋ half-cut at the screen edge) | WONT-FIX (design choice — compact pill row) |

### v2.8.3 fixes (code-audit only; runtime NOT RUN)

1. **4GB+ video open** — removed premature DIRECT reroute; GL engine now handles all sizes within GL_MAX_PIXELS guard.
2. **Filter persist** — `onVideoOpened` reset removed; `applyFrameState()` custom-aware.
3. **Color Correction drag** — per-tick regrade removed; coalescing via `regradePending/cdirty` ensures ≤1 pending task.
4. **Frame controls auto-hide** — changed 3s → 15s (reduced accidental dismissal).

## Fixed in the v2.4.6 line (for history)

- GL shader crash: duplicate `vec3 c` in the bicubic fragment shader (build D-1 → fixed build C+)
- **glUseProgram never called** — the whole Quality Look GL pipeline was inert since the shader existed (fixed by the external session; also made the emulator player render visibly)
- 360 button missing from both top pills (addView missing) — fixed 2026-11-20
- onDestroy main-thread executor wait (12 s ANR risk) — background shutdown
- No onTrimMemory — cache now trims on memory pressure
- Prefetch budget assumed 1080p — now seeded with the real frame size
- Seek hang on far jumps — keyframe-first + 350 ms exact refine
- Frame Mode layout sideways/clipped in landscape — orientation rebuild fix
- Player black screen on the emulator (SwiftShader) — resolved by the glUseProgram fix (was previously believed to be an emulator-only limitation; the fix made GL render there too)
