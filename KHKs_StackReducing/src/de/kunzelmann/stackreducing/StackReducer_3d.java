/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.stackreducing;

/*
 * This program was inspired by the plugin binner.java
 * The idea behind is to reduce a stack in 3d. In addition,
 * the "average" could reduce the noise of the image. The negative effects of "average" were
 * not evaluated so far. It could be that "median" is the better choice.
 *
 * In 2d an alternative would be the function "Image -> Scale" of ImageJ
 * An alternative to the skip feature of this program would be "Image -> Stack -> Reduce Size"
 *
 * TODO: add median
 * TODO: add float stack
 *
 *
 * This code is in the public domain and may be freely used,
 * modified, or redistributed without permission.
 *
 * @author Karl-Heinz Kunzelmann <karl-heinz@kunzelmann.de>
 * @version Last Modified 16 August 2009
 */

// Warning: this file can only generate INT results
// i.e. Grey8 = Byte and Short work without problems. But not float!
// The average should be calculated with double...
// Status: 15.8.2009
// Median removed, Average and skip now in 3d

import ij.*;
import ij.process.*;
import ij.gui.*;
import java.awt.image.*;
import ij.plugin.filter.*;
import ij.plugin.*;
import ij.measure.*;

public class StackReducer_3d implements PlugInFilter {

    ImagePlus imp;
    static int xshrink = 2, yshrink = 2, zshrink = 2;
    private static String[] methods = new String[2];
    private static int methodindex = 0;
    int product;
    int pixel;
    int sum;

    public int setup(String arg, ImagePlus imp) {
        this.imp = imp;
        if (IJ.versionLessThan("1.28e")) {
            return DONE;
        } else {
            return DOES_8G + DOES_16 + NO_UNDO + STACK_REQUIRED;
        }
    }

    public void run(ImageProcessor ip) {
        if (showDialog()) {
            shrink(ip);
        }
    }

    public void shrink(ImageProcessor ip) {
        // TODO: Consider handling of odd widths, heights, and slice counts
        int w = ip.getWidth() / xshrink;
        int h = ip.getHeight() / yshrink;
        int d = imp.getStackSize() / zshrink; // d = depth
        System.out.println("No. of slices in stack: " + d);

        ColorModel cm = imp.createLut().getColorModel();
        ImageStack stack = imp.getStack();
        ImageStack newStack = new ImageStack(w, h, cm);

        // Initialize the ZProjector object
        ZProjector zproj = new ZProjector(imp);

        // Important note: Slices are numbered 1, 2, ..., n where n is the
        // number of slices in the stack.

        for (int z = 1; z <= imp.getStackSize(); z = z + zshrink) {
            IJ.showProgress(z / imp.getStackSize());

            // Adapted from Running_ZProjector.java (Charlie Holly <caholly@colby.edu>)
            // Uses ZProjector.java from ImageJ for projection
            // Specify the start and end slice and the projection method

            zproj.setStartSlice(z);
            zproj.setStopSlice(z + zshrink - 1);
            ImagePlus projection;
            ImageProcessor theSlice = null;

            if (methodindex == 0) {
                zproj.setMethod(0);
                zproj.doProjection();
                projection = zproj.getProjection();
                // In this version of theSlice the slices are already averaged
                theSlice = projection.getProcessor();
            } else {
                theSlice = stack.getProcessor(z);
            }

            ImageProcessor theNewSlice = theSlice.createProcessor(w, h);

            if (theSlice.isInvertedLut()) {
                theSlice.invert();
            }

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (methodindex == 0) {
                        // 0 = average
                        theNewSlice.putPixel(x, y, getAverage(theSlice, x, y));
                    } else {
                        theNewSlice.putPixel(x, y, getSkip(theSlice, x, y));
                    }
                }
            }

            if (ip.isInvertedLut()) {
                theSlice.invert();
            }

            newStack.addSlice("", theNewSlice);
        }

        String title = "Reduced " + imp.getShortTitle();
        ImagePlus impNewImp = imp.createImagePlus();
        impNewImp.setStack(title, newStack);
        impNewImp.show();

        // Set pixel distance for new ImagePlus
        Calibration calTheStack = imp.getCalibration();
        Calibration calNewStack = impNewImp.getCalibration();

        if (calTheStack.scaled()) {
            calNewStack.pixelWidth *= xshrink;
            calNewStack.pixelHeight *= yshrink;
            calNewStack.pixelDepth *= zshrink;
        }
    }

    int getAverage(ImageProcessor ip, int x, int y) {
        sum = 0;

        for (int y2 = 0; y2 < yshrink; y2++) {
            for (int x2 = 0; x2 < xshrink; x2++) {
                pixel = ip.getPixel(x * xshrink + x2, y * yshrink + y2);
                sum += pixel;
            }
        }

        // product = xshrink * yshrink
        // Note: no overflow check has been performed here yet
        sum = (int) ((sum / product) + 0.5);
        return sum;
    }

    int getSkip(ImageProcessor ip, int x, int y) {
        for (int y2 = 0; y2 < yshrink; y2++) {
            for (int x2 = 0; x2 < xshrink; x2++) {
                pixel = ip.getPixel(x * xshrink + x2, y * yshrink + y2);
            }
        }

        return pixel;
    }

    /**
     * Builds a dialog to query users for reduction factor in each direction.
     * In addition the user can select the method of the reduction:
     * Average = writes the average of the pixels which will be removed
     *           into the newly calculated pixel
     * Skip = the superfluous pixels are simply deleted (skipped)
     *
     * @return boolean indicating that the GenericDialog was answered by the user
     */
    boolean showDialog() {
        GenericDialog gd = new GenericDialog("Stack Reducing in 3D");
        gd.addNumericField("X Shrink Factor:", xshrink, 0);
        gd.addNumericField("Y Shrink Factor:", yshrink, 0);
        gd.addNumericField("Z Shrink Factor:", zshrink, 0);
        methods[0] = "average (in x,y AND z)";
        methods[1] = "skip (in x,y AND z)";

        if (methodindex > methods.length) {
            methodindex = 0;
        }

        gd.addChoice("Bin Method: ", methods, methods[methodindex]);
        gd.showDialog();

        if (gd.wasCanceled()) {
            return false;
        }

        xshrink = (int) gd.getNextNumber();
        yshrink = (int) gd.getNextNumber();
        zshrink = (int) gd.getNextNumber();
        methodindex = gd.getNextChoiceIndex();
        product = xshrink * yshrink;
        return true;
    }
}
