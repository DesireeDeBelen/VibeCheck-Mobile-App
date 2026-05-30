package com.debelen.vibecheck.utils;

import android.content.Context;

/**
 * Utils
 * ------
 * Shared helper methods used across the app.
 */
public final class Utils {

    private Utils() {
    }

    /**
     * Converts a dp (density-independent pixel) value to actual screen pixels.
     * Needed for any Android method that requires pixel values at runtime.
     *
     * @param context any valid Context
     * @param dp      the value in dp to convert
     * @return the equivalent value in pixels, rounded to the nearest integer
     */
    public static int dpToPx(Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}