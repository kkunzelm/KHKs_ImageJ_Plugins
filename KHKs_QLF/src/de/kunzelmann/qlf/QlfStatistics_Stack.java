/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.qlf;

/**
 * QLF Statistics Stack Plugin for ImageJ.
 *
 * This plugin calculates quantile statistics for 32-bit float images and stacks.
 * It replaces QlfStatistics_.java as it can handle both single images and stacks.
 *
 * Note: Currently there is no option to select between image and stack modes.
 * This feature may be added in a future version.
 *
 * Quantiles are defined in the source code. A more elegant approach would
 * be to define them via an INI file. Additional histogram statistics can
 * be obtained via the menu item Analyze -> "Histogram".
 *
 * History:
 * - 14.1.2013: Added support for image stacks
 * - 2.3.2006: Initial version
 * - 5.6.2006: Corrections by Sarakatsanis
 */

import ij.*;
import ij.plugin.filter.PlugInFilter;
import ij.process.*;
import ij.text.TextPanel;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.TreeMap;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;

public class QlfStatistics_Stack implements PlugInFilter {

    ImagePlus imp;
    ImageStack img1;

    TreeMap<Integer, Float> quantilMap = new TreeMap<>();
    int stackSize;

    public int setup(String arg, ImagePlus imp) {
        this.imp = imp;
        System.out.println("testpoint 1");
        return DOES_32;
    }

    public void run(ImageProcessor ip) {
        System.out.println("testpoint 2");

        int posp = 0, negp = 0, zero = 0;

        int width = ip.getWidth();
        int height = ip.getHeight();

        boolean isstack = (imp.getStackSize() != 1);
        int length = width * height * imp.getStackSize(); // If single image, imp.getStackSize() = 1
        System.out.println("imp.getStackSize: " + imp.getStackSize());
        float[] copyOfImagePixels = new float[length];

        if (!isstack) {

            // Define an array that references the pixels of the image
            float[] arrayOfImagePixels = (float[]) ip.getPixels();

            // Work on a copy of the array to prevent the image from being
            // modified during sorting
            System.arraycopy(arrayOfImagePixels, 0, copyOfImagePixels, 0, length);

        } else { // We have a stack, so loop through all ImageProcessors
            System.out.println("testpoint 3");
            ImageStack stack = imp.getStack();

            for (int z = 1; z <= imp.getStackSize(); z++) {

                ImageProcessor theSlice = stack.getProcessor(z);
                // Define an array that references the pixels of the image
                float[] arrayOfImagePixels = (float[]) theSlice.getPixels();

                // Work on a copy of the array to prevent the image from being
                // modified during sorting
                System.out.println("inner loop: z = " + z + " position z-1*width*height: " + (z - 1) * width * height);
                System.arraycopy(arrayOfImagePixels, 0, copyOfImagePixels, (z - 1) * width * height, width * height);
            }
        }

        // A sorted array is required for quantile (n-tile) calculation
        java.util.Arrays.sort(copyOfImagePixels);
        System.out.println("testpoint 4");

        // Determine the number of positive, negative, and zero pixels
        for (int a = 0; a < length; a++) {
            float f = copyOfImagePixels[a];

            if (f < 0) {
                negp++;
            }
            if (f > 0) {
                posp++;
            }
            if (f == 0) {
                zero++;
            }
            // Note: Float.NaN is not counted as checking for it requires special handling
        }

        // Classic histogram evaluation starts here
        int nBins = 256;

        int[] histogram = new int[nBins];
        float sum = 0;
        float sum2 = 0;

        // Find image min and max using the sorted array
        float min = copyOfImagePixels[0];
        float max = copyOfImagePixels[negp + posp + zero - 1];

        // Generate histogram
        float binSize = (max - min) / nBins;

        double scale = nBins / (max - min);
        int index;
        int n = posp + negp + zero; // pixel count = number of defined pixels

        for (int z = 0; z < n; z++) {

            float v = copyOfImagePixels[z];

            sum += v;
            sum2 += v * v;
            index = (int) (scale * (v - min));
            if (index >= nBins) {
                index = nBins - 1;
            }
            histogram[index]++;
        }

        // Mean
        double mean = sum / n;

        // Standard Deviation
        double stdDev = (n * sum2 - sum * sum) / n;
        if (stdDev > 0) {
            stdDev = Math.sqrt(stdDev / (n - 1));
        } else {
            stdDev = 0;
        }

        /*
         * Note: Potential numerical improvement
         *
         * While the above method to calculate the standard deviation is correct
         * in theory and will often work well enough, it is extremely vulnerable
         * to the effects of roundoff error in computer floating point operations.
         * It is possible to end up taking the square root of a negative number.
         *
         * The problem, together with a better solution, is described in
         * Donald Knuth's "The Art of Computer Programming, Volume 2:
         * Seminumerical Algorithms", section 4.2.2. The solution is to compute
         * mean and standard deviation using a recurrence relation:
         *
         * M(1) = x(1), M(k) = M(k-1) + (x(k) - M(k-1)) / k
         * S(1) = 0, S(k) = S(k-1) + (x(k) - M(k-1)) * (x(k) - M(k))
         *
         * for 2 <= k <= n, then
         *
         * sigma = sqrt(S(n) / (n - 1))
         *
         * Knuth attributes this method to B.P. Welford, Technometrics, 4, (1962), 419-420.
         */

        // Initialize quantile map
        int q[] = {1, 2, 5, 10, 20, 25, 50, 75, 80, 90, 95, 98, 99};

        for (int j = 0; j < q.length; j++) {
            quantilMap.put(Integer.valueOf(q[j]), Float.valueOf(0));
        }

        // Determine the quantiles as defined in the quantile map
        float oldValue = 0;

        // q = number of individual quantiles - see quantilMap above
        for (int j = 0; j < q.length; j++) {

            // Variable i corresponds to the individual value (pixel) in the sorted array
            // qpr is the pixel that corresponds to the percentage value
            // Total length is length, 1% is length divided by 100
            // By multiplying with q[i] we get the desired value
            // The length of defined pixels is used so that NaN is not included in quantiles
            double qpr = (q[j] * (negp + posp + zero) / 100);
            for (int i = 0; i < qpr; i++) {
                // oldValue was initialized with zero, now the content/value of the quantile pixel is assigned
                oldValue = copyOfImagePixels[i];
            }
            quantilMap.put(Integer.valueOf(q[j]), Float.valueOf(oldValue));
        }

        // Show statistics
        final TextPanel textPanel = new TextPanel("Title");
        textPanel.setColumnHeadings("Description	Value");
        textPanel.appendLine("afile_name	" + imp.getTitle());

        textPanel.appendLine("min	" + min);
        textPanel.appendLine("max	" + max);
        textPanel.appendLine("mean	" + mean);
        textPanel.appendLine("stddev	" + stdDev);

        for (int a = 0; a < quantilMap.size(); a++) {
            textPanel.appendLine("quant(" + q[a] + " %)	" + quantilMap.get(Integer.valueOf(q[a])));
        }
        textPanel.appendLine("n_defined	" + (posp + negp + zero));
        textPanel.appendLine("n_def_pos	" + posp);
        textPanel.appendLine("n_def_neg	" + negp);

        JFrame tw = new JFrame("Statistics for linear interpolation");
        JButton but = new JButton("Save as...");
        but.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                textPanel.saveAs("");
            }
        });
        BoxLayout box = new BoxLayout(tw.getContentPane(), BoxLayout.Y_AXIS);
        tw.getContentPane().setLayout(box);
        tw.getContentPane().add(textPanel);
        tw.getContentPane().add(but);
        tw.setBounds(200, 200, 350, 400);
        System.out.println("testpoint 5");
        tw.setVisible(true);
    }

    void showAbout() {
        IJ.showMessage("About QlfLinearStatitics_...", "This PlugIn does QLF-Statistics !");
    }
}
