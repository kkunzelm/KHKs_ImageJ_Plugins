/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.gui.OvalRoi;
import ij.gui.PolygonRoi;
import ij.gui.Roi;
import ij.process.ImageProcessor;

/**
 * Static utility methods for geometric mask operations.
 *
 * All operations modify the mask stored in MaskStore (memory-based).
 */
public class MaskOperations {

    /**
     * Selects all pixels in the mask.
     *
     * @param imp Image with mask
     */
    public static void selectAll(ImagePlus imp) {
        MaskStore.selectAll(imp);
        MaskOverlay.show(imp);
    }

    /**
     * Unselects all pixels in the mask.
     *
     * @param imp Image with mask
     */
    public static void unselectAll(ImagePlus imp) {
        MaskStore.unselectAll(imp);
        MaskOverlay.show(imp);
    }

    /**
     * Inverts the mask selection.
     *
     * @param imp Image with mask
     */
    public static void invert(ImagePlus imp) {
        MaskStore.invert(imp);
        MaskOverlay.show(imp);
    }

    /**
     * Applies a polygon selection to the mask.
     *
     * @param imp Image with mask
     * @param xPoints X coordinates of polygon vertices
     * @param yPoints Y coordinates of polygon vertices
     * @param select true to select, false to unselect
     */
    public static void applyPolygon(ImagePlus imp, float[] xPoints, float[] yPoints, boolean select) {
        if (xPoints == null || yPoints == null || xPoints.length < 3) {
            throw new IllegalArgumentException("Polygon requires at least 3 vertices");
        }
        if (xPoints.length != yPoints.length) {
            throw new IllegalArgumentException("xPoints and yPoints must have same length");
        }

        PolygonRoi roi = new PolygonRoi(xPoints, yPoints, Roi.POLYGON);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies a polygon selection to the mask (integer coordinates).
     *
     * @param imp Image with mask
     * @param xPoints X coordinates of polygon vertices
     * @param yPoints Y coordinates of polygon vertices
     * @param select true to select, false to unselect
     */
    public static void applyPolygon(ImagePlus imp, int[] xPoints, int[] yPoints, boolean select) {
        if (xPoints == null || yPoints == null || xPoints.length < 3) {
            throw new IllegalArgumentException("Polygon requires at least 3 vertices");
        }
        if (xPoints.length != yPoints.length) {
            throw new IllegalArgumentException("xPoints and yPoints must have same length");
        }

        PolygonRoi roi = new PolygonRoi(xPoints, yPoints, xPoints.length, Roi.POLYGON);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies an ellipse selection to the mask.
     *
     * @param imp Image with mask
     * @param centerX X coordinate of ellipse center
     * @param centerY Y coordinate of ellipse center
     * @param radiusX Horizontal radius
     * @param radiusY Vertical radius
     * @param select true to select, false to unselect
     */
    public static void applyEllipse(ImagePlus imp, float centerX, float centerY,
                                     float radiusX, float radiusY, boolean select) {
        float x = centerX - radiusX;
        float y = centerY - radiusY;
        float width = radiusX * 2;
        float height = radiusY * 2;

        OvalRoi roi = new OvalRoi(x, y, width, height);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies a horizontal strip selection to the mask.
     *
     * @param imp Image with mask
     * @param rowMin Minimum row (y coordinate)
     * @param rowMax Maximum row (y coordinate)
     * @param select true to select, false to unselect
     */
    public static void applyHorizontalStrip(ImagePlus imp, int rowMin, int rowMax, boolean select) {
        if (rowMin > rowMax) {
            int temp = rowMin;
            rowMin = rowMax;
            rowMax = temp;
        }

        int width = imp.getWidth();
        int height = imp.getHeight();

        rowMin = Math.max(0, rowMin);
        rowMax = Math.min(height - 1, rowMax);

        Roi roi = new Roi(0, rowMin, width, rowMax - rowMin + 1);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies a vertical strip selection to the mask.
     *
     * @param imp Image with mask
     * @param colMin Minimum column (x coordinate)
     * @param colMax Maximum column (x coordinate)
     * @param select true to select, false to unselect
     */
    public static void applyVerticalStrip(ImagePlus imp, int colMin, int colMax, boolean select) {
        if (colMin > colMax) {
            int temp = colMin;
            colMin = colMax;
            colMax = temp;
        }

        int width = imp.getWidth();
        int height = imp.getHeight();

        colMin = Math.max(0, colMin);
        colMax = Math.min(width - 1, colMax);

        Roi roi = new Roi(colMin, 0, colMax - colMin + 1, height);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies any ImageJ ROI to the mask.
     *
     * @param imp Image with mask
     * @param roi ImageJ ROI to apply
     * @param select true to select, false to unselect
     */
    public static void applyRoi(ImagePlus imp, Roi roi, boolean select) {
        if (roi == null) {
            throw new IllegalArgumentException("ROI cannot be null");
        }
        if (!MaskStore.hasMask(imp)) {
            return;
        }

        byte[] mask = MaskStore.getMask(imp);
        int maskWidth = MaskStore.getMaskWidth(imp);
        byte value = select ? MaskStore.SELECTED : MaskStore.UNSELECTED;

        // Get ROI bounds and mask
        java.awt.Rectangle bounds = roi.getBounds();
        ImageProcessor roiMask = roi.getMask();

        // Iterate through the bounding rectangle
        for (int y = 0; y < bounds.height; y++) {
            for (int x = 0; x < bounds.width; x++) {
                // Check if pixel is inside the ROI
                if (roiMask == null || roiMask.get(x, y) != 0) {
                    int imgX = bounds.x + x;
                    int imgY = bounds.y + y;
                    // Check image bounds
                    if (imgX >= 0 && imgX < imp.getWidth() &&
                        imgY >= 0 && imgY < imp.getHeight()) {
                        int index = imgY * maskWidth + imgX;
                        mask[index] = value;
                    }
                }
            }
        }

        // Auto-refresh overlay
        MaskOverlay.show(imp);
    }

    /**
     * Applies the current ROI from the image to the mask.
     *
     * @param imp Image with mask and active ROI
     * @param select true to select, false to unselect
     * @return true if ROI was applied, false if no ROI was set
     */
    public static boolean applyCurrentRoi(ImagePlus imp, boolean select) {
        Roi roi = imp.getRoi();
        if (roi == null) {
            return false;
        }
        applyRoi(imp, roi, select);
        return true;
    }
}
