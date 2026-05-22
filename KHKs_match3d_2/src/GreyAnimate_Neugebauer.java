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
 * a shaded visualization using Neugebauer's original linear shading model.
 *
 * Uses Prewitt operator for gradient estimation (as in Neugebauer's original).
 *
 * @author Bob Dougherty (original, 2002-04-10)
 * @author Karl-Heinz Kunzelmann (modifications, 2002-06-18)
 *         - Added Neugebauer shading model
 *         - Window titles reference active window
 *         - Separate x- and y-scale support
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
            // Neugebauer's shading formula (Prewitt filter based):
            //   greyanim = 255 * (1.0 - theta / (PI/2))
            //
            // This produces linear shading from 255 (flat, theta=0) to 0 (vertical, theta=PI/2)
            // Prewitt kernel:   -1 -1 -1      -1 0 1
            //                    0  0  0      -1 0 1
            //                    1  1  1      -1 0 1




            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int index = x + w * y;
                    // The derivative requires factors: 1/(2*dx) for centered finite
                    // difference and 1/4 for kernel coefficients (Taylor series approximation)
                    double gx = gradX[index] / (8 * dx);
                    double gy = gradY[index] / (8 * dy);
                    theta[index] = (float)Math.atan(Math.sqrt(gx * gx + gy * gy));

                    // Apply Neugebauer's linear shading model:
                    // greyanim = 255 * (1 - theta / (PI/2))
                    // where PI/2 = 1.57079632679489661923
                    greyanim[index] = (float)(255 * (1 - (double)theta[index] / 1.57079632679489661923));


                }
            }

            //Put the results in the destination stacks.
            ipGreyanim.resetMinAndMax();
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


