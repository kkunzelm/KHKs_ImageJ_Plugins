/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.stackreducing;

import ij.*;
import ij.process.*;
import java.awt.image.*;
import ij.plugin.filter.*;

// Original file: binner_.java
// Limitation of this method: it requires memory for both the original stack and the new reduced stack.
//
// This program serves as a programming exercise.
// Ideally, the data reduction should be implemented in import_clip_isq,
// since there the stack does not need to be completely loaded into memory.
//
// Binner_3d_2x performs a fixed reduction in all 3 directions (x, y, z) by a factor of 2.
// TODO: add calibration adjustment like in StackReducer_3d
// Note: this is largely redundant since StackReducer_3d provides the same functionality with more flexibility.

// In x-y direction, reduction can also be done with Image -> Scale (scaling with 0.5 and 0.25).
// In z direction, the number of slices can be reduced with Image -> Stacks -> Reduce Size.

public class Binner_3d_2x implements PlugInFilter {

    ImagePlus imp;
    static int xshrink = 2, yshrink = 2, zshrink = 2;

    int product = 4;
    float pixel1 = 0;      // used in average calculation
    float pixel2 = 0;      // used in average calculation
    float pixel_mean = 0;
    float sum = 0;         // used in average calculation

    public int setup(String arg, ImagePlus imp) {
        this.imp = imp;
        if (IJ.versionLessThan("1.28e")) {
            return DONE;
        } else {
            return DOES_8G + DOES_16 + DOES_32 + NO_UNDO + STACK_REQUIRED;
        }
    }

    public void run(ImageProcessor ip) {
        System.out.println("Binner_3d_2x plugin started");
        // Main routine for data reduction
        shrink(ip);

        // Note: For initial testing, reduction factors could be hardcoded here
        // and showDialog could be skipped
    }

    public void shrink(ImageProcessor ip) {
        // Calculate dimensions for the new reduced stack
        int w = ip.getWidth() / xshrink;
        int h = ip.getHeight() / yshrink;
        int d = imp.getStackSize() / zshrink; // d = depth
        System.out.println("No. of slices in stack: " + d);

        // Process stack: loop through all ImageProcessors
        ColorModel cm = imp.createLut().getColorModel();
        ImageStack stack = imp.getStack();
        ImageStack newStack = new ImageStack(w, h, cm); // Create the new reduced stack

        // Start of the processing loop
        for (int z = 1; z <= imp.getStackSize(); z = z + zshrink) {
            IJ.showProgress(z / imp.getStackSize());

            // Fetch current slice from old stack
            ImageProcessor theSlice = stack.getProcessor(z);
            ImageProcessor the2ndSlice = stack.getProcessor(z + 1);
            ImageProcessor theNewSlice = theSlice.createProcessor(w, h);
            System.out.println("Processing slice pair starting at z=" + z);

            // Average adjacent slices in z direction
            for (int y_temp = 0; y_temp < ip.getHeight(); y_temp++) {
                for (int x_temp = 0; x_temp < ip.getWidth(); x_temp++) {
                    pixel1 = theSlice.getPixelValue(x_temp, y_temp);
                    pixel2 = the2ndSlice.getPixelValue(x_temp, y_temp);
                    pixel_mean = (pixel1 + pixel2) / 2;
                    theSlice.putPixelValue(x_temp, y_temp, pixel_mean);
                }
            }

            // Average in x-y direction
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    theNewSlice.putPixelValue(x, y, getAverage(theSlice, x, y));
                }
            }

            // Add the new slice to the reduced stack
            newStack.addSlice("", theNewSlice);
        }
        // End of the processing loop

        // Display the new stack
        new ImagePlus("Reduced " + imp.getShortTitle(), newStack).show();
    }

    float getAverage(ImageProcessor ip, int x, int y) {
        float pixel = 0;

        for (int y2 = 0; y2 < yshrink; y2++) {
            for (int x2 = 0; x2 < xshrink; x2++) {
                pixel = ip.getPixelValue(x * xshrink + x2, y * yshrink + y2);
                sum += pixel;
            }
        }

        sum = sum / product;
        return sum;
    }
}
