/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * SetNaN2Zero_stack.java
 *
 * Created on 09.June 2009, 09:00
 * Note: Completely replaced by SetNaN_ToZero.java (21.08.2009)
 *
 * Converts NaN values to zero in image stacks.
 *
 * Background: Khoros difference files use ZERO for undefined areas,
 * while ImageJ uses NaN for this purpose. This plugin provides
 * the conversion functionality.
 *
 * @author kkunzelm
 */

import ij.*;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;

public class SetNaN2Zero_stack implements PlugInFilter {

    int stackSize;
    ImagePlus imp;
    ImageStack img1;

    public int setup(String arg, ImagePlus imp) {
        this.imp = WindowManager.getCurrentImage();
        if (this.imp == null) {
            IJ.noImage();
            return DOES_32;
        }
        stackSize = this.imp.getStackSize();
        if (stackSize < 2) {
            IJ.error("Reslicer", "Stack required");
        }
        return DOES_32;
    }

    public void run(ImageProcessor ip) {
        img1 = imp.getStack();

        for (int n = 1; n <= stackSize; n++) {
            ip = img1.getProcessor(n);

            int width = ip.getWidth();
            int height = ip.getHeight();
            int length = width * height;

            // Create a reference to the pixel array
            float[] arrayOfImagePixels = (float[]) ip.getPixels();

            for (int a = 0; a < length; a++) {
                if (Float.isNaN(arrayOfImagePixels[a])) {
                    arrayOfImagePixels[a] = 0;
                }
            }
        }
    }

    void showAbout() {
        IJ.showMessage("About SetZero2NaN...", "This plugin converts NaN to Zero in a Stack.");
    }
}
