package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.process.ByteProcessor;
import ij.process.FloatProcessor;

/**
 * Z-value based mask clipping operations.
 *
 * These operations unselect pixels in the mask based on their Z-values
 * in the height map (slice 1).
 */
public class ZClipping {

    /**
     * Unselects pixels where Z-value is outside the specified range.
     * NaN pixels are also unselected.
     *
     * @param imp Image with mask stack
     * @param zMin Minimum Z-value (inclusive)
     * @param zMax Maximum Z-value (inclusive)
     */
    public static void clipToZRange(ImagePlus imp, float zMin, float zMax) {
        // Auto-swap if needed
        if (zMin > zMax) {
            float temp = zMin;
            zMin = zMax;
            zMax = temp;
        }

        FloatProcessor zData = MaskStack.getZProcessor(imp);
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);

        int width = zData.getWidth();
        int height = zData.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float z = zData.getf(x, y);

                // Unselect if NaN or outside range
                if (Float.isNaN(z) || z < zMin || z > zMax) {
                    mask.set(x, y, MaskStack.UNSELECTED);
                }
            }
        }

        imp.updateAndDraw();
    }

    /**
     * Unselects pixels where the local gradient (slope) exceeds a threshold.
     * Uses 4-neighborhood (up, down, left, right) to calculate slope.
     * If any neighbor difference exceeds the threshold, the pixel is unselected.
     *
     * @param imp Image with mask stack
     * @param maxAngleDegrees Maximum allowed slope angle in degrees (1-89)
     * @param pixelSize Size of one pixel in world units (for proper slope calculation)
     */
    public static void clipToGradient(ImagePlus imp, float maxAngleDegrees, float pixelSize) {
        if (maxAngleDegrees <= 0 || maxAngleDegrees >= 90) {
            throw new IllegalArgumentException("Angle must be between 0 and 90 degrees (exclusive)");
        }
        if (pixelSize <= 0) {
            throw new IllegalArgumentException("Pixel size must be positive");
        }

        // Calculate Z-difference threshold from angle
        // tan(angle) = dZ / dX, so dZ = dX * tan(angle)
        // dX = pixelSize (distance between adjacent pixels)
        double threshold = pixelSize * Math.tan(Math.toRadians(maxAngleDegrees));

        FloatProcessor zData = MaskStack.getZProcessor(imp);
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);

        int width = zData.getWidth();
        int height = zData.getHeight();

        // Create temporary array to mark pixels to unselect
        // (we don't modify mask during iteration to avoid affecting neighbor checks)
        boolean[][] toUnselect = new boolean[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float z = zData.getf(x, y);

                // Skip NaN pixels
                if (Float.isNaN(z)) {
                    toUnselect[y][x] = true;
                    continue;
                }

                // Check 4-neighborhood
                boolean exceedsThreshold = false;

                // Up neighbor
                if (y > 0) {
                    float zUp = zData.getf(x, y - 1);
                    if (!Float.isNaN(zUp) && Math.abs(z - zUp) > threshold) {
                        exceedsThreshold = true;
                    }
                }

                // Down neighbor
                if (!exceedsThreshold && y < height - 1) {
                    float zDown = zData.getf(x, y + 1);
                    if (!Float.isNaN(zDown) && Math.abs(z - zDown) > threshold) {
                        exceedsThreshold = true;
                    }
                }

                // Left neighbor
                if (!exceedsThreshold && x > 0) {
                    float zLeft = zData.getf(x - 1, y);
                    if (!Float.isNaN(zLeft) && Math.abs(z - zLeft) > threshold) {
                        exceedsThreshold = true;
                    }
                }

                // Right neighbor
                if (!exceedsThreshold && x < width - 1) {
                    float zRight = zData.getf(x + 1, y);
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
                    mask.set(x, y, MaskStack.UNSELECTED);
                }
            }
        }

        imp.updateAndDraw();
    }

    /**
     * Unselects all NaN pixels in the mask.
     *
     * @param imp Image with mask stack
     */
    public static void clipNaN(ImagePlus imp) {
        FloatProcessor zData = MaskStack.getZProcessor(imp);
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);

        int width = zData.getWidth();
        int height = zData.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (Float.isNaN(zData.getf(x, y))) {
                    mask.set(x, y, MaskStack.UNSELECTED);
                }
            }
        }

        imp.updateAndDraw();
    }

    /**
     * Gets the Z-value range of currently selected pixels.
     *
     * @param imp Image with mask stack
     * @return float[2] with {min, max}, or {NaN, NaN} if no valid selected pixels
     */
    public static float[] getSelectedZRange(ImagePlus imp) {
        FloatProcessor zData = MaskStack.getZProcessor(imp);
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);

        int width = zData.getWidth();
        int height = zData.getHeight();

        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (mask.get(x, y) > 0) {
                    float z = zData.getf(x, y);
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
