/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

import ij.*;
import ij.plugin.filter.PlugInFilter;
import ij.process.*;
import ij.gui.*;
import ij.io.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;


/**
 * Computes facet orientation from topographical (range) images and generates
 * a shaded visualization using Neugebauer's original linear shading model.
 *
 * Uses Prewitt operator for gradient estimation (as in Neugebauer's original).
 *
 * Creates a Greycast visualization window with synchronized ROIs to the
 * original 2.5D data image. Mark your polygon on the Greycast image for
 * better visualization - the coordinates will be automatically synced to
 * the original image for use with Match3D.
 *
 * @author Bob Dougherty (original, 2002-04-10)
 * @author Karl-Heinz Kunzelmann (modifications, 2002-06-18)
 *         - Added Neugebauer shading model
 *         - Window titles reference active window
 *         - Separate x- and y-scale support
 *         - Synchronized ROIs between Original and Greycast windows
 *
 * @see GreyAnimate_ for the Sobel/cosine variant
 */

public class GreyAnimate_Neugebauer implements PlugInFilter {

    ImagePlus imp;
    boolean canceled = false;
    static int[] kernelX = new int[] {-1, 0, 1, -1, 0, 1, -1, 0, 1}; // Prewitt-Operator
    static int[] kernelY = new int[] {1, 1, 1, 0, 0, 0, -1, -1, -1}; // Prewitt-Operator

    public int setup(String arg, ImagePlus imp) {
        if (IJ.versionLessThan("1.17j")) {
            return DONE;
        }
        this.imp = imp;
        return DOES_32;
    }

    public void run(ImageProcessor ip) {

        int numSlices = imp.getStackSize();
        ImageStack stack = imp.getStack();
        int w = stack.getWidth();
        int h = stack.getHeight();

        // Get pixel size (supports different x and y scales)
        FileInfo fi1 = imp.getFileInfo();
        double dx = fi1.pixelWidth;
        double dy = fi1.pixelHeight;

        if (canceled) {
            return;
        }

        // Create stack for greycast only - original image stays as is
        ImageStack imsGreycast = new ImageStack(w, h);

        // Go through the slices of the input stack.
        for (int i = 0; i < numSlices; i++) {

            // Get a slice and make copies of the pixel arrays.
            ImageProcessor ipSlice = stack.getProcessor(i + 1);
            float[] gradX = (float[])ipSlice.getPixelsCopy();
            float[] gradY = (float[])ipSlice.getPixelsCopy();

            // Put the pixel arrays into image processors for the convolutions.
            ImageProcessor ipGradX = new FloatProcessor(w, h);
            ipGradX.setPixels(gradX);
            ImageProcessor ipGradY = new FloatProcessor(w, h);
            ipGradY.setPixels(gradY);

            // Evaluate the gradients.
            ipGradX.convolve3x3(kernelX);
            ipGradY.convolve3x3(kernelY);

            // Make places for the results.
            FloatProcessor ipGreyanim = new FloatProcessor(w, h);
            float[] greyanim = (float[])ipGreyanim.getPixels();

            // Get original z-values to detect missing data (z=0 or NaN)
            float[] originalZ = (float[])ipSlice.getPixels();

            // Extract orientation data from the gradients of the range image.
            //
            // Surface normal vector components:
            //   nx = cos(phi) * sin(theta)
            //   ny = sin(phi) * sin(theta)
            //
            // Range image gradients: gx = -nx/nz, gy = -ny/nz
            //
            // Solving for angles:
            //   phi = atan2(gy, gx)  -- azimuth angle
            //   theta = atan(sqrt(gx^2 + gy^2))  -- polar angle (inclination)
            //
            // Neugebauer's shading formula (Prewitt filter based):
            //   greyanim = 255 * (1.0 - theta / (PI/2))
            //
            // This produces linear shading from 255 (flat, theta=0) to 0 (vertical, theta=PI/2)

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int index = x + w * y;

                    // Check for missing data in original (z=0 or NaN)
                    // These are undefined regions (e.g., shadows in laser triangulation data)
                    if (originalZ[index] == 0.0f || Float.isNaN(originalZ[index])) {
                        greyanim[index] = Float.NaN;  // Mark as undefined
                        continue;
                    }

                    // The derivative requires factors: 1/(2*dx) for centered finite
                    // difference and 1/4 for kernel coefficients (Taylor series approximation)
                    double gx = gradX[index] / (8 * dx);
                    double gy = gradY[index] / (8 * dy);
                    double theta = Math.atan(Math.sqrt(gx * gx + gy * gy));

                    // Apply Neugebauer's linear shading model:
                    // greyanim = 255 * (1 - theta / (PI/2))
                    // where PI/2 = 1.57079632679489661923
                    float value = (float)(255 * (1 - theta / 1.57079632679489661923));

                    // Set very small values (nearly vertical areas) to zero
                    // to improve contrast (threshold 0.01 * 255 ≈ 2.55)
                    greyanim[index] = (value < 2.55f) ? 0.0f : value;
                }
            }

            ipGreyanim.setMinAndMax(0, 255);
            imsGreycast.addSlice("Slice-" + (i + 1), ipGreyanim);
        }

        // Create the Greycast image
        String baseName = imp.getShortTitle();
        ImagePlus impGreycast = new ImagePlus("Greycast-Neugebauer-" + baseName, imsGreycast);

        // Copy calibration from original (important for pixel spacing)
        impGreycast.setCalibration(imp.getCalibration());

        // Display the Greycast image
        impGreycast.show();

        // Position Greycast window next to original
        ImageWindow winOriginal = imp.getWindow();
        ImageWindow winGreycast = impGreycast.getWindow();
        if (winOriginal != null && winGreycast != null) {
            java.awt.Point loc = winOriginal.getLocation();
            winGreycast.setLocation(loc.x + winOriginal.getWidth() + 10, loc.y);
        }

        // Set up ROI synchronization using WindowListener
        // When a window gains focus, copy ROI from the other window
        if (winOriginal != null && winGreycast != null) {
            // When Original window gains focus: copy ROI from Greycast
            winOriginal.addWindowListener(new RoiSyncWindowListener(impGreycast, imp));
            // When Greycast window gains focus: copy ROI from Original
            winGreycast.addWindowListener(new RoiSyncWindowListener(imp, impGreycast));
        }
    }

    /**
     * Window listener that copies ROI from source image to target image
     * when the target window gains focus.
     */
    static class RoiSyncWindowListener extends WindowAdapter {
        private final ImagePlus source;
        private final ImagePlus target;

        /**
         * @param source Image to copy ROI FROM
         * @param target Image to copy ROI TO (the window being activated)
         */
        public RoiSyncWindowListener(ImagePlus source, ImagePlus target) {
            this.source = source;
            this.target = target;
        }

        @Override
        public void windowActivated(WindowEvent e) {
            Roi sourceRoi = source.getRoi();

            if (sourceRoi != null) {
                // Copy ROI from source to target when window is activated
                Roi roiCopy = (Roi) sourceRoi.clone();
                target.setRoi(roiCopy);
            }
        }
    }

    /**
     * Prompts user for pixel spacing in the specified direction.
     * @param direction "x" or "y" direction identifier
     * @return pixel spacing value, or 0 if canceled
     */
    double getScale(String direction) {
        GenericDialog gd = new GenericDialog("Facet Orientation...", IJ.getInstance());
        gd.addNumericField("Pixel spacing (same units as range-data = z-data) " + direction + "-direction", 1, 5);
        gd.showDialog();
        if (gd.wasCanceled()) {
            canceled = true;
            return 0;
        }
        return (double)gd.getNextNumber();
    }
}
