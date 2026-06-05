/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * SetZero2NaN_stack.java
 *
 * Created on 09.June 2009, 09:00
 * Note: Completely replaced by SetZero_ToNaN.java (21.08.2009)
 *
 * Converts zero values to NaN in image stacks.
 *
 * Background: Khoros difference files use ZERO for undefined areas,
 * while ImageJ uses NaN for this purpose. This plugin provides
 * the conversion functionality.
 *
 * @author kkunzelm
 */

import ij.*;
import ij.ImagePlus;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;

public class SetZero2NaN_stack implements PlugInFilter {

    int stackSize;
    ImagePlus imp1;
    ImageStack img1;

    public int setup(String arg, ImagePlus imp) {
        imp1 = WindowManager.getCurrentImage();
        if (imp1 == null) {
            IJ.noImage();
            return DOES_32;
        }
        stackSize = imp1.getStackSize();
        if (stackSize < 2) {
            IJ.error("Reslicer", "Stack required");
        }
        return DOES_32;
    }

    public void run(ImageProcessor ip) {
        img1 = imp1.getStack();

        for (int n = 1; n <= stackSize; n++) {
            ip = img1.getProcessor(n);

            int width = ip.getWidth();
            int height = ip.getHeight();
            int length = width * height;

            // Create a reference to the pixel array
            float[] arrayOfImagePixels = (float[]) ip.getPixels();

            for (int a = 0; a < length; a++) {
                if (arrayOfImagePixels[a] == 0.0) {
                    arrayOfImagePixels[a] = Float.NaN;
                }
            }
        }
    }

    void showAbout() {
        IJ.showMessage("About SetZero2NaN...", "This plugin converts ZERO values to NaN.");
    }
}
