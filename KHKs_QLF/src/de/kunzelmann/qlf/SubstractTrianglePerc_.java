/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.qlf;

/**
 * Subtract Triangle Percentage Plugin for ImageJ.
 *
 * This plugin performs linear interpolation within a polygon ROI and calculates
 * the percentage difference between actual pixel values and the interpolated values.
 *
 * Technical notes:
 * - In this version of ImageJ, only Polygon returns a bounding rectangle,
 *   but not Polyline. The Polyline check was removed to resolve ROI calculation
 *   issues (incorrect top-left positioning and area errors).
 * - The ROI must be marked with a Polygon for correct operation.
 * - An alternative approach would be to calculate the offset manually.
 *
 * History:
 * - 23.2.2006: Initial version based on code from Sarakatsanis
 */

import ij.IJ;
import ij.ImagePlus;
import ij.gui.NewImage;
import ij.gui.PolygonRoi;
import ij.gui.Roi;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.image.IndexColorModel;
import java.util.Stack;
import java.util.TreeMap;

public class SubstractTrianglePerc_ implements PlugInFilter {

    static ImagePlus orgImg;
    TreeMap<Integer, Float> quantilMap = new TreeMap<>();

    public int setup(String arg, ImagePlus imp) {
        orgImg = imp;
        return DOES_8G + DOES_32 + ROI_REQUIRED;
    }

    public void run(ImageProcessor ip) {

        Rectangle rectRoi = ip.getRoi();

        boolean isByte = false;
        if (orgImg.getType() == ImagePlus.GRAY8) {
            ip = ip.convertToFloat(); // If 8-bit, convert to 32-bit (methods only run on float)
            isByte = true; // For converting back if needed
        }

        // Replaced Polyline with Polygon in this check to fix the difference image calculation
        PolygonRoi polyRoi;

        try {
            polyRoi = (PolygonRoi) orgImg.getRoi();
        } catch (ClassCastException e) {
            IJ.error("PlugIn requires Polygon ROI!");
            return;
        }
        if (polyRoi.getType() != Roi.POLYGON) {
            IJ.error("PlugIn requires Polygon ROI!");
            return;
        }

        // Create polyTree for faster searching using divide and conquer
        int[] xRoi = polyRoi.getXCoordinates();
        int[] yRoi = polyRoi.getYCoordinates();
        int length = polyRoi.getNCoordinates();

        for (int i = 0; i < length; i++) { // Convert relative ROI coordinates to absolute coordinates
            xRoi[i] = xRoi[i] + rectRoi.x;
            yRoi[i] = yRoi[i] + rectRoi.y;
        }

        PolyTree tree = new PolyTree(xRoi, yRoi, length, ip);

        // polyTree created
        int offset, x, i, roiX, roiY, roiOffset, roiI;
        int width = ip.getWidth();

        // Get the height of the original image
        int imageHeight = ip.getHeight();

        int roiWidth = rectRoi.width;
        int roiHeight = rectRoi.height;
        float shouldBeColor, currentColor;
        float diff;
        float[] pixels = (float[]) ip.getPixels();

        ImagePlus floatImg = NewImage.createFloatImage("Sub Triangle of " + orgImg.getTitle(), width, ip.getHeight(), 1, NewImage.FILL_BLACK);
        ImageProcessor floatProcessor = floatImg.getProcessor();
        float[] floatPixels = (float[]) floatProcessor.getPixels();

        // Fill the background with Float.NaN so that statistics evaluation works correctly
        // Note: This requires adapting Clear and Fill routines for Float.NaN instead of foreground/background color
        for (int kh = 0; kh < width * imageHeight; kh++) {
            floatPixels[kh] = Float.NaN;
        }

        roiY = 0;
        roiI = -1;

        double progress = 0;

        for (int y = rectRoi.y; y < (rectRoi.y + roiHeight); y++, roiY++) {
            offset = y * width;
            roiOffset = roiY * roiWidth;
            for (x = rectRoi.x, roiX = 0; x < (rectRoi.x + roiWidth); x++, roiX++) {
                i = offset + x;
                try {
                    roiI = roiOffset + roiX;
                    shouldBeColor = tree.getWeight(x, y);
                    currentColor = pixels[i];
                    // Percentage calculation
                    if (shouldBeColor > -1) { // Point is in Polygon
                        // diff = (currentColor / shouldBeColor) * 100; // Would give values from 0 to 200 percent
                        // (100 percent above "zero value"=100% and 100 percent below "zero value")
                        diff = ((currentColor / shouldBeColor) * 100) - 100; // Dark areas = negative, bright = positive
                        floatPixels[i] = diff;
                    }

                } catch (Exception e) {
                    System.err.println("Pt. (" + x + "/" + y + ") with index " + i + " is out of bounds (in ROI is ind: " + roiI + ")!");
                }
            }
            progress = ((double) (y - rectRoi.y)) / ((double) (roiHeight));
            IJ.showProgress(progress);
        }

        floatProcessor.resetMinAndMax();
        double minDisplay = floatProcessor.getMin();
        double maxDisplay = floatProcessor.getMax();

        // Calculate which value in the range from 0 to 255 is equivalent to zero in float image
        int zeroZ = (int) ((Math.abs(minDisplay) / (Math.abs(minDisplay) + Math.abs(maxDisplay))) * 255);

        double inclinationLutRed = 255.0 / zeroZ;

        // Position on the X-axis of the LUT where positive Z values start
        // posLutX = position on X-axis of the LUT of positive z-values
        // inclinationLutGrey = inclination of the LUT curve for positive z-values
        int posLutX = 255 - zeroZ;
        double inclinationLutGrey = 255.0 / (double) posLutX;

        // Define the arrays for LUT calculation
        byte[] reds = new byte[256];
        byte[] greens = new byte[256];
        byte[] blues = new byte[256];

        // Fill LUT array with values
        // LUT for red: from negative numbers to zero
        // LUT for grey: from zero to positive numbers
        int lutVal = -1;

        // Loop starts at 1 instead of 0 so that NaN values are displayed as black, not red
        for (int j = 1; j < 256; j++) {
            if (j < zeroZ) {
                lutVal = (int) (255.0 - (inclinationLutRed * j));
                reds[j] = (byte) lutVal;
                greens[j] = (byte) 0;
                blues[j] = (byte) 0;
            } else {
                lutVal = (int) (inclinationLutGrey * (j - zeroZ));

                reds[j] = (byte) (lutVal);
                greens[j] = (byte) (lutVal);
                blues[j] = (byte) (lutVal);
            }
        }

        IndexColorModel cm = new IndexColorModel(8, 256, reds, greens, blues);
        floatProcessor.setColorModel(cm);

        // Converting back if it was 8-bit
        ImagePlus byteImage = null;
        ImagePlus ci = null;
        /*
         * Note: Byte images have calculation errors in the evaluation.
         * It is acceptable for the difference image to remain as float.
         *
         * if (isByte) {
         *     ImageProcessor bp = floatProcessor.convertToByte(true);
         *     byteImage = new ImagePlus("Sub Triangle of " + orgImg.getTitle(), bp);
         *     ci = byteImage;
         *     byteImage.show();
         * } else {
         */
        ci = floatImg;
        floatImg.show();
        // }

        // Restore ROI coordinates to relative values
        for (i = 0; i < length; i++) {
            xRoi[i] = xRoi[i] - rectRoi.x;
            yRoi[i] = yRoi[i] - rectRoi.y;
        }
    }

    void showAbout() {
        IJ.showMessage("About SubstractTriangle...", "This PlugIn does linear interpolation!");
    }

    /**
     * Binary tree structure for efficient polygon point containment testing.
     * Uses divide and conquer to recursively split polygons into triangles.
     */
    private class PolyTree {

        private Polygon polygon;
        private PolyTree left = null;
        private PolyTree right = null;
        private Gauss g = null;
        private float[] colors = new float[3];

        PolyTree(int[] x, int[] y, int length, ImageProcessor ip) {

            setHullPolygon(x, y, length);

            if (x.length > 3) { // More than 3 corners, apply divide and conquer

                int z = (length + 2) / 2;
                int[] x1 = new int[z];
                int[] y1 = new int[z];
                int[] x2 = new int[(length + 2 - z)];
                int[] y2 = new int[(length + 2 - z)];

                for (int i = 0; i < z; i++) {
                    x1[i] = x[i];
                    y1[i] = y[i];
                }
                int k = 0;
                for (int i = (z - 2); i < length; i++) {
                    x2[k] = x[i];
                    y2[k] = y[i];
                    k++;
                }
                left = new PolyTree(x1, y1, x1.length, ip);
                right = new PolyTree(x2, y2, x2.length, ip);

            } else if (x.length == 3) { // Polygon has become a triangle, initialize Gauss solver
                g = new Gauss(x[0], y[0], x[1], y[1], x[2], y[2]);

                colors[0] = ip.getPixelValue(x[0], y[0]);
                colors[1] = ip.getPixelValue(x[1], y[1]);
                colors[2] = ip.getPixelValue(x[2], y[2]);

            } else if (x.length < 3) {
                System.out.println("Polygon with less than 3 corners computed => ERROR!");
            }
        }

        void setHullPolygon(int[] x, int[] y, int length) {

            int[] xCoords = new int[length];
            int[] yCoords = new int[length];

            int r = 0;
            Stack<Point> stack = new Stack<>();
            for (int i = 0; i < length; i++) {

                if ((i % 2) == 0) { // Even index
                    xCoords[r] = x[i];
                    yCoords[r] = y[i];
                    r++;
                } else { // Odd index
                    stack.push(new Point(x[i], y[i]));
                }
            }
            Point point;
            while (!stack.empty()) {
                point = stack.pop();
                xCoords[r] = point.x;
                yCoords[r] = point.y;
                r++;
            }
            polygon = new Polygon(xCoords, yCoords, length);
        }

        /**
         * Gets the interpolated weight of a point if it is within a triangle.
         *
         * @param x the X-coordinate of the point
         * @param y the Y-coordinate of the point
         * @return the interpolated value, or -1 if the point is not in the polygon
         */
        float getWeight(int x, int y) {
            if (!polygon.contains(x, y)) { // Point not in polygon
                return -1;
            }
            float sum;
            if (g != null) { // Is a triangle, solve using Gaussian elimination
                float[] weight = g.solve(x, y);
                sum = (weight[0] * colors[0] + weight[1] * colors[1] + weight[2] * colors[2]);
                return sum;
            } else { // Must be an internal node
                sum = left.getWeight(x, y);
                if (sum == -1) { // Was not in left subtree
                    sum = right.getWeight(x, y);
                    if (sum == -1) {
                        System.err.println("ERROR: Point (" + x + "/" + y + ") was not in Triangle!");
                        printArray("Bounding polygon was:", polygon.xpoints, polygon.ypoints, polygon.npoints);
                        return -1;
                    } else {
                        return sum;
                    }
                } else {
                    return sum;
                }
            }
        }

        void printArray(String label, int[] x, int[] y, int length) {
            System.out.println(label);
            System.out.print("X: ");
            for (int i = 0; i < x.length; i++) {
                System.out.print(x[i] + "\t");
            }
            System.out.println("");
            System.out.print("Y: ");
            for (int i = 0; i < x.length; i++) {
                System.out.print(y[i] + "\t");
            }
            System.out.println("");
        }
    }
}
