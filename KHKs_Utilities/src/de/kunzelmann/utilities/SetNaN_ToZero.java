/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * SetNaN_ToZero.java
 * Version: 20.8.09
 *
 * Converts NaN values to zero in both single images and stacks.
 *
 * Background: Khoros difference files use ZERO for undefined areas,
 * while ImageJ uses NaN for this purpose. This plugin provides
 * the conversion functionality.
 *
 * @author kkunzelm
 */

import ij.*;
import ij.plugin.*;
import ij.process.*;

public class SetNaN_ToZero implements PlugIn {

    /** Image stack to process. */
    private ImagePlus imp = null;
    private ImageProcessor ip = null;
    private ImageStack stack = null;

    public void setup(String arg, ImagePlus imp) {
    }

    public void run(String arg) {
        imp = WindowManager.getCurrentImage();
        int stackSize = imp.getStackSize();
        if (imp == null) {
            IJ.noImage();
            return;
        }

        // Process single image
        if (stackSize == 1) {
            ip = imp.getProcessor();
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

        // Process stack
        if (stackSize > 1) {
            for (int n = 1; n <= stackSize; n++) {
                stack = imp.getStack();
                ip = stack.getProcessor(n);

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
    }

    void showAbout() {
        IJ.showMessage("About SetNaN2Zero...", "This plugin converts NaN values to zero.");
    }
}
