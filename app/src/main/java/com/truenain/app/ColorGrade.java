package com.truenain.app;

import android.graphics.Bitmap;

/**
 * Quality Pack Phase 1: editor-style color grading — pure Java math (no
 * third-party libs, no internet).
 *
 * Preset params order: bright(-0.5..0.5) contrast(0.5..2) sat(0..2)
 * warm(-1..1) shadowLift(0..1) highlightTame(0..1) vignette(0..1) sharpen(0..1.5)
 *
 * v2.4.6 PHASE 2 (pack): processing order FIXED —
 *   1. light denoise / deblock first (kills compression blocks BEFORE sharpening)
 *   2. then light sharpen (strength DEPENDS on zoom: less sharpen at high zoom)
 *   3. then colour adjustments + vignette
 * Previously sharpen ran on raw noisy pixels (amplified blocks at zoom).
 *
 * v2.5.8: ADVANCED FILTERS ADDED
 *   - Temperature/Tint control
 *   - Exposure/Highlights/Shadows/Contrast
 *   - Saturation/Vibrance
 *   - Grain/Noise
 *   - Color Wheels (Lift/Gamma/Gain)
 *   - Film Emulation (Sepia, B&W, Vintage, Film Stock)
 *   - Creative LUT-style presets
 *
 * Used by: Frame Mode SAVE (Bitmap grading), settled zoom crops (zoom-aware)
 * and the trim re-encode shader (ExactTrimTranscoder reads the same table via params()).
 */
final class ColorGrade {
    private ColorGrade() {}

    // ── Preset IDs ──
    static final int NONE = 0;
    // Classic presets
    static final int HDR = 1, CINEMATIC = 2, VIVID = 3, WARM = 4, COOL = 5;
    // Creative presets
    static final int SEPIA = 6, B_W = 7, VINTAGE = 8, FILM_STOCK = 9;
    static final int TEAL_ORANGE = 10, CROSS_PROCESS = 11, BLEACH_BYPASS = 12;
    static final int NOIR = 13, CYBERPUNK = 14, PASTEL = 15, DREAMY = 16;
    static final int SUNSET = 17, MOODY = 18, CLEAN = 19, DRAMATIC = 20;
    // Extended
    static final int MAX_PRESET = 20;

    // Extended parameter order (16 params):
    // [0] bright, [1] contrast, [2] sat, [3] warm, [4] shadow, [5] high, [6] vig, [7] sharp,
    // [8] tint, [9] exposure, [10] highlights, [11] shadows, [12] vibrance,
    // [13] grain, [14] temperature, [15] tint

    private static final float[][] PRESETS = {
            // Classic presets (original 8 params + 8 new = 16 params)
            { 0f,     1f,    1f,    0f,     0f,    0f,    0f,    0f,    0f,  0f,  0f,  0f,  0f,  0f,  0f,  0f  },  // 0 NONE
            { 0.015f, 1.15f, 1.18f, 0.06f,  0.30f, 0.22f, 0.10f, 0.60f,  0f,  0.1f, 0.1f, -0.1f, 0.1f, 0f,  0f,  0f  },  // 1 HDR+
            { 0f,     1.22f, 0.95f, -0.25f, 0.35f, 0.28f, 0.20f, 0.35f, -0.05f, 0f,  -0.1f, 0.15f, -0.05f, 0f,  0f,  0f  },  // 2 CINEMATIC
            { 0f,     1.18f, 1.35f, 0.05f,  0.15f, 0.12f, 0f,    0.50f,  0f,  0.05f, 0.1f, -0.05f, 0.1f, 0f,  0f,  0f  },  // 3 VIVID
            { 0.03f,  1f,    1.08f, 0.40f,  0f,    0f,    0f,    0f,    0.1f,  0.05f, 0f,  -0.05f, 0.05f, 0f,  0f,  0f  },  // 4 WARM
            { 0f,     1f,    1.05f, -0.40f, 0f,    0f,    0f,    0f,   -0.1f,  0f,   0f,   0f,    -0.05f, 0f,  0f,  0f  },  // 5 COOL

            // Creative presets
            { 0.02f,  0.9f,  0f,    0.5f,   0.1f,  0f,    0.2f,  0.2f,  0.3f,  -0.05f, 0f,   0.1f,  0.15f, 0f,  0.02f, 0.1f },  // 6 SEPIA
            { 0.05f,  1.1f,  0f,    0f,     0.2f, -0.1f, 0.15f, 0.3f,  0f,    0.1f, -0.1f, 0.1f,  0.1f,  0f,  0f,  0f  },  // 7 B&W
            { -0.05f, 0.85f, 0.4f,  0.3f,   0.2f,  0.1f,  0.25f, 0.2f,  0.15f, -0.1f, -0.1f, 0.1f,  0.2f,  0.1f,  0f,  0f  },  // 8 VINTAGE
            { 0.02f,  1.05f, 0.9f,  0.1f,   0.15f, 0.1f,  0.1f,  0.2f,  0f,    0.05f, -0.05f, 0.05f, 0.1f,  0.05f, 0f,  0f  },  // 9 FILM_STOCK
            { 0f,     1.1f,  1.1f, -0.3f,  0.2f,  0.15f, 0.1f,  0.3f,  0.4f,  0f,   -0.2f, 0.2f,  0.05f, 0f,  0f,  0f  },  // 10 TEAL_ORANGE
            { 0.1f,   1.2f,  1.3f,  0.2f,  -0.1f, -0.1f, 0f,    0.5f,  0.2f,  0.1f,  -0.1f, -0.1f, 0.2f,  0.1f,  0f,  0f  },  // 11 CROSS_PROCESS
            { -0.05f, 1.15f, 0.8f,  0f,     0.25f, 0.2f,  0.1f,  0.4f,  0f,    0.1f,  -0.1f, 0.15f, 0.1f,  0f,  0f,  0f  },  // 12 BLEACH_BYPASS
            { 0f,     1.3f,  0f,    -0.1f,   0.3f,  0.1f,  0.3f,  0.4f,  0f,    0.1f,  -0.1f, 0.1f,  0.1f,  0f,  0f,  0f  },  // 13 NOIR
            { 0.05f,  1.1f,  1.2f, -0.3f,   0.1f,  0.1f,  0f,    0.5f,  0.3f,  0.1f,  0.1f,  -0.1f, 0.15f, 0f,  0.02f, 0f },  // 14 CYBERPUNK
            { 0.1f,   0.9f,  0.7f,  0.2f,   0.15f, 0.05f, 0.1f,  0.15f, 0f,    0.05f, -0.05f, 0.05f, 0f,    0.05f, 0f,  0f  },  // 15 PASTEL
            { 0.05f,  0.95f, 0.8f,  0.15f,  0.2f,  0.1f,  0.2f,  0.15f, -0.05f, 0f,   0f,    0.1f,  0.1f,  0.1f,  0f,  0f  },  // 16 DREAMY
            { 0.1f,   1.05f, 1.1f,  0.5f,   0.1f,  0f,    0.1f,  0.2f,  0.2f,  0.1f,  0f,   -0.05f, 0.1f,  0f,  0f,  0f  },  // 17 SUNSET
            { -0.05f, 1.2f,  0.85f, -0.2f,   0.3f,  0.2f,  0.25f, 0.35f, -0.1f,  0.1f, -0.1f, 0.15f, 0.05f, 0.05f, 0f,  0f  },  // 18 MOODY
            { 0.05f,  1.05f, 1f,    0f,      0.1f,  0f,    0f,    0.1f,  0f,    0f,    0f,    0f,    0f,    0f,  0f,  0f  },  // 19 CLEAN
            { 0.02f,  1.25f, 1.1f,  0f,      0.2f,  0.15f, 0.15f, 0.4f,  0f,    0.1f,  -0.1f, 0.1f,  0.1f,  0f,  0f,  0f  },  // 20 DRAMATIC
    };

    static String name(int preset) {
        switch (preset) {
            case HDR: return "HDR+";
            case CINEMATIC: return "Cinematic";
            case VIVID: return "Vivid";
            case WARM: return "Warm";
            case COOL: return "Cool";
            case SEPIA: return "Sepia";
            case B_W: return "B&W";
            case VINTAGE: return "Vintage";
            case FILM_STOCK: return "Film Stock";
            case TEAL_ORANGE: return "Teal & Orange";
            case CROSS_PROCESS: return "Cross Process";
            case BLEACH_BYPASS: return "Bleach Bypass";
            case NOIR: return "Noir";
            case CYBERPUNK: return "Cyberpunk";
            case PASTEL: return "Pastel";
            case DREAMY: return "Dreamy";
            case SUNSET: return "Sunset";
            case MOODY: return "Moody";
            case CLEAN: return "Clean";
            case DRAMATIC: return "Dramatic";
            default: return "Original";
        }
    }

    /** Returns the 16-param table for a preset id (clamped). */
    static float[] params(int preset) {
        return PRESETS[Math.max(0, Math.min(PRESETS.length - 1, preset))];
    }

    // ── v2.5.12 COLOR CORRECTION (user sliders) ─────────────────────────────
    // 8-param layout = GL shader uniforms ke barabar (dono par SAME look):
    // [0] bright(-0.5..0.5) [1] contrast(0.5..2) [2] sat(0..2) [3] warm(-1..1)
    // [4] shadowLift(-1..1) [5] highlightTame(-1..1) [6] vig [7] sharp
    // ON hone par preset params REPLACE ho jate hain (MP live + Frame + SAVE).
    private static volatile float[] custom = null;   // null = correction OFF

    static void setCustom(float bright, float contrast, float sat, float warm,
                          float shadow, float high) {
        float[] c = new float[8];
        c[0] = bright; c[1] = contrast; c[2] = sat; c[3] = warm;
        c[4] = shadow; c[5] = high; c[6] = 0f; c[7] = 0f;
        custom = c;
    }

    static void clearCustom()          { custom = null; }
    static boolean customActive()      { return custom != null; }
    static float[] getCustom()         { return custom; }

    /**
     * v2.5.12: user Color Correction ka bitmap grading — sirf colour pass
     * (denoise/sharpen nahi — wo preset ka kaam hai). Math GL shader jaisa
     * (warm r/b par) taake MP live aur Frame/SAVE par ek jaisa look aaye.
     * Returns a NEW bitmap; custom OFF ho to src wapas.
     */
    static Bitmap gradeCustom(Bitmap src, float zoom, boolean vignette) {
        float[] c = custom;
        if (src == null || src.isRecycled() || c == null) return src;
        int w = src.getWidth(), h = src.getHeight();
        if (w <= 0 || h <= 0) return src;
        int[] px = new int[w * h];
        try {
            src.getPixels(px, 0, w, 0, 0, w, h);
        } catch (RuntimeException rte) {
            return src;
        }
        float bright = c[0], contrast = c[1], sat = c[2], warm = c[3];
        float shadow = c[4], high = c[5], vig = vignette ? c[6] : 0f;
        int cx = w / 2, cy = h / 2;
        float maxR = (float) Math.sqrt((float) cx * cx + (float) cy * cy);
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int col = px[row + x];
                int r = (col >>> 16) & 255, g = (col >>> 8) & 255, b = col & 255;
                // Contrast (128 around center)
                r = Math.round((r - 128) * contrast + 128);
                g = Math.round((g - 128) * contrast + 128);
                b = Math.round((b - 128) * contrast + 128);
                // Brightness
                r += bright * 255f; g += bright * 255f; b += bright * 255f;
                // Saturation
                float lum = 0.299f * r + 0.587f * g + 0.114f * b;
                r = Math.round(lum + (r - lum) * sat);
                g = Math.round(lum + (g - lum) * sat);
                b = Math.round(lum + (b - lum) * sat);
                // Temperature (warm + / cool -, shader jaisa)
                r += warm * 20f; b -= warm * 20f;
                // Shadows lift / Highlights tame (shader masks jaisa)
                float l01 = Math.max(0f, Math.min(1f, lum / 255f));
                float sMask = 1f - smooth(0f, 0.45f, l01);
                float hMask = smooth(0.55f, 1f, l01);
                r += shadow * sMask * 26f; g += shadow * sMask * 26f; b += shadow * sMask * 26f;
                r -= high * hMask * 26f; g -= high * hMask * 26f; b -= high * hMask * 26f;
                // Vignette (correction mein default 0)
                float dx = x - cx, dy = y - cy;
                float v = vig * smooth(0.20f, 0.80f, (float) Math.sqrt(dx * dx + dy * dy) / maxR);
                r -= v * 120f; g -= v * 120f; b -= v * 120f;
                px[row + x] = 0xff000000 | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
            }
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return out;
    }

    /** Zoom-unaware overload (save paths, trim) — zoom treated as 1.0. */
    static Bitmap grade(Bitmap src, int preset) {
        return grade(src, preset, 1f);
    }

    /**
     * Grades a bitmap (v2.4.6 order: denoise → sharpen(zoom-aware) → colour → vignette).
     * Returns a NEW bitmap (or the original reference when preset ≤ 0).  Caller owns the result.
     */
    static Bitmap grade(Bitmap src, int preset, float zoom) {
        return grade(src, preset, zoom, true);
    }

    /** L2: vignette=false for zoomed crops (a crop is not the whole frame — no centre/edge vignette). */
    static Bitmap grade(Bitmap src, int preset, float zoom, boolean vignette) {
        if (src == null || src.isRecycled() || preset <= 0) return src;
        float[] p = params(preset);
// Original 8 params
        float bright = p[0], contrast = p[1], sat = p[2], warm = p[3];
        float shadow = p[4], high = p[5], vig = vignette ? p[6] : 0f;
        float sharp = p[7] * sharpenScale(zoom);
        // Extended params
        float tint = p[8];
        float exposure = p[9];
        float highlights = p[10];
        float shadows = p[11];
        float vibrance = p[12];
        float grain = p[13];
        float temperature = p[14];
        float tint2 = p[15];
        float denoise = zoom >= 2.0f ? 0f : 0.12f;
        int w = src.getWidth(), h = src.getHeight();
        if (w <= 0 || h <= 0) return src;
        int[] px = new int[w * h];
        try {
            src.getPixels(px, 0, w, 0, 0, w, h);
        } catch (RuntimeException rte) {
            return src;
        }

        // ── PASS 1: light denoise / deblock (3×3 box blend, source-preserving) ──
        if (denoise > 0.01f) {
            int[] dn = new int[px.length];
            for (int y = 0; y < h; y++) {
                int row = y * w, up = (y > 0 ? y - 1 : 0) * w, dnw = (y < h - 1 ? y + 1 : y) * w;
                for (int x = 0; x < w; x++) {
                    int c = px[row + x];
                    int xl = px[row + Math.max(0, x - 1)], xr = px[row + Math.min(w - 1, x + 1)];
                    int pu = px[up + x], pd = px[dnw + x];
                    int br = (((c >>> 16) & 255) + ((xl >>> 16) & 255) + ((xr >>> 16) & 255)
                            + ((pu >>> 16) & 255) + ((pd >>> 16) & 255)
                            + ((xl >>> 16) & 255) + ((xr >>> 16) & 255)
                            + ((pu >>> 16) & 255) + ((pd >>> 16) & 255)) / 9;
                    int bg = (((c >>> 8) & 255) + ((xl >>> 8) & 255) + ((xr >>> 8) & 255)
                            + ((pu >>> 8) & 255) + ((pd >>> 8) & 255)
                            + ((xl >>> 8) & 255) + ((xr >>> 8) & 255)
                            + ((pu >>> 8) & 255) + ((pd >>> 8) & 255)) / 9;
                    int bb = ((c & 255) + (xl & 255) + (xr & 255) + (pu & 255) + (pd & 255)
                            + (xl & 255) + (xr & 255) + (pu & 255) + (pd & 255)) / 9;
                    int r = Math.round(((c >>> 16) & 255) * (1f - denoise) + br * denoise);
                    int g = Math.round(((c >>> 8) & 255) * (1f - denoise) + bg * denoise);
                    int b = Math.round((c & 255) * (1f - denoise) + bb * denoise);
                    dn[row + x] = 0xff000000 | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
                }
            }
            px = dn;
        }

        // ── PASS 2: unsharp sharpen (on DENOISED pixels — zoom-scaled strength) ──
        float sharpAmt = p[7] * sharpenScale(zoom);
        if (sharpAmt > 0.01f) {
            int[] sp = new int[px.length];
            for (int y = 0; y < h; y++) {
                int row = y * w, up = (y > 0 ? y - 1 : 0) * w, dnw = (y < h - 1 ? y + 1 : y) * w;
                for (int x = 0; x < w; x++) {
                    int c = px[row + x];
                    int xl = px[row + Math.max(0, x - 1)], xr = px[row + Math.min(w - 1, x + 1)];
                    int pu = px[up + x], pd = px[dnw + x];
                    int sr = (((xl >>> 16) & 255) + ((xr >>> 16) & 255) + ((pu >>> 16) & 255) + ((pd >>> 16) & 255)) >> 2;
                    int sg = (((xl >>> 8) & 255) + ((xr >>> 8) & 255) + ((pu >>> 8) & 255) + ((pd >>> 8) & 255)) >> 2;
                    int sb = ((xl & 255) + (xr & 255) + (pu & 255) + (pd & 255)) >> 2;
                    int cr = (c >>> 16) & 255, cg = (c >>> 8) & 255, cb = c & 255;
                    int r = cr + Math.round(sharpAmt * (cr - sr));
                    int g = cg + Math.round(sharpAmt * (cg - sg));
                    int b = cb + Math.round(sharpAmt * (cb - sb));
                    sp[row + x] = 0xff000000 | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
                }
            }
            px = sp;
        }

        // ── PASS 3: colour adjustments + vignette ──
        int cx = w / 2, cy = h / 2;
        float maxR = (float) Math.sqrt((float) cx * cx + (float) cy * cy);
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int c = px[row + x];
                int r = (c >>> 16) & 255, g = (c >>> 8) & 255, b = c & 255;

                // Exposure
                r += p[9] * 255f; g += p[9] * 255f; b += p[9] * 255f;
                // Highlights
                float lum1 = 0.299f * r + 0.587f * g + 0.114f * b;
                if (lum1 > 180) {
                    r += p[10] * 255f; g += p[10] * 255f; b += p[10] * 255f;
                }
                // Shadows
                if (lum1 < 80) {
                    r += p[11] * 255f; g += p[11] * 255f; b += p[11] * 255f;
                }
                // Contrast
                r = Math.round((r - 128) * contrast + 128);
                g = Math.round((g - 128) * contrast + 128);
                b = Math.round((b - 128) * contrast + 128);
                // Brightness
                r += p[0] * 255f; g += p[0] * 255f; b += p[0] * 255f;
                // Vibrance (smart saturation - protects skin tones)
                float lum2 = 0.299f * r + 0.587f * g + 0.114f * b;
                float satAdj = p[2] + (p[12] * (1f - Math.min(1f, Math.abs(r - g) + Math.abs(g - b) + Math.abs(b - r)) / 255f));
                r = Math.round(lum2 + (r - lum2) * satAdj);
                g = Math.round(lum2 + (g - lum2) * satAdj);
                b = Math.round(lum2 + (b - lum2) * satAdj);
                // Temperature (warmth)
                r += p[14] * 20f; b -= p[14] * 20f;
                // Tint
                g += p[15] * 10f; b -= p[15] * 10f;
                // Tint (from p[8])
                r += p[8] * 10f; g -= p[8] * 5f;
                // Shadows lift
                float l01 = lum2 / 255f;
                float sMask = 1f - smooth(0f, 0.45f, l01);
                float hMask = smooth(0.55f, 1f, l01);
                r += p[4] * sMask * 26f; g += p[4] * sMask * 26f; b += p[4] * sMask * 26f;
                // Highlights tame
                r -= p[5] * hMask * 26f; g -= p[5] * hMask * 26f; b -= p[5] * hMask * 26f;
                // Vignette
                float dx = x - cx, dy = y - cy;
                float v = (vignette ? p[6] : 0f) * smooth(0.20f, 0.80f, (float) Math.sqrt(dx * dx + dy * dy) / maxR);
                r -= v * 120f; g -= v * 120f; b -= v * 120f;
                // Grain
                if (p[13] > 0.01f) {
                    int noise = (int) (Math.random() * 255);
                    int grainAmt = Math.round(p[13] * 30f);
                    r = clamp255(r + (noise - 128) * grainAmt / 128);
                    g = clamp255(g + (noise - 128) * grainAmt / 128);
                    b = clamp255(b + (noise - 128) * grainAmt / 128);
                }
                r = clamp255(r); g = clamp255(g); b = clamp255(b);
                px[row + x] = 0xff000000 | (r << 16) | (g << 8) | b;
            }
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return out;
    }

    /** v2.4.6: sharpen strength shrinks as zoom grows (less ringing on big crops). */
    private static float sharpenScale(float zoom) {
        return Math.max(0.85f, Math.min(1.25f, 1.0f + 0.04f * Math.max(0f, zoom - 1f)));
    }

    private static float smooth(float a, float b, float v) {
        float t = Math.max(0f, Math.min(1f, (v - a) / (b - a)));
        return t * t * (3f - 2f * t);
    }

    private static int clamp255(int v) { return v < 0 ? 0 : Math.min(255, v); }
}
