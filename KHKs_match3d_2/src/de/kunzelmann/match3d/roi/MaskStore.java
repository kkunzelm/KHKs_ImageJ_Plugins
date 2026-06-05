/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.process.FloatProcessor;
import ij.process.ImageProcessor;

/**
 * Memory-based storage for ROI masks.
 *
 * Masks are stored as byte arrays in ImagePlus properties, not as image slices.
 * This avoids display scaling conflicts when combining Z-data with greyanimate.
 *
 * Usage:
 * - MaskStore.create(imp) - create a new mask (all selected)
 * - MaskStore.hasMask(imp) - check if image has a mask
 * - MaskStore.isSelected(imp, x, y) - check if pixel is selected
 * - MaskStore.setSelected(imp, x, y, selected) - set pixel selection state
 */
public class MaskStore {

    /** Property key for storing mask in ImagePlus */
    private static final String MASK_PROPERTY = "ROI_MASK_DATA";

    /** Property key for storing mask dimensions */
    private static final String MASK_WIDTH_PROPERTY = "ROI_MASK_WIDTH";

    /** Value for selected pixels */
    public static final byte SELECTED = 1;

    /** Value for unselected pixels */
    public static final byte UNSELECTED = 0;

    /**
     * Creates a new mask for the image with all pixels selected.
     * If a mask already exists, it is replaced.
     *
     * @param imp Image to create mask for
     */
    public static void create(ImagePlus imp) {
        if (imp == null) {
            throw new IllegalArgumentException("ImagePlus cannot be null");
        }

        int width = imp.getWidth();
        int height = imp.getHeight();
        byte[] mask = new byte[width * height];

        // Initialize all pixels as selected
        for (int i = 0; i < mask.length; i++) {
            mask[i] = SELECTED;
        }

        imp.setProperty(MASK_PROPERTY, mask);
        imp.setProperty(MASK_WIDTH_PROPERTY, width);
    }

    /**
     * Checks if the image has a mask.
     *
     * @param imp Image to check
     * @return true if mask exists
     */
    public static boolean hasMask(ImagePlus imp) {
        if (imp == null) {
            return false;
        }
        return imp.getProperty(MASK_PROPERTY) != null;
    }

    /**
     * Gets the mask array for direct manipulation.
     * Returns null if no mask exists.
     *
     * @param imp Image with mask
     * @return byte array (0=unselected, 1=selected) or null
     */
    public static byte[] getMask(ImagePlus imp) {
        if (imp == null) {
            return null;
        }
        Object prop = imp.getProperty(MASK_PROPERTY);
        if (prop instanceof byte[]) {
            return (byte[]) prop;
        }
        return null;
    }

    /**
     * Gets the mask width (needed for index calculation).
     *
     * @param imp Image with mask
     * @return mask width, or 0 if no mask
     */
    public static int getMaskWidth(ImagePlus imp) {
        Object prop = imp.getProperty(MASK_WIDTH_PROPERTY);
        if (prop instanceof Integer) {
            return (Integer) prop;
        }
        return 0;
    }

    /**
     * Checks if a pixel is selected.
     *
     * @param imp Image with mask
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if selected, false if unselected or no mask
     */
    public static boolean isSelected(ImagePlus imp, int x, int y) {
        byte[] mask = getMask(imp);
        if (mask == null) {
            return true; // No mask means all selected
        }
        int width = getMaskWidth(imp);
        int index = y * width + x;
        if (index < 0 || index >= mask.length) {
            return false;
        }
        return mask[index] == SELECTED;
    }

    /**
     * Sets the selection state of a pixel.
     *
     * @param imp Image with mask
     * @param x X coordinate
     * @param y Y coordinate
     * @param selected true to select, false to unselect
     */
    public static void setSelected(ImagePlus imp, int x, int y, boolean selected) {
        byte[] mask = getMask(imp);
        if (mask == null) {
            return;
        }
        int width = getMaskWidth(imp);
        int index = y * width + x;
        if (index >= 0 && index < mask.length) {
            mask[index] = selected ? SELECTED : UNSELECTED;
        }
    }

    /**
     * Selects all pixels in the mask.
     *
     * @param imp Image with mask
     */
    public static void selectAll(ImagePlus imp) {
        byte[] mask = getMask(imp);
        if (mask == null) {
            return;
        }
        for (int i = 0; i < mask.length; i++) {
            mask[i] = SELECTED;
        }
    }

    /**
     * Unselects all pixels in the mask.
     *
     * @param imp Image with mask
     */
    public static void unselectAll(ImagePlus imp) {
        byte[] mask = getMask(imp);
        if (mask == null) {
            return;
        }
        for (int i = 0; i < mask.length; i++) {
            mask[i] = UNSELECTED;
        }
    }

    /**
     * Inverts the mask (selected becomes unselected and vice versa).
     *
     * @param imp Image with mask
     */
    public static void invert(ImagePlus imp) {
        byte[] mask = getMask(imp);
        if (mask == null) {
            return;
        }
        for (int i = 0; i < mask.length; i++) {
            mask[i] = (mask[i] == SELECTED) ? UNSELECTED : SELECTED;
        }
    }

    /**
     * Counts selected pixels.
     *
     * @param imp Image with mask
     * @return number of selected pixels
     */
    public static int getSelectedCount(ImagePlus imp) {
        byte[] mask = getMask(imp);
        if (mask == null) {
            return imp.getWidth() * imp.getHeight(); // No mask = all selected
        }
        int count = 0;
        for (byte b : mask) {
            if (b == SELECTED) {
                count++;
            }
        }
        return count;
    }

    /**
     * Gets total pixel count.
     *
     * @param imp Image
     * @return width * height
     */
    public static int getTotalCount(ImagePlus imp) {
        if (imp == null) {
            return 0;
        }
        return imp.getWidth() * imp.getHeight();
    }

    /**
     * Removes the mask from the image.
     *
     * @param imp Image with mask
     */
    public static void remove(ImagePlus imp) {
        if (imp == null) {
            return;
        }
        imp.setProperty(MASK_PROPERTY, null);
        imp.setProperty(MASK_WIDTH_PROPERTY, null);
    }

    /**
     * Gets the Z-value range of selected pixels, using robust statistics
     * (percentiles) to handle extreme values from laser scanners.
     *
     * @param imp Image with mask and Z-data
     * @param percentileLow Lower percentile (e.g., 2 for 2nd percentile)
     * @param percentileHigh Upper percentile (e.g., 98 for 98th percentile)
     * @return float[2] with {min, max} based on percentiles
     */
    public static float[] getSelectedZRangeRobust(ImagePlus imp, float percentileLow, float percentileHigh) {
        byte[] mask = getMask(imp);
        ImageProcessor ip = imp.getProcessor();
        int width = imp.getWidth();
        int height = imp.getHeight();

        // Collect all valid selected Z values
        java.util.ArrayList<Float> values = new java.util.ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean selected = (mask == null) || (mask[y * width + x] == SELECTED);
                if (selected) {
                    float z = ip.getf(x, y);
                    if (!Float.isNaN(z) && !Float.isInfinite(z)) {
                        values.add(z);
                    }
                }
            }
        }

        if (values.isEmpty()) {
            return new float[] { Float.NaN, Float.NaN };
        }

        // Sort for percentile calculation
        java.util.Collections.sort(values);

        int lowIndex = (int) (values.size() * percentileLow / 100.0f);
        int highIndex = (int) (values.size() * percentileHigh / 100.0f);

        lowIndex = Math.max(0, Math.min(lowIndex, values.size() - 1));
        highIndex = Math.max(0, Math.min(highIndex, values.size() - 1));

        return new float[] { values.get(lowIndex), values.get(highIndex) };
    }
}
