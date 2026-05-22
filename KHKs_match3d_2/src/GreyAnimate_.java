/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: MIT
 */

import ij.*;
import ij.plugin.filter.PlugInFilter;
import ij.process.*;
import ij.gui.*;
import ij.io.*;


/**
 * Computes facet orientation from topographical (range) images and generates
 * a shaded visualization using a diffuse reflection illumination model.
 *
 * Uses Sobel operator for gradient estimation.
 *
 * @author Bob Dougherty (original, 2002-04-10)
 * @author Karl-Heinz Kunzelmann (modifications, 2002-06-18)
 *         - Added diffuse reflection illumination model (GreyAnimate)
 *         - Window titles reference active window
 *         - Separate x- and y-scale support
 */

public class GreyAnimate_ implements PlugInFilter {

    ImagePlus imp;
    boolean canceled = false;
    static int[] kernelX = new int[] {-1, 0, 1, -2, 0, 2, -1, 0, 1}; // Sobel-Operator
    static int[] kernelY = new int[] {1, 2, 1, 0, 0, 0, -1, -2, -1}; // Sobel-Operator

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
        double dx =  fi1.pixelWidth;
        double dy =  fi1.pixelHeight;
        // double dx = getScale("x");
        // double dy = getScale("y");
        if (canceled) {
            return;
        }

        //Create new stacks for the output.
        ImageStack imsGreyanim = new ImageStack(w, h);

        //Go through the slices of the input stack.
        for (int i = 0; i < numSlices; i++) {

            //Get a slice and make copies of the pixel arrays.
            ImageProcessor ipSlice = stack.getProcessor(i + 1);
            float[] gradX = (float[])ipSlice.getPixelsCopy();
            float[] gradY = (float[])ipSlice.getPixelsCopy();

            //Put the pixel arrays into image processors for the convolutions.
            ImageProcessor ipGradX = new FloatProcessor(w, h);
            ipGradX.setPixels(gradX);
            ImageProcessor ipGradY = new FloatProcessor(w, h);
            ipGradY.setPixels(gradY);

            //Evaluate the gradients.
            ipGradX.convolve3x3(kernelX);
            ipGradY.convolve3x3(kernelY);

            //Make places for the results.
            FloatProcessor ipTheta = new FloatProcessor(w, h);

            FloatProcessor ipGreyanim = new FloatProcessor(w, h);
            float[] theta = (float[])ipTheta.getPixels();
            float[] greyanim = (float[])ipGreyanim.getPixels();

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
            // Note: atan2(y, x) returns the angle in radians between the positive
            // x-axis and the point (x, y), handling all quadrants correctly.
            //
            // Shading model (diffuse reflection): greyanim = cos(theta)
            //
            // Reference: Neugebauer's original implementation used Prewitt filter
            // with formula: 255 * (1.0 - atan(hypot(a,b)) / (PI/2))
            // This implementation uses Sobel filter with cos(theta) model.




            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int index = x + w * y;
                    // The derivative requires factors: 1/(2*dx) for centered finite
                    // difference and 1/4 for kernel coefficients (Taylor series approximation)
                    double gx = gradX[index] / (8 * dx);
                    double gy = gradY[index] / (8 * dy);
                    theta[index] = (float)Math.atan(Math.sqrt(gx * gx + gy * gy));

                    // Apply diffuse reflection model: intensity = cos(theta)
                    // Note: z-values of 0.0 indicate undefined regions (e.g., shadows
                    // in laser triangulation scanner data where no 3D values exist)
                    float cos = (float)Math.cos(theta[index]);
                    greyanim[index] = cos;

                }
            }

            //Put the results in the destination stacks.
            ipGreyanim.setMinAndMax(0, 0);
            imsGreyanim.addSlice("Greyanim-" + imp.getShortTitle(), ipGreyanim);
        }

        // Create new images using the new stacks.

        ImagePlus impGreyanim = new ImagePlus("Greyanim-" + imp.getShortTitle(), imsGreyanim);

        impGreyanim.setStack(null, imsGreyanim);

        // Display the new stacks.
        impGreyanim.show();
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


