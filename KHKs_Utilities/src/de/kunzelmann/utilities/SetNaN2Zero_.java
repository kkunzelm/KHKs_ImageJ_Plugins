/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * SetNaN2Zero_.java
 *
 * Created on 15. March 2006, 17:11
 * Note: Completely replaced by SetNaN_ToZero.java (21.08.2009)
 *
 * Converts NaN values to zero in single images.
 *
 * Background: Khoros difference files use ZERO for undefined areas,
 * while ImageJ uses NaN for this purpose. This plugin provides
 * the conversion functionality.
 *
 * @author kkunzelm
 */

import ij.IJ;
import ij.ImagePlus;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;

public class SetNaN2Zero_ implements PlugInFilter {

    public int setup(String arg, ImagePlus imp) {
        return DOES_32;
    }

    public void run(ImageProcessor ip) {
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

    void showAbout() {
        IJ.showMessage("About SetNaN2Zero...", "This plugin converts NaN values to Zero.");
    }
}
