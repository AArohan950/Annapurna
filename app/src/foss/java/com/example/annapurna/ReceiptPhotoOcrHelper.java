// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.net.Uri;

import java.util.concurrent.Executor;

/**
 * Tracker free FOSS stub used when building with {@code -Pfoss=true}.
 * Photo OCR requires bundled ML Kit binaries excluded from F-Droid builds;
 * callers gracefully keep manual and plain text bill import fully functional.
 */
public final class ReceiptPhotoOcrHelper {

    public interface Callback {
        void onTextRecognized(String rawText);
        void onError(Exception error);
    }

    private ReceiptPhotoOcrHelper() {
    }

    public static void recognizeTextFromUri(
            Context context, Uri imageUri, Executor executor, Callback callback) {
        if (callback == null) return;
        callback.onError(new UnsupportedOperationException(
                "Receipt photo OCR is disabled in the tracker free FOSS build. Use Paste bill text instead."));
    }

    static int computeInSampleSize(int width, int height, int maxDim) {
        int sample = 1;
        int longest = Math.max(width, height);
        while (longest / sample > maxDim) {
            sample *= 2;
        }
        return sample;
    }
}
