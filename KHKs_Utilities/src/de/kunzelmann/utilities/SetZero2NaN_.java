/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * SetZero2NaN_.java
 *
 * Created on 15. March 2006, 17:11
 * Note: Completely replaced by SetZero_ToNaN.java (21.08.2009)
 *
 * Converts zero values to NaN in single images.
 *
 * Background: Khoros difference files use ZERO for undefined areas,
 * while ImageJ uses NaN for this purpose. This plugin provides
 * the conversion functionality.
 *
 * PlugIn: requires no image to be open to start a plugin.
 * PlugInFilter: the currently active image is passed to the plugin when started.
 *
 * @author kkunzelm
 */

import ij.IJ;
import ij.ImagePlus;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;

public class SetZero2NaN_ implements PlugInFilter {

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
            if (arrayOfImagePixels[a] == 0.0) {
                arrayOfImagePixels[a] = Float.NaN;
            }
        }
    }

    void showAbout() {
        IJ.showMessage("About SetZero2NaN...", "This plugin converts ZERO values to NaN.");
    }
}
