// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.net.Uri;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;
import java.util.concurrent.Executor;

/**
 * Fully offline receipt and bill photo OCR helper backed by bundled ML Kit
 * Text Recognition. Applies safe downsampling plus high contrast grayscale
 * preprocessing via {@link RecipeCraftMediaAndDiffUtil#createScanContrastColorMatrix()}
 * so faded thermal paper receipts read accurately with zero network traffic.
 */
public final class ReceiptPhotoOcrHelper {

    private static final int MAX_DIMENSION_PX = 1600;

    public interface Callback {
        void onTextRecognized(String rawText);
        void onError(Exception error);
    }

    private ReceiptPhotoOcrHelper() {
    }

    /** Loads, enhances, and recognizes text from a receipt or bill image Uri off the main thread. */
    public static void recognizeTextFromUri(
            Context context, Uri imageUri, Executor executor, Callback callback) {
        if (context == null || imageUri == null || callback == null) return;
        Context appCtx = context.getApplicationContext();
        executor.execute(() -> {
            Bitmap original = null;
            Bitmap enhanced = null;
            try {
                original = decodeDownsampledBitmap(appCtx, imageUri);
                if (original == null) {
                    callback.onError(new IllegalStateException("Could not decode image"));
                    return;
                }
                enhanced = applyContrastFilter(original);
                original.recycle();
                original = null;

                final Bitmap bitmapForOcr = enhanced;
                InputImage inputImage = InputImage.fromBitmap(bitmapForOcr, 0);
                TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
                recognizer.process(inputImage)
                        .addOnSuccessListener(result -> {
                            String text = result != null && result.getText() != null ? result.getText() : "";
                            recognizer.close();
                            bitmapForOcr.recycle();
                            callback.onTextRecognized(text);
                        })
                        .addOnFailureListener(err -> {
                            AppLog.warn("ReceiptOcr", "ML Kit text recognition failed", err);
                            recognizer.close();
                            bitmapForOcr.recycle();
                            callback.onError(err);
                        });
                enhanced = null;
            } catch (Exception e) {
                AppLog.warn("ReceiptOcr", "Failed preparing receipt image for OCR", e);
                if (original != null) original.recycle();
                if (enhanced != null) enhanced.recycle();
                callback.onError(e);
            }
        });
    }

    private static Bitmap decodeDownsampledBitmap(Context context, Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX);
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sampleSize;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }

    static int computeInSampleSize(int width, int height, int maxDim) {
        int sample = 1;
        int longest = Math.max(width, height);
        while (longest / sample > maxDim) {
            sample *= 2;
        }
        return sample;
    }

    private static Bitmap applyContrastFilter(Bitmap source) {
        Bitmap out = Bitmap.createBitmap(
                source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(
                RecipeCraftMediaAndDiffUtil.createScanContrastColorMatrix()));
        canvas.drawBitmap(source, 0f, 0f, paint);
        return out;
    }
}
