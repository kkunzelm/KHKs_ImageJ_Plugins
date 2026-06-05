/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.process.ImageProcessor;

import de.kunzelmann.match3d.roi.MaskOverlay;

/**
 * Z-value based mask clipping operations.
 *
 * These operations unselect pixels in the mask based on their Z-values.
 */
public class ZClipping {

    /**
     * Unselects pixels where Z-value is outside the specified range.
     * NaN pixels are also unselected.
     *
     * @param imp Image with mask
     * @param zMin Minimum Z-value (inclusive)
     * @param zMax Maximum Z-value (inclusive)
     */
    public static void clipToZRange(ImagePlus imp, float zMin, float zMax) {
        if (!MaskStore.hasMask(imp)) {
            return;
        }

        if (zMin > zMax) {
            float temp = zMin;
            zMin = zMax;
            zMax = temp;
        }

        ImageProcessor ip = imp.getProcessor();
        byte[] mask = MaskStore.getMask(imp);
        int width = imp.getWidth();
        int height = imp.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float z = ip.getf(x, y);
                int index = y * width + x;

                if (Float.isNaN(z) || z < zMin || z > zMax) {
                    mask[index] = MaskStore.UNSELECTED;
                }
            }
        }

        // Auto-refresh overlay
        MaskOverlay.show(imp);
    }

    /**
     * Unselects pixels where the local gradient (slope) exceeds a threshold.
     *
     * @param imp Image with mask
     * @param maxAngleDegrees Maximum allowed slope angle in degrees (1-89)
     * @param pixelSize Size of one pixel in world units
     */
    public static void clipToGradient(ImagePlus imp, float maxAngleDegrees, float pixelSize) {
        if (!MaskStore.hasMask(imp)) {
            return;
        }

        if (maxAngleDegrees <= 0 || maxAngleDegrees >= 90) {
            throw new IllegalArgumentException("Angle must be between 0 and 90 degrees (exclusive)");
        }
        if (pixelSize <= 0) {
            throw new IllegalArgumentException("Pixel size must be positive");
        }

        double threshold = pixelSize * Math.tan(Math.toRadians(maxAngleDegrees));

        ImageProcessor ip = imp.getProcessor();
        byte[] mask = MaskStore.getMask(imp);
        int width = imp.getWidth();
        int height = imp.getHeight();

        // Temporary array to avoid modifying mask during iteration
        boolean[][] toUnselect = new boolean[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float z = ip.getf(x, y);

                if (Float.isNaN(z)) {
                    toUnselect[y][x] = true;
                    continue;
                }

                boolean exceedsThreshold = false;

                // Check 4-neighborhood
                if (y > 0) {
                    float zUp = ip.getf(x, y - 1);
                    if (!Float.isNaN(zUp) && Math.abs(z - zUp) > threshold) {
                        exceedsThreshold = true;
                    }
                }

                if (!exceedsThreshold && y < height - 1) {
                    float zDown = ip.getf(x, y + 1);
                    if (!Float.isNaN(zDown) && Math.abs(z - zDown) > threshold) {
                        exceedsThreshold = true;
                    }
                }

                if (!exceedsThreshold && x > 0) {
                    float zLeft = ip.getf(x - 1, y);
                    if (!Float.isNaN(zLeft) && Math.abs(z - zLeft) > threshold) {
                        exceedsThreshold = true;
                    }
                }

                if (!exceedsThreshold && x < width - 1) {
                    float zRight = ip.getf(x + 1, y);
                    if (!Float.isNaN(zRight) && Math.abs(z - zRight) > threshold) {
                        exceedsThreshold = true;
                    }
                }

                if (exceedsThreshold) {
                    toUnselect[y][x] = true;
                }
            }
        }

        // Apply the unselection
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (toUnselect[y][x]) {
                    mask[y * width + x] = MaskStore.UNSELECTED;
                }
            }
        }

        // Auto-refresh overlay
        MaskOverlay.show(imp);
    }

    /**
     * Unselects all NaN pixels in the mask.
     *
     * @param imp Image with mask
     */
    public static void clipNaN(ImagePlus imp) {
        if (!MaskStore.hasMask(imp)) {
            return;
        }

        ImageProcessor ip = imp.getProcessor();
        byte[] mask = MaskStore.getMask(imp);
        int width = imp.getWidth();
        int height = imp.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (Float.isNaN(ip.getf(x, y))) {
                    mask[y * width + x] = MaskStore.UNSELECTED;
                }
            }
        }

        // Auto-refresh overlay
        MaskOverlay.show(imp);
    }

    /**
     * Gets the Z-value range of currently selected pixels.
     *
     * @param imp Image with mask
     * @return float[2] with {min, max}, or {NaN, NaN} if no valid selected pixels
     */
    public static float[] getSelectedZRange(ImagePlus imp) {
        ImageProcessor ip = imp.getProcessor();
        byte[] mask = MaskStore.getMask(imp);
        int width = imp.getWidth();
        int height = imp.getHeight();

        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean selected = (mask == null) || (mask[y * width + x] == MaskStore.SELECTED);
                if (selected) {
                    float z = ip.getf(x, y);
                    if (!Float.isNaN(z)) {
                        if (z < min) min = z;
                        if (z > max) max = z;
                    }
                }
            }
        }

        if (min == Float.POSITIVE_INFINITY) {
            return new float[] { Float.NaN, Float.NaN };
        }

        return new float[] { min, max };
    }
}
