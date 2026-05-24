/*
 * Seeded Region Growing for Image Stacks with Label Masks
 *
 * This file is based on the routine "seeded region growth" by Jarek Sacha
 * Image/J Plugins package net.sf.ij_plugins.im3d.grow
 * Copyright (C) 2002-2009 Jarek Sacha
 * Latest release available at http://sourceforge.net/projects/ij-plugins/
 *
 * This plugin provides a GUI for applying SRG to image stacks slice by slice,
 * using seed points extracted from a separate "label mask" stack.
 *
 * The "label mask" can be created from grey stacks using conservative thresholding
 * or a combination of thresholding and skeletonization.
 *
 * Usage example (dental imaging):
 * - Segment dentin and enamel with conservative thresholds
 * - Create masks: divide by 255, multiply by label number (2 for dentin, 3 for enamel)
 * - Combine masks using ImageCalculator with XOR
 * - Use value "1" for background labels
 *
 * The plugin automatically adjusts seed point count to the minimum across all labels.
 * Result is an 8-bit stack with the same labels as the input mask.
 *
 * Tip: Filter raw data with median filter (3x3 or 5x5 kernel) before segmentation.
 *
 * @author Karl-Heinz Kunzelmann
 * @author karl-heinz@kunzelmann.de
 * @author www.kunzelmann.de
 *
 * History:
 * - 2024: Migrated to de.kunzelmann.stacksrg package, updated for ij-plugins-toolkit 1.5.2+
 * - 2009-09-26: Initial version
 */

package de.kunzelmann.stacksrg;

import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.WindowManager;
import ij.gui.GenericDialog;
import ij.plugin.PlugIn;
import ij.process.ByteProcessor;
import ij.process.ImageProcessor;
import net.sf.ij_plugins.im3d.grow.SRG;
import net.sf.ij_plugins.io.IOUtils;
import net.sf.ij_plugins.grow.PointYXComparator;

import java.awt.Point;
import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ImageJ plugin for seeded region growing on image stacks using label masks.
 */
public class SeededRegionGrowingForStacksWithMask implements PlugIn {

    private static final Logger LOGGER = Logger.getLogger(SeededRegionGrowingForStacksWithMask.class.getName());

    // Dialog state (persisted across invocations)
    private static String title1 = "";
    private static String title2 = "";

    // Processing parameters
    private int maxNumberOfMaskPixels = 0;
    private int speedUpFactor = 10;  // Only process every nth pixel for seed extraction

    // Label management
    private int[] labels;  // Label values found in mask (0 is excluded)
    private int labelCount;  // Current number of labels found
    private Point[][] seeds;  // Seed points array [region][point]
    private int maxSeedPoints = 0;
    private int maxNumberOfLabelsInStack = 0;
    private int selectMethodToGetSeedPoints = 1;  // 0=linear, 1=distributed subset, -1=debug

    // State flags
    private boolean preliminaryExit = false;
    private boolean correctLabelMapFlag = false;
    private boolean lessThanTwoLabels = true;

    // Images
    private ImagePlus greyImage;
    private ImagePlus maskImage;
    private ImagePlus resultImage;
    private ImageStack greyStack;
    private ImageStack maskStack;
    private ImageStack resultStack;

    // Debug settings
    private boolean debug = false;
    private boolean noDialog = false;

    @Override
    public void run(String arg) {
        processStacks();
    }

    /**
     * Main processing method that coordinates the SRG workflow.
     */
    public void processStacks() {
        if (noDialog) {
            // Debug mode: load hardcoded test files
            try {
                greyImage = IOUtils.openImage("C:/temp/Ubuntu-Transfer/00-grey.tif");
                maskImage = IOUtils.openImage("C:/temp/Ubuntu-Transfer/00-mask.tif");
            } catch (IOException ex) {
                LOGGER.log(Level.SEVERE, "Failed to open test images", ex);
                return;
            }
        } else {
            showFileSelectionDialog();
            if (preliminaryExit) {
                return;
            }
        }

        greyImage.show();
        maskImage.show();
        greyStack = greyImage.getStack();
        maskStack = maskImage.getStack();

        // Validate stack dimensions match
        if (!checkStackCompatibility(greyImage, maskImage)) {
            IJ.log("Stack sizes do not match!");
            return;
        }
        IJ.log("Stack dimensions validated.");

        // Create result stack
        int width = greyImage.getWidth();
        int height = greyImage.getHeight();
        int depth = greyImage.getStackSize();
        resultStack = new ImageStack(width, height);

        // Process each slice
        for (int i = 0; i < depth; i++) {
            IJ.showProgress((double) (i + 1) / depth);

            ImageProcessor greySlice = greyStack.getProcessor(i + 1);
            ImageProcessor maskSlice = maskStack.getProcessor(i + 1);

            analyzeLabels(maskSlice);

            if (debug) {
                IJ.log("Slice " + i + ": labels=" + labels.length + ", lessThanTwoLabels=" + lessThanTwoLabels);
            }

            if (!lessThanTwoLabels) {
                try {
                    seeds = new Point[labels.length][maxSeedPoints];
                    resultStack.addSlice(null, performRegionGrowing(greySlice, maskSlice));
                } catch (Exception ex) {
                    LOGGER.log(Level.SEVERE, "Error processing slice " + i, ex);
                }
            } else {
                // Slices with fewer than 2 labels are filled with background
                ByteProcessor emptySlice = new ByteProcessor(width, height);
                emptySlice.add(1);  // Background label
                resultStack.addSlice(null, emptySlice);
            }
        }

        // Display result
        resultImage = new ImagePlus("Segmented_" + greyImage.getShortTitle(), resultStack);
        resultImage.setDisplayRange(0, maxNumberOfLabelsInStack + 1);
        resultImage.show();
    }

    /**
     * Shows dialog for selecting grey value and mask stacks.
     */
    private void showFileSelectionDialog() {
        int[] windowList = WindowManager.getIDList();
        if (windowList == null) {
            IJ.noImage();
            preliminaryExit = true;
            return;
        }

        String[] titles = new String[windowList.length];
        for (int i = 0; i < windowList.length; i++) {
            ImagePlus imp = WindowManager.getImage(windowList[i]);
            titles[i] = (imp != null) ? imp.getTitle() : "";
        }

        GenericDialog gd = new GenericDialog("SRG for Stacks", IJ.getInstance());
        gd.addMessage("Select the grey value stack and corresponding label mask:");

        String defaultGrey = title1.isEmpty() ? titles[0] : title1;
        gd.addChoice("Grey level stack:", titles, defaultGrey);

        String defaultMask = title2.isEmpty() ? titles[0] : title2;
        gd.addChoice("Label mask stack:", titles, defaultMask);

        String[] reductionFactors = {"1", "10", "20", "50", "100"};
        gd.addChoice("Seed point reduction factor:", reductionFactors, "10");

        gd.showDialog();
        if (gd.wasCanceled()) {
            preliminaryExit = true;
            return;
        }

        int index1 = gd.getNextChoiceIndex();
        int index2 = gd.getNextChoiceIndex();
        int index3 = gd.getNextChoiceIndex();

        title1 = titles[index1];
        title2 = titles[index2];
        speedUpFactor = Integer.parseInt(reductionFactors[index3]);

        greyImage = WindowManager.getImage(windowList[index1]);
        maskImage = WindowManager.getImage(windowList[index2]);
    }

    /**
     * Analyzes the mask slice to determine available labels and seed point counts.
     */
    private void analyzeLabels(ImageProcessor maskSlice) {
        labelCount = 0;
        labels = new int[1];
        lessThanTwoLabels = true;

        int w = maskSlice.getWidth();
        int h = maskSlice.getHeight();
        maxNumberOfMaskPixels = w * h;

        int[] pixelCountPerLabel = new int[253];

        // Count pixels per label (with speedup factor)
        for (int y = 0; y < h; y += speedUpFactor) {
            for (int x = 0; x < w; x += speedUpFactor) {
                int labelValue = maskSlice.getPixel(x, y);
                pixelCountPerLabel[labelValue]++;

                // Valid labels are 1-252 (0 is background, 253+ reserved by SRG)
                if (labelValue > 0 && labelValue < 253) {
                    addLabel(labelValue);
                }
            }
        }

        // Find minimum seed count across all labels
        maxSeedPoints = w * h;
        for (int c = 1; c < 253; c++) {
            if (pixelCountPerLabel[c] != 0 && pixelCountPerLabel[c] < maxSeedPoints) {
                maxSeedPoints = pixelCountPerLabel[c];
            }
        }

        // Track maximum labels for display range
        if (maxNumberOfLabelsInStack < labels.length) {
            maxNumberOfLabelsInStack = labels.length;
        }

        correctLabelMapFlag = true;
    }

    /**
     * Adds a new label to the labels array if not already present.
     */
    private void addLabel(int newLabel) {
        // Check if label already exists
        for (int i = 0; i < labelCount; i++) {
            if (labels[i] == newLabel) {
                return;
            }
        }

        // Expand array if needed
        if (labelCount >= labels.length) {
            int[] temp = new int[labels.length + 1];
            System.arraycopy(labels, 0, temp, 0, labelCount);
            labels = temp;
        }

        labels[labelCount] = newLabel;
        labelCount++;
        Arrays.sort(labels, 0, labelCount);
        lessThanTwoLabels = (labelCount < 2);
    }

    /**
     * Validates that two image stacks have compatible dimensions.
     */
    private boolean checkStackCompatibility(ImagePlus img1, ImagePlus img2) {
        int w1 = img1.getWidth(), h1 = img1.getHeight(), d1 = img1.getStackSize();
        int w2 = img2.getWidth(), h2 = img2.getHeight(), d2 = img2.getStackSize();

        if ((d1 > 1 && d2 > 1 && d1 != d2) ||
            (w1 > 1 && w2 > 1 && w1 != w2) ||
            (h1 > 1 && h2 > 1 && h1 != h2)) {
            IJ.error("SeededRegionGrowingForStacks",
                    "Grey stack and mask must have identical dimensions");
            return false;
        }
        return true;
    }

    /**
     * Performs seeded region growing on a single slice.
     */
    public ByteProcessor performRegionGrowing(ImageProcessor greySlice, ImageProcessor maskSlice) throws Exception {
        final ByteProcessor image = (ByteProcessor) greySlice;
        final SRG srg = new SRG();
        srg.setImage(image);

        // Extract seeds based on selected method
        switch (selectMethodToGetSeedPoints) {
            case 0:
                extractSeedsLinear(maskSlice);
                break;
            case 1:
                extractSeedsDistributed(maskSlice);
                break;
            case -1:
                setSampleSeedsForDebugging();
                break;
        }

        // Convert Point[][] to ByteProcessor for new API (ij-plugins-toolkit 1.5.2+)
        ByteProcessor seedImage = toSeedImage(seeds, image.getWidth(), image.getHeight());
        srg.setSeeds(seedImage);
        srg.setNumberOfAnimationFrames(50);
        srg.run();

        final ByteProcessor regionMask = srg.getRegionMarkers();

        if (debug) {
            ImageStack animStack = srg.getAnimationStack();
            new ImagePlus("Animation_" + greyImage.getShortTitle(), animStack).show();
        }

        if (correctLabelMapFlag) {
            remapLabels(regionMask);
        }

        return regionMask;
    }

    /**
     * Remaps SRG output labels (1, 2, 3...) back to original label values.
     */
    private void remapLabels(ByteProcessor regionMask) {
        for (int y = 0; y < regionMask.getHeight(); y++) {
            for (int x = 0; x < regionMask.getWidth(); x++) {
                int srgLabel = regionMask.get(x, y);
                if (srgLabel > 0 && srgLabel <= labels.length) {
                    regionMask.set(x, y, labels[srgLabel - 1]);
                }
            }
        }
    }

    /**
     * Extracts seed points linearly (first N points found per label).
     */
    private void extractSeedsLinear(ImageProcessor maskSlice) {
        for (int u = 0; u < labels.length; u++) {
            for (int y = 0; y < maskSlice.getHeight(); y += speedUpFactor) {
                for (int x = 0; x < maskSlice.getWidth(); x += speedUpFactor) {
                    if (maskSlice.getPixel(x, y) == labels[u]) {
                        for (int v = 0; v < maxSeedPoints; v++) {
                            seeds[u][v] = new Point(x, y);
                        }
                    }
                }
            }
        }
    }

    /**
     * Extracts seed points as an evenly distributed subset.
     */
    private void extractSeedsDistributed(ImageProcessor maskSlice) {
        for (int u = 0; u < labels.length; u++) {
            Point[] allPoints = extractPointsForLabel(u, maskSlice);

            if (debug) {
                IJ.log("Label " + u + ": " + allPoints.length + " points, using " + maxSeedPoints);
            }

            // Select evenly distributed subset
            int step = allPoints.length / maxSeedPoints;
            for (int v = 0; v < maxSeedPoints; v++) {
                seeds[u][v] = allPoints[v * step];
            }
        }
    }

    /**
     * Extracts all points belonging to a specific label.
     */
    private Point[] extractPointsForLabel(int labelIndex, ImageProcessor slice) {
        Set<Point> points = new TreeSet<>(new PointYXComparator());

        for (int y = 0; y < slice.getHeight(); y += speedUpFactor) {
            for (int x = 0; x < slice.getWidth(); x += speedUpFactor) {
                if (slice.getPixel(x, y) == labels[labelIndex]) {
                    points.add(new Point(x, y));
                }
            }
        }

        return points.toArray(new Point[0]);
    }

    /**
     * Sets fixed seed points for debugging purposes.
     */
    private void setSampleSeedsForDebugging() {
        seeds = new Point[2][2];
        seeds[0][0] = new Point(1, 1);
        seeds[1][0] = new Point(60, 60);
        seeds[1][1] = new Point(65, 65);
    }

    /**
     * Converts Point[][] seeds to ByteProcessor format required by ij-plugins-toolkit 1.5.2+.
     * <p>
     * This method reimplements SRG2DBase.toSeedImage() since that class is package-private.
     * The first array index refers to the region (region number = index + 1).
     * The second index is a seed point within that region.
     *
     * @param seeds  array of seed points per region
     * @param width  image width
     * @param height image height
     * @return seed image as ByteProcessor
     */
    private static ByteProcessor toSeedImage(Point[][] seeds, int width, int height) {
        ByteProcessor seedImage = new ByteProcessor(width, height);
        for (int region = 0; region < seeds.length; region++) {
            int regionLabel = region + 1;
            for (Point seed : seeds[region]) {
                if (seed != null && seed.x >= 0 && seed.x < width && seed.y >= 0 && seed.y < height) {
                    seedImage.set(seed.x, seed.y, regionLabel);
                }
            }
        }
        return seedImage;
    }
}
