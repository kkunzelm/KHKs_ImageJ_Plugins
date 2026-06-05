/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.qlf;

/**
 * Quantile Statistics Plugin for ImageJ.
 *
 * This plugin calculates the quantiles for float images and stacks.
 *
 * What is meant by "quantile"?
 *
 * Citation from http://en.wikibooks.org/wiki/Statistics/Summary/Quantiles
 *
 * Quantiles are statistics that describe various subdivisions of a
 * frequency distribution into equal proportions. The simplest division
 * that can be envisioned is into two equal halves and the quantile that
 * does this, the median value of the variate, is used also as a measure
 * of central tendency for the distribution.
 *
 * When division is into four parts the values of the variate corresponding
 * to 25%, 50% and 75% of the total distribution are called quartiles.
 *
 * In this program additional quantiles are used:
 *     1, 2, 5, 10, 20, 25, 50, 75, 80, 90, 95, 98, 99
 *
 * Currently these quantiles are hard coded into this plugin. A more elegant
 * approach would be to use an INI file for the quantiles. This remains a
 * task for future development.
 *
 * Historical context:
 * This evaluation was first used in a habilitation thesis and was applied to
 * difference images of teeth (before and after wear). The file format was
 * developed by Wolfram Gloger.
 *
 * In difference images, unchanged areas could be zero (at least theoretically),
 * which means that zeros must be included in the evaluation. Therefore, background
 * zero values cannot be used as a mask for the evaluation. Before this plugin
 * is called, background zero values should be set to NaN (Not a Number). Then
 * positive, negative, and zero values are evaluated separately. See related
 * utilities (setZero2NaN, setNaN2Zero, clearNaNOutside, FillNaN) to mask
 * background zeros as NaN.
 *
 * History:
 * - 30.6.2010: Rewritten for stack support
 * - 2.3.2006: Initial version
 * - 5.6.2006: Corrections by Sarakatsanis
 */

import ij.*;
import ij.IJ;
import ij.ImagePlus;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;
import ij.text.TextPanel;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.TreeMap;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;

public class QuantileStatistics_ implements PlugInFilter {

    ImagePlus orgImg;
    ImageStack imgSt;
    int stackSize;
    TreeMap<Integer, Float> quantilMap = new TreeMap<>();

    public int setup(String arg, ImagePlus imp) {
        orgImg = imp;
        return DOES_32;
    }

    public void run(ImageProcessor ip) {

        int posp = 0, negp = 0, zero = 0;
        int width = ip.getWidth();
        int height = ip.getHeight();
        stackSize = orgImg.getStackSize();
        int length = width * height;
        int sumOfPixelsInStack = width * height * stackSize;

        imgSt = orgImg.getStack();

        // Work on a copy of the array to prevent the image from being
        // modified during sorting
        float[] copyOfImagePixels = new float[sumOfPixelsInStack];

        for (int n = 1; n <= stackSize; n++) {

            // Get the slice n
            ip = imgSt.getProcessor(n);

            // Define an array that references the pixels of the image
            float[] arrayOfImagePixels = (float[]) ip.getPixels();

            // Usage of arraycopy:
            // static void arraycopy(Object src, int srcPos, Object dest, int destPos, int length)
            // Copies length entries from array src starting at position srcPos to array dest
            // starting at position destPos. This method is faster for large arrays than a
            // custom copy loop.
            System.arraycopy(arrayOfImagePixels, 0, copyOfImagePixels, ((n - 1) * length), length);
        }

        // A sorted array is required for quantile (n-tile) calculation
        java.util.Arrays.sort(copyOfImagePixels);

        // Arrays.sort places NaN values (which might be present in an image) at the
        // end of the array - the higher index numbers are the NaNs

        // Determine the number of positive, negative, and zero pixels
        // This is needed later as the number of defined pixels (some pixels could be excluded as NaN)
        for (int a = 0; a < copyOfImagePixels.length; a++) {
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
        double sum = 0;
        double sum_2 = 0;
        double sum2 = 0;
        double sumc = 0;

        // Find image min and max using the sorted array
        float min = copyOfImagePixels[0];
        float max = copyOfImagePixels[negp + posp + zero - 1];

        // Generate histogram
        double scale = nBins / (max - min);
        int index;

        // It might be more elegant to determine n in the next loop using if (pixel not NaN) then n = n + 1
        int n = posp + negp + zero; // pixel count = number of defined pixels = all which are not NaN

        for (int z = 0; z < n; z++) {

            float v = copyOfImagePixels[z];
            sum += v;
            sum_2 += v * v;

            index = (int) (scale * (v - min));
            if (index >= nBins) {
                index = nBins - 1;
            }
            histogram[index]++;
        }

        // Mean
        double mean = sum / n;

        // Standard Deviation using compensated variance algorithm
        for (int z = 0; z < n; z++) {
            double x = copyOfImagePixels[z];
            sum2 = sum2 + java.lang.Math.pow((x - mean), 2); // (x-mean)^2
            sumc = sumc + (x - mean);
        }
        double variance = (sum2 - (sumc * sumc) / n) / (n - 1);
        double stdDevComp = Math.sqrt(variance); // Compensated variance from Wikipedia

        double stdDev = (n * sum_2 - sum * sum) / n;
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
         *
         * An even better description can be found at:
         * http://en.wikipedia.org/wiki/Algorithms_for_calculating_variance
         *
         * def compensated_variance(data):
         *     n = 0
         *     sum1 = 0
         *     for x in data:
         *         n = n + 1
         *         sum1 = sum1 + x
         *     mean = sum1/n
         *
         *     sum_2 = 0
         *     sumc = 0
         *     for x in data:
         *         sum_2 = sum_2 + (x - mean)**2
         *         sumc = sumc + (x - mean)
         *     variance = (sum_2 - sumc**2/n)/(n - 1)
         *     return variance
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
        textPanel.appendLine("afile_name	" + orgImg.getTitle());

        textPanel.appendLine("min	" + min);
        textPanel.appendLine("max	" + max);
        textPanel.appendLine("mean	" + mean);
        textPanel.appendLine("stddev	" + stdDev);
        textPanel.appendLine("stddevComp	" + stdDevComp);

        for (int a = 0; a < quantilMap.size(); a++) {
            textPanel.appendLine("quant(" + q[a] + " %)	" + quantilMap.get(Integer.valueOf(q[a])));
        }
        textPanel.appendLine("n_defined	" + (posp + negp + zero));
        textPanel.appendLine("n_def_pos	" + posp);
        textPanel.appendLine("n_def_neg	" + negp);

        JFrame tw = new JFrame("Quantile Statistics for Difference Images");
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
        tw.setVisible(true);
    }

    void showAbout() {
        IJ.showMessage("About QlfLinearStatitics_...", "This PlugIn does QLF-Statistics !");
    }
}
