package com.truenain.app;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;

/**
 * v2.6.7: Full-screen photo editor (Samsung-Gallery style).
 *
 * FIXES (v2.6.7):
 *  1. FIT-TO-SCREEN — image hamesha screen mein fit hoti hai (fitScale), native
 *     pixel size se nahi; view layout hote hi fit recalculate hota hai.
 *  2. SAVE = WYSIWYG — zoom/pan/rotate ka crop VIEW-SPACE se PHOTO-SPACE mein
 *     invert karke nikala jata hai → jo screen par dikhta hai wahi save hota hai;
 *     zoom-out par khaali kinare nahi (min zoom = fit).
 *  3. EXIF — Samsung photos ki EXIF orientation padhi jati hai (android.media.
 *     ExifInterface) aur decode ke baad pixels mein bake hoti hai.
 *  4. DOUBLE-SAVE — `saving` guard + buttons disable → 2 thread nahi, image skip nahi.
 *  5. CRASH DURING SAVE — save ke dauran rotate/reset/next sab block hote hain
 *     aur bitmap recycle nahi hota → save thread safe.
 *  6. MEMORY — next/prev image par purane bitmap RECYCLE hote hain (pehle leak tha).
 *  7. RESOLUTION — full-res decode kiya jata hai; memory na bane par hi
 *     downscale hota hai AUR user ko toast se BATAYA jata hai (chupke se nahi).
 *  8. NEXT / PREV — ◀ ▶ buttons (multi-select mein images ke beech jump).
 */
public final class PhotoEditorActivity extends Activity {

    private static final String TAG = "PhotoEditor";
    private static final float MAX_ZOOM = 8.0f;
    private static final int MAX_DECODE_EDGE = 4096;   // fallback cap (memory)

    private ImageView imageView;
    private TextView titleView;
    private TextView counterView;
    private View btnPrev, btnNext, btnSave, btnRotateLeft, btnRotateRight, btnZoomIn, btnZoomOut, btnReset;

    private final Matrix matrix = new Matrix();
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);

    private ArrayList<Uri> imageUris = new ArrayList<>();
    private int currentIndex = 0;

    private Bitmap sourceBitmap;      // decoded + EXIF-rotated (original pixels)
    private Bitmap rotatedBitmap;     // source + user rotation baked (90° steps)
    private int rotationQuarter = 0;  // 0..3 (user rotation)
    private float userScale = 1f;     // zoom factor RELATIVE to fit (min = 1 = fit)
    private float panX = 0f, panY = 0f;
    private float fitScale = 1f;
    private boolean sourceHasAlpha = false;
    private boolean saving = false;
    private boolean dirty = false;    // user ne kuch change kiya (unsaved)

    private GestureDetector gestureDetector;
    private ScaleGestureDetector scaleGestureDetector;
    private boolean isDragging = false;
    private float lastTouchX, lastTouchY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_editor);

        ArrayList<String> raw = getIntent().getStringArrayListExtra("uris");
        if (raw != null) {
            for (String s : raw) imageUris.add(Uri.parse(s));
        } else if (getIntent().getData() != null) {
            imageUris.add(getIntent().getData());
        }
        if (imageUris.isEmpty()) {
            Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        currentIndex = getIntent().getIntExtra("index", 0);
        if (currentIndex < 0 || currentIndex >= imageUris.size()) currentIndex = 0;

        imageView = findViewById(R.id.editorImageView);
        titleView = findViewById(R.id.editorTitle);
        counterView = findViewById(R.id.editorCounter);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        btnSave = findViewById(R.id.btnSave);
        btnRotateLeft = findViewById(R.id.btnRotateLeft);
        btnRotateRight = findViewById(R.id.btnRotateRight);
        btnZoomIn = findViewById(R.id.btnZoomIn);
        btnZoomOut = findViewById(R.id.btnZoomOut);
        btnReset = findViewById(R.id.btnReset);

        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(MotionEvent e) {
                if (!saving) resetView();
                return true;
            }
        });
        scaleGestureDetector = new ScaleGestureDetector(this,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                if (saving) return false;
                float next = clampScale(userScale * d.getScaleFactor());
                if (next != userScale) {
                    // pinch focus point ke around zoom
                    float f = next / userScale;
                    float focusX = d.getFocusX(), focusY = d.getFocusY();
                    float cx = imageView.getWidth() / 2f, cy = imageView.getHeight() / 2f;
                    panX = focusX - (focusX - (cx + panX)) * f - cx;
                    panY = focusY - (focusY - (cy + panY)) * f - cy;
                    userScale = next;
                    clampPan();
                    updateMatrix();
                    dirty = true;
                }
                return true;
            }
        });

        // v2.6.8: layout change (rotate/resize) par dobara fit-to-screen
        imageView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            computeFit(); clampPan(); updateMatrix();
        });

        imageView.setOnTouchListener((v, event) -> {
            if (saving) return true;                       // save ke dauran touch block
            scaleGestureDetector.onTouchEvent(event);
            gestureDetector.onTouchEvent(event);
            if (scaleGestureDetector.isInProgress()) return true;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastTouchX = event.getX(); lastTouchY = event.getY(); isDragging = true; return true;
                case MotionEvent.ACTION_MOVE:
                    if (isDragging && userScale > 1.001f) {
                        panX += event.getX() - lastTouchX;
                        panY += event.getY() - lastTouchY;
                        lastTouchX = event.getX(); lastTouchY = event.getY();
                        clampPan();
                        updateMatrix();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isDragging = false; return true;
            }
            return false;
        });

        btnRotateLeft.setOnClickListener(v -> { if (!saving) rotateImage(-90); });
        btnRotateRight.setOnClickListener(v -> { if (!saving) rotateImage(90); });
        btnZoomIn.setOnClickListener(v -> { if (!saving) zoomByFactor(1.25f); });
        btnZoomOut.setOnClickListener(v -> { if (!saving) zoomByFactor(0.8f); });
        btnReset.setOnClickListener(v -> { if (!saving) resetView(); });
        btnSave.setOnClickListener(v -> saveImage());
        findViewById(R.id.btnClose).setOnClickListener(v -> finish());
        btnPrev.setOnClickListener(v -> goToIndex(-1));
        btnNext.setOnClickListener(v -> goToIndex(+1));

        loadCurrentImage();
    }

    // ── image loading ────────────────────────────────────────────────────────

    private void loadCurrentImage() {
        releaseBitmaps();
        Uri uri = imageUris.get(currentIndex);
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, o);
            }
            if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("Not a readable image");

            Bitmap bmp;
            boolean downscaled = false;
            // 7) pehle FULL resolution — memory na bane par hi downscale + user ko batao
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = 1;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, d);
            } catch (OutOfMemoryError oom) {
                bmp = null;
            }
            if (bmp == null) {
                int sample = 1;
                while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= MAX_DECODE_EDGE) sample *= 2;
                d = new BitmapFactory.Options();
                d.inSampleSize = sample;
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    bmp = BitmapFactory.decodeStream(in, null, d);
                }
                downscaled = true;
            }
            if (bmp == null) throw new IOException("Image could not be decoded");

            // 3) EXIF orientation — Samsung photos sideways na hon
            int exifDeg = readExifDegrees(uri);
            if (exifDeg != 0) {
                Matrix em = new Matrix();
                em.postRotate(exifDeg);
                Bitmap rot = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), em, true);
                if (rot != null && rot != bmp) { bmp.recycle(); bmp = rot; }
            }

            sourceBitmap = bmp;
            sourceHasAlpha = bmp.hasAlpha();
            rotatedBitmap = bmp;                     // rotation 0 = source
            rotationQuarter = 0;

            String name = uri.getLastPathSegment();
            if (name != null && name.contains("/")) name = name.substring(name.lastIndexOf('/') + 1);
            titleView.setText(name != null ? name : "Photo Editor");
            counterView.setText((currentIndex + 1) + " / " + imageUris.size());

            resetView();
            // v2.6.8 FIX (black photo): fit matrix view LAYOUT ke baad lagta hai —
            // layout se pehle imageView 0×0 hota hai → matrix set nahi hota → photo
            // top-left par natural size mein dikhti (baaki screen black).
            imageView.post(() -> { computeFit(); clampPan(); updateMatrix(); });

            if (downscaled) {
                Toast.makeText(this, "Bari photo (" + o.outWidth + "×" + o.outHeight
                        + ") → memory ke liye " + bmp.getWidth() + "×" + bmp.getHeight()
                        + " par load hui", Toast.LENGTH_LONG).show();
            }
            updateNavButtons();
        } catch (IOException e) {
            Log.e(TAG, "load failed", e);
            Toast.makeText(this, "Could not open image: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** android.media.ExifInterface (is project mein AndroidX nahi hai). */
    private int readExifDegrees(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return 0;
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                case ExifInterface.ORIENTATION_TRANSPOSE:      return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:   return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                case ExifInterface.ORIENTATION_TRANSVERSE:     return 270;
                default: return 0;
            }
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    private void releaseBitmaps() {
        imageView.setImageBitmap(null);
        if (rotatedBitmap != null && rotatedBitmap != sourceBitmap && !rotatedBitmap.isRecycled()) rotatedBitmap.recycle();
        if (sourceBitmap != null && !sourceBitmap.isRecycled()) sourceBitmap.recycle();
        rotatedBitmap = null;
        sourceBitmap = null;
    }

    // ── view / matrix ────────────────────────────────────────────────────────

    private float clampScale(float s) {
        return Math.max(1f, Math.min(MAX_ZOOM, s));   // min = fit → khaali kinare nahi
    }

    /** v2.7.6: FIT default (wapas) — poori image screen mein fit, koi crop nahi.
     *  (v2.7.5 fill-screen regression tha: save WYSIWYG crop kar deta tha.) */
    private void computeFit() {
        if (rotatedBitmap == null || imageView.getWidth() == 0 || imageView.getHeight() == 0) return;
        int w = rotatedBitmap.getWidth(), h = rotatedBitmap.getHeight();
        fitScale = Math.min(imageView.getWidth() / (float) w, imageView.getHeight() / (float) h);
        if (fitScale <= 0f) fitScale = 1f;
    }

    /** pan ko image ke andar hi rakhta hai (image screen se bahar nahi jaati).
     *  With fill-scale (min zoom = 1 = fill), image is always >= screen size. */
    private void clampPan() {
        if (rotatedBitmap == null || imageView.getWidth() == 0) return;
        float shownW = rotatedBitmap.getWidth() * fitScale * userScale;
        float shownH = rotatedBitmap.getHeight() * fitScale * userScale;
        float maxX = Math.max(0f, (shownW - imageView.getWidth()) / 2f);
        float maxY = Math.max(0f, (shownH - imageView.getHeight()) / 2f);
        panX = Math.max(-maxX, Math.min(maxX, panX));
        panY = Math.max(-maxY, Math.min(maxY, panY));
    }

    private void updateMatrix() {
        if (rotatedBitmap == null) return;
        int w = rotatedBitmap.getWidth(), h = rotatedBitmap.getHeight();
        float vw = imageView.getWidth(), vh = imageView.getHeight();
        if (vw <= 0 || vh <= 0) return;
        matrix.reset();
        matrix.postTranslate(-w / 2f, -h / 2f);
        matrix.postScale(fitScale * userScale, fitScale * userScale);
        matrix.postTranslate(vw / 2f + panX, vh / 2f + panY);
        imageView.setImageMatrix(matrix);
    }

    private void zoomByFactor(float factor) {
        float next = clampScale(userScale * factor);
        if (next == userScale) return;
        float cx = imageView.getWidth() / 2f, cy = imageView.getHeight() / 2f;
        float f = next / userScale;
        panX = (panX + cx) * f - cx;
        panY = (panY + cy) * f - cy;
        userScale = next;
        clampPan();
        updateMatrix();
        dirty = true;
    }

    /** 90° steps — pixels mein bake (save mein exact orientation rahe). */
    private void rotateImage(int delta) {
        if (rotatedBitmap == null || sourceBitmap == null) return;
        int next = (rotationQuarter + (delta / 90) + 4) % 4;
        try {
            Bitmap base = rotatedBitmap;
            Matrix rm = new Matrix();
            rm.postRotate(delta);
            Bitmap rot = Bitmap.createBitmap(base, 0, 0, base.getWidth(), base.getHeight(), rm, true);
            if (rot != null && rot != base) {
                if (base != sourceBitmap && !base.isRecycled()) base.recycle();
                rotatedBitmap = rot;
            }
            rotationQuarter = next;
            userScale = 1f; panX = 0f; panY = 0f;
            computeFit();
            updateMatrix();
            dirty = true;
        } catch (OutOfMemoryError e) {
            Toast.makeText(this, "Image too large to rotate", Toast.LENGTH_SHORT).show();
        }
    }

    private void resetView() {
        if (sourceBitmap == null) return;
        if (rotatedBitmap != null && rotatedBitmap != sourceBitmap && !rotatedBitmap.isRecycled()) {
            rotatedBitmap.recycle();
        }
        rotatedBitmap = sourceBitmap;
        rotationQuarter = 0;
        userScale = 1f; panX = 0f; panY = 0f;
        dirty = false;
        imageView.setImageBitmap(rotatedBitmap);
        computeFit();
        updateMatrix();
    }

    // ── navigation ───────────────────────────────────────────────────────────

    private void updateNavButtons() {
        btnPrev.setEnabled(currentIndex > 0 && !saving);
        btnNext.setEnabled(currentIndex < imageUris.size() - 1 && !saving);
        btnPrev.setAlpha(currentIndex > 0 ? 1f : 0.35f);
        btnNext.setAlpha(currentIndex < imageUris.size() - 1 ? 1f : 0.35f);
    }

    /** 8) NEXT / PREV — unsaved changes ka warning. */
    private void goToIndex(int delta) {
        if (saving) return;
        int target = currentIndex + delta;
        if (target < 0 || target >= imageUris.size()) return;
        if (dirty) {
            Toast.makeText(this, "Is image ke changes save nahi hue — nayi image khol rahe hain",
                    Toast.LENGTH_SHORT).show();
        }
        currentIndex = target;
        loadCurrentImage();
    }

    // ── save ─────────────────────────────────────────────────────────────────

    private void saveImage() {
        // 4) double-save guard
        if (saving) return;
        if (rotatedBitmap == null) { Toast.makeText(this, "No image", Toast.LENGTH_SHORT).show(); return; }
        if (imageView.getWidth() == 0 || imageView.getHeight() == 0) return;

        saving = true;
        setControlsEnabled(false);

        final Bitmap src = rotatedBitmap;              // save thread ka safe snapshot
        final Matrix viewMatrix = new Matrix(matrix);  // display matrix ka copy
        final int viewW = imageView.getWidth();
        final int viewH = imageView.getHeight();

        new Thread(() -> {
            try {
                // 2) WYSIWYG crop — view-space → photo-space inverse
                Matrix inv = new Matrix(viewMatrix);
                if (!inv.invert(inv)) throw new IOException("Could not map crop");
                RectF crop = new RectF();
                inv.mapRect(crop, new RectF(0, 0, viewW, viewH));
                int bw = src.getWidth(), bh = src.getHeight();
                float l = Math.max(0f, crop.left), t = Math.max(0f, crop.top);
                float r = Math.min(bw, crop.right), bo = Math.min(bh, crop.bottom);
                int cw = Math.max(1, Math.round(r - l));
                int ch = Math.max(1, Math.round(bo - t));

                Bitmap out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(out);
                Matrix draw = new Matrix();
                draw.setTranslate(-l, -t);
                canvas.drawBitmap(src, draw, paint);

                // 7) chhoti file + quality — JPEG 95 (PNG sirf alpha wale image ke liye)
                boolean png = sourceHasAlpha;
                String name = "TRUE_NAIN_Edited_" + System.currentTimeMillis() + (png ? ".png" : ".jpg");
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Images.Media.MIME_TYPE, png ? "image/png" : "image/jpeg");
                v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TRUE NAIN");
                v.put(MediaStore.Images.Media.IS_PENDING, 1);
                ContentResolver cr = getContentResolver();
                Uri dst = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (dst == null) throw new IOException("Could not create file");
                try (OutputStream os = cr.openOutputStream(dst)) {
                    if (os == null) throw new IOException("Cannot open output");
                    boolean ok = png ? out.compress(Bitmap.CompressFormat.PNG, 100, os)
                                     : out.compress(Bitmap.CompressFormat.JPEG, 95, os);
                    if (!ok) throw new IOException("Write failed");
                }
                ContentValues done = new ContentValues();
                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                cr.update(dst, done, null, null);
                if (out != src && !out.isRecycled()) out.recycle();

                final int outW = cw, outH = ch;
                final boolean hasNext = currentIndex < imageUris.size() - 1;
                runOnUiThread(() -> {
                    saving = false;
                    setControlsEnabled(true);
                    dirty = false;
                    Toast.makeText(this, "Saved → Pictures/TRUE NAIN  (" + outW + "×" + outH + ")",
                            Toast.LENGTH_SHORT).show();
                    if (hasNext) {
                        currentIndex++;
                        loadCurrentImage();
                    } else {
                        finish();
                    }
                });
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "save failed", e);
                runOnUiThread(() -> {
                    saving = false;
                    setControlsEnabled(true);
                    Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    /** 5) save ke dauran buttons dead (crash + double-save dono safe). */
    private void setControlsEnabled(boolean enabled) {
        btnRotateLeft.setEnabled(enabled);
        btnRotateRight.setEnabled(enabled);
        btnZoomIn.setEnabled(enabled);
        btnZoomOut.setEnabled(enabled);
        btnReset.setEnabled(enabled);
        btnSave.setEnabled(enabled);
        updateNavButtons();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 5) save chal raha hai to recycle NAHI karo (save thread use kar raha hai)
        if (!saving) releaseBitmaps();
    }
}
