package com.truenain.app;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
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
 * v2.6.1: Full-screen photo editor (Samsung-Gallery style) — image ke ek side par
 * ROTATE (left/right) + ZOOM (in/out) icons, pinch-to-zoom, drag-to-pan,
 * SAVE → agla image (multi-select) ya done.
 */
public final class PhotoEditorActivity extends Activity {

    private static final String TAG = "PhotoEditor";
    private static final float MIN_SCALE = 0.3f;
    private static final float MAX_SCALE = 8.0f;

    private ImageView imageView;
    private TextView titleView;
    private TextView counterView;
    private Matrix matrix = new Matrix();
    private float scale = 1f;
    private float translateX = 0f;
    private float translateY = 0f;
    private int rotation = 0;                       // 0/90/180/270
    private Bitmap originalBitmap;
    private Bitmap workingBitmap;                   // rotation baked-in copy
    private GestureDetector gestureDetector;
    private ScaleGestureDetector scaleGestureDetector;
    private boolean isDragging = false;
    private float lastTouchX, lastTouchY;

    private ArrayList<Uri> imageUris = new ArrayList<>();
    private int currentIndex = 0;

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

        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(MotionEvent e) { resetView(); return true; }
        });
        scaleGestureDetector = new ScaleGestureDetector(this,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                float focusX = d.getFocusX(), focusY = d.getFocusY();
                float next = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale * d.getScaleFactor()));
                if (next != scale) {
                    float f = next / scale;
                    translateX = focusX - (focusX - translateX) * f;
                    translateY = focusY - (focusY - translateY) * f;
                    scale = next;
                    updateMatrix();
                }
                return true;
            }
        });

        imageView.setOnTouchListener((v, event) -> {
            scaleGestureDetector.onTouchEvent(event);
            gestureDetector.onTouchEvent(event);
            if (scaleGestureDetector.isInProgress()) return true;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastTouchX = event.getX(); lastTouchY = event.getY(); isDragging = true; return true;
                case MotionEvent.ACTION_MOVE:
                    if (isDragging && scale > 1.01f) {
                        translateX += event.getX() - lastTouchX;
                        translateY += event.getY() - lastTouchY;
                        lastTouchX = event.getX(); lastTouchY = event.getY();
                        updateMatrix();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isDragging = false; return true;
            }
            return false;
        });

        findViewById(R.id.btnRotateLeft).setOnClickListener(v -> rotateImage(-90));
        findViewById(R.id.btnRotateRight).setOnClickListener(v -> rotateImage(90));
        findViewById(R.id.btnZoomIn).setOnClickListener(v -> zoomByFactor(1.25f));
        findViewById(R.id.btnZoomOut).setOnClickListener(v -> zoomByFactor(0.8f));
        findViewById(R.id.btnReset).setOnClickListener(v -> resetView());
        findViewById(R.id.btnSave).setOnClickListener(v -> saveImage());
        findViewById(R.id.btnClose).setOnClickListener(v -> finish());

        loadCurrentImage();
    }

    private void loadCurrentImage() {
        Uri uri = imageUris.get(currentIndex);
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, o);
            }
            if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("Not a readable image");
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= 2560) sample *= 2;
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, d);
            }
            if (bmp == null) throw new IOException("Image could not be decoded");
            originalBitmap = bmp;
            workingBitmap = bmp;

            String name = uri.getLastPathSegment();
            if (name != null && name.contains("/")) name = name.substring(name.lastIndexOf('/') + 1);
            titleView.setText(name != null ? name : "Photo Editor");
            counterView.setText((currentIndex + 1) + " / " + imageUris.size());
            resetView();
        } catch (IOException e) {
            Log.e(TAG, "load failed", e);
            Toast.makeText(this, "Could not open image: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void updateMatrix() {
        matrix.reset();
        matrix.postScale(scale, scale, imageView.getWidth() / 2f, imageView.getHeight() / 2f);
        matrix.postTranslate(translateX, translateY);
        imageView.setImageMatrix(matrix);
    }

    /** Rotation pixels mein bake hoti hai (save asli rotated hona chahiye). */
    private void rotateImage(int delta) {
        if (workingBitmap == null) return;
        int next = (rotation + delta) % 360;
        if (next < 0) next += 360;
        try {
            Matrix m = new Matrix();
            m.postRotate(delta, workingBitmap.getWidth() / 2f, workingBitmap.getHeight() / 2f);
            Bitmap rot = Bitmap.createBitmap(workingBitmap, 0, 0,
                    workingBitmap.getWidth(), workingBitmap.getHeight(), m, true);
            if (rot != null && rot != workingBitmap) {
                if (workingBitmap != originalBitmap && !workingBitmap.isRecycled()) workingBitmap.recycle();
                workingBitmap = rot;
            }
            rotation = next;
            scale = 1f; translateX = 0f; translateY = 0f;
            imageView.setImageBitmap(workingBitmap);
            updateMatrix();
        } catch (OutOfMemoryError e) {
            Toast.makeText(this, "Image too large to rotate", Toast.LENGTH_SHORT).show();
        }
    }

    private void zoomByFactor(float factor) {
        float next = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale * factor));
        if (next != scale) {
            float cx = imageView.getWidth() / 2f, cy = imageView.getHeight() / 2f;
            translateX = cx - (cx - translateX) * (next / scale);
            translateY = cy - (cy - translateY) * (next / scale);
            scale = next;
            updateMatrix();
        }
    }

    private void resetView() {
        scale = 1f; translateX = 0f; translateY = 0f;
        if (originalBitmap != null && workingBitmap != originalBitmap && !workingBitmap.isRecycled()) {
            workingBitmap.recycle();
        }
        workingBitmap = originalBitmap;
        rotation = 0;
        imageView.setImageBitmap(workingBitmap);
        updateMatrix();
    }

    private void saveImage() {
        if (workingBitmap == null) { Toast.makeText(this, "No image", Toast.LENGTH_SHORT).show(); return; }
        final Bitmap toSave = workingBitmap;
        new Thread(() -> {
            try {
                Bitmap out = renderToFullSize(toSave, scale, translateX, translateY);
                String name = "TRUE_NAIN_Edited_" + System.currentTimeMillis() + ".png";
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TRUE NAIN");
                v.put(MediaStore.Images.Media.IS_PENDING, 1);
                ContentResolver cr = getContentResolver();
                Uri dst = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (dst == null) throw new IOException("Could not create file");
                try (OutputStream os = cr.openOutputStream(dst)) {
                    if (os == null) throw new IOException("Cannot open output");
                    if (!out.compress(Bitmap.CompressFormat.PNG, 100, os)) throw new IOException("Write failed");
                }
                ContentValues done = new ContentValues();
                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                cr.update(dst, done, null, null);
                if (out != toSave && !out.isRecycled()) out.recycle();

                final boolean hasNext = currentIndex < imageUris.size() - 1;
                runOnUiThread(() -> {
                    Toast.makeText(this, "Saved → Pictures/TRUE NAIN", Toast.LENGTH_SHORT).show();
                    if (hasNext) {
                        currentIndex++;
                        loadCurrentImage();          // agla image — wahi rotate/save flow
                    } else {
                        finish();
                    }
                });
            } catch (IOException e) {
                Log.e(TAG, "save failed", e);
                runOnUiThread(() -> Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    /** Zoom/pan ke saath full-resolution copy render karta hai (cropped view). */
    private Bitmap renderToFullSize(Bitmap src, float s, float tx, float ty) {
        if (s <= 1.01f && Math.abs(tx) < 1f && Math.abs(ty) < 1f) return src;
        int w = src.getWidth(), h = src.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Matrix m = new Matrix();
        m.setScale(s, s, w / 2f, h / 2f);
        m.postTranslate(tx, ty);
        canvas.drawBitmap(src, m, null);
        return out;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (workingBitmap != null && workingBitmap != originalBitmap && !workingBitmap.isRecycled()) workingBitmap.recycle();
        if (originalBitmap != null && !originalBitmap.isRecycled()) originalBitmap.recycle();
    }
}
