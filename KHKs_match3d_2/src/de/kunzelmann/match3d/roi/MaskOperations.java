package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.gui.OvalRoi;
import ij.gui.PolygonRoi;
import ij.gui.Roi;
import ij.process.ByteProcessor;

/**
 * Static utility methods for geometric mask operations.
 *
 * All operations modify the mask slice (slice 2) of a mask stack.
 * Uses ImageJ's built-in ROI filling for efficient implementation.
 */
public class MaskOperations {

    /**
     * Selects all pixels in the mask (sets all to 255).
     *
     * @param imp Image with mask stack
     */
    public static void selectAll(ImagePlus imp) {
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);
        mask.setValue(MaskStack.SELECTED);
        mask.fill();
        imp.updateAndDraw();
    }

    /**
     * Unselects all pixels in the mask (sets all to 0).
     *
     * @param imp Image with mask stack
     */
    public static void unselectAll(ImagePlus imp) {
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);
        mask.setValue(MaskStack.UNSELECTED);
        mask.fill();
        imp.updateAndDraw();
    }

    /**
     * Inverts the mask selection (swaps 0 and 255).
     *
     * @param imp Image with mask stack
     */
    public static void invert(ImagePlus imp) {
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);
        mask.invert();
        imp.updateAndDraw();
    }

    /**
     * Applies a polygon selection to the mask.
     *
     * @param imp Image with mask stack
     * @param xPoints X coordinates of polygon vertices
     * @param yPoints Y coordinates of polygon vertices
     * @param select true to select (fill with 255), false to unselect (fill with 0)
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
     * @param imp Image with mask stack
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
     * @param imp Image with mask stack
     * @param centerX X coordinate of ellipse center
     * @param centerY Y coordinate of ellipse center
     * @param radiusX Horizontal radius
     * @param radiusY Vertical radius
     * @param select true to select, false to unselect
     */
    public static void applyEllipse(ImagePlus imp, float centerX, float centerY,
                                     float radiusX, float radiusY, boolean select) {
        // OvalRoi uses top-left corner and dimensions
        float x = centerX - radiusX;
        float y = centerY - radiusY;
        float width = radiusX * 2;
        float height = radiusY * 2;

        OvalRoi roi = new OvalRoi(x, y, width, height);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies a horizontal strip selection to the mask.
     * Selects/unselects all pixels in rows [rowMin, rowMax] inclusive.
     *
     * @param imp Image with mask stack
     * @param rowMin Minimum row (y coordinate), will be swapped if > rowMax
     * @param rowMax Maximum row (y coordinate)
     * @param select true to select, false to unselect
     */
    public static void applyHorizontalStrip(ImagePlus imp, int rowMin, int rowMax, boolean select) {
        // Auto-swap if needed
        if (rowMin > rowMax) {
            int temp = rowMin;
            rowMin = rowMax;
            rowMax = temp;
        }

        ByteProcessor mask = MaskStack.getMaskProcessor(imp);
        int width = mask.getWidth();
        int height = mask.getHeight();

        // Clamp to image bounds
        rowMin = Math.max(0, rowMin);
        rowMax = Math.min(height - 1, rowMax);

        // Create rectangular ROI for the strip
        Roi roi = new Roi(0, rowMin, width, rowMax - rowMin + 1);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies a vertical strip selection to the mask.
     * Selects/unselects all pixels in columns [colMin, colMax] inclusive.
     *
     * @param imp Image with mask stack
     * @param colMin Minimum column (x coordinate), will be swapped if > colMax
     * @param colMax Maximum column (x coordinate)
     * @param select true to select, false to unselect
     */
    public static void applyVerticalStrip(ImagePlus imp, int colMin, int colMax, boolean select) {
        // Auto-swap if needed
        if (colMin > colMax) {
            int temp = colMin;
            colMin = colMax;
            colMax = temp;
        }

        ByteProcessor mask = MaskStack.getMaskProcessor(imp);
        int width = mask.getWidth();
        int height = mask.getHeight();

        // Clamp to image bounds
        colMin = Math.max(0, colMin);
        colMax = Math.min(width - 1, colMax);

        // Create rectangular ROI for the strip
        Roi roi = new Roi(colMin, 0, colMax - colMin + 1, height);
        applyRoi(imp, roi, select);
    }

    /**
     * Applies any ImageJ ROI to the mask.
     * This is the core method that other operations use.
     *
     * @param imp Image with mask stack
     * @param roi ImageJ ROI to apply
     * @param select true to select (fill with 255), false to unselect (fill with 0)
     */
    public static void applyRoi(ImagePlus imp, Roi roi, boolean select) {
        if (roi == null) {
            throw new IllegalArgumentException("ROI cannot be null");
        }

        ByteProcessor mask = MaskStack.getMaskProcessor(imp);

        // Set fill value based on select parameter
        mask.setValue(select ? MaskStack.SELECTED : MaskStack.UNSELECTED);

        // Fill the ROI area
        mask.fill(roi);

        imp.updateAndDraw();
    }

    /**
     * Applies the current ROI from the image to the mask.
     * Convenience method that uses the image's active ROI.
     *
     * @param imp Image with mask stack and active ROI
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
