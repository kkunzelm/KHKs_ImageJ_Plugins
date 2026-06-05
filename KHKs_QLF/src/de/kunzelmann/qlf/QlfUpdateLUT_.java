/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.qlf;

/**
 * QLF Update LUT Plugin for ImageJ.
 *
 * Updates the lookup table of difference images in QLF style,
 * for example after threshold operations or other modifications.
 *
 * History:
 * - 7.3.2006: Initial version
 */

import ij.IJ;
import ij.ImagePlus;
import ij.plugin.ContrastEnhancer;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import java.awt.image.IndexColorModel;

public class QlfUpdateLUT_ implements PlugInFilter {

    static ImagePlus orgImg;

    public int setup(String arg, ImagePlus imp) {
        orgImg = imp;
        return DOES_32;
    }

    public void run(ImageProcessor ip) {

        boolean isByte = false;
        if (orgImg.getType() == ImagePlus.GRAY8) {
            ip = ip.convertToFloat(); // If 8-bit, convert to 32-bit (methods only run on float)
            isByte = true; // For converting back if needed
        }

        ImageProcessor floatProcessor = orgImg.getProcessor();

        floatProcessor.resetMinAndMax();
        // TODO: Verify that ContrastEnhancer behavior matches expectations
        ContrastEnhancer ce = new ContrastEnhancer();
        ce.stretchHistogram(floatProcessor, 0.1);

        ImageStatistics stats;
        stats = ImageStatistics.getStatistics(ip, DOES_32, null);
        double sd = stats.stdDev;

        double minDisplay = floatProcessor.getMin() + 0.5 * sd;
        double maxDisplay = floatProcessor.getMax() - 0.5 * sd;

        System.out.println("Statistics: SD = " + sd + " , minDisplay = "
                + minDisplay + " , maxDisplay = " + maxDisplay + "  min/max: "
                + floatProcessor.getMin() + "/" + floatProcessor.getMax());

        // Calculate which value in the range from 0 to 255 is equivalent to zero in float image
        int zeroZ = (int) ((Math.abs(minDisplay) / (Math.abs(minDisplay) + Math.abs(maxDisplay))) * 255);

        double inclinationLutRed = 255.0 / zeroZ;

        // Position on the X-axis of the LUT where positive Z values start
        // posLutX = position on X-axis of the LUT of positive z-values
        // inclinationLutGrey = inclination of the LUT curve for positive z-values
        int posLutX = 255 - zeroZ;
        double inclinationLutGrey = 255.0 / (double) posLutX;

        // Define the arrays for LUT calculation
        byte[] reds = new byte[256];
        byte[] greens = new byte[256];
        byte[] blues = new byte[256];

        // Fill LUT array with values
        // LUT for red: from negative numbers to zero
        // LUT for grey: from zero to positive numbers
        int lutVal;

        // Loop starts at 1 instead of 0 so that NaN values are displayed as black, not red
        for (int j = 1; j < 256; j++) {
            if (j < zeroZ) {
                lutVal = (int) (255.0 - (inclinationLutRed * j));
                reds[j] = (byte) lutVal;
                greens[j] = (byte) 0;
                blues[j] = (byte) 0;
            } else {
                lutVal = (int) (inclinationLutGrey * (j - zeroZ));

                reds[j] = (byte) (lutVal);
                greens[j] = (byte) (lutVal);
                blues[j] = (byte) (lutVal);
            }
        }

        IndexColorModel cm = new IndexColorModel(8, 256, reds, greens, blues);
        floatProcessor.setColorModel(cm);

        orgImg.show();
    }

    void showAbout() {
        IJ.showMessage("About QlfUpdateLUT", "This PlugIn updates the LUT in QLF Style!");
    }
}
