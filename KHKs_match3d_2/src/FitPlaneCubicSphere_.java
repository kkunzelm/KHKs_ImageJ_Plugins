/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

/**
 * ImageJ plugin for removing non-uniform background using surface fitting.
 *
 * Finds a least-squares fit of background samples to one of three intensity
 * profiles: 1) a plane, 2) a 2D cubic polynomial, or 3) a sphere. The estimated
 * background is subtracted from the input image.
 *
 * This plugin can operate on either the current slice or an entire stack.
 * Background fitting operates on a slice-by-slice basis. The background
 * estimate image may be created to inspect the quality of the fit.
 *
 * Usage:
 * - Define regions of interest using ImageJ's selection tools
 * - Add ROIs to the ROI Manager (Analyze > Tools > ROI Manager)
 * - ROIs should be dispersed across the image for best results
 *
 * During background subtraction, negative values may be created. For 16-bit
 * images, the plugin computes an offset to keep all values above zero.
 *
 * References:
 * - Nonuniform_Background_Removal plugin (http://wwwx.cs.unc.edu/~cquammen/)
 * - David Eberly, "Least Squares Fitting of Data", Geometric Tools LLC
 *   (Planar Fitting of 3D Points of Form (x, y, f(x, y)))
 *
 * Supports 16-bit short and 32-bit float images/stacks.
 */

import Jama.*;
import ij.*;
import ij.gui.*;
import ij.measure.Calibration;
import ij.plugin.*;
import ij.plugin.frame.*;
import ij.process.*;
import java.awt.*;
import java.util.*;

/**
 * @author Cory Quammen <cquammen [@] cs [dot] unc [dot] edu>
 * @author Karl-Heinz Kunzelmann <karl-heinz [@] kunzelmann [dot] de>
 */


public class FitPlaneCubicSphere_ implements PlugIn {


    private final String SURFACE_TYPE_PREF = "Nonuniform_Background_Removal.Surface_Type";
    private final String PROCESS_STACK_PREF = "Nonuniform_Background_Removal.Do_Stack";
    private final String SHOW_ERROR_PREF = "Nonuniform_Background_Removal.Show_Error";
    String surfaceTypes[] = new String[] { "Fit Plane", "Fit Cubic Surface", "Fit Sphere" };
    private String surface = surfaceTypes[0];
    private boolean processStack = true;
    private boolean showError = false;

    /*
     * (non-Javadoc)
     *
     * @see ij.plugin.PlugIn#run(java.lang.String)
     */
    @Override
    public void run(String args) {
        ImagePlus currentImage = WindowManager.getCurrentImage();
        if (currentImage == null) {
            IJ.noImage();
            return;
        }

        RoiManager rm = RoiManager.getInstance();
        if (rm == null) {
            IJ.showMessage("Analyze->Tools->ROI Manager must be open");
            return;
        }

        Roi[] rois = rm.getRoisAsArray();
        if (rois.length == 0) {
            IJ
            .showMessage("No regions of interested defined. Please define at least"
                         + "one and add it to the ROI manager");
            return;
        }

        // GUI widget
        getPreferences();
        GenericDialog gd = new GenericDialog("Nonuniform Background Removal for Float Images");
        gd.addChoice("Surface type: ", surfaceTypes, surface);
        gd.addCheckbox("Apply to entire stack", processStack);
        gd.addCheckbox("Show background estimate image", showError);
        gd.showDialog();
        if (gd.wasCanceled()) {
            return;
        }

        surface = gd.getNextChoice();
        processStack = gd.getNextBoolean();
        showError = gd.getNextBoolean();

        ImagePlus removed;
        if (currentImage.getProcessor() instanceof ShortProcessor) {
            removed = removeBackground16(currentImage);
        } else if (currentImage.getProcessor() instanceof FloatProcessor) {
            removed = removeBackground32(currentImage);
        } else {
            IJ.showMessage("Radial Sweep", "16-bit short or 32-bit float image or stack required.");
            return;
        }

        if (removed != null) {
            removed.show();
        }

        // Save these preferences
        savePreferences();

    }

    /**
     * Removes a background intensity from each currentImage slice. Assumes a set of
     * regions of interest in the background level have been defined. Values in
     * these regions of interest will be used to find a best fit. For each currentImage
     * slice, the values will be used to find the best fitting plane equation or
     * the best fitting cubic surface. Once the parameters of the fit object
     * have been found, the background surface intensity at each pixel is taken
     * to be the value of the best-fit surface. This estimated background level
     * is then removed from the slice.
     *
     *
         * @param image
     * @return Image with background removed.
     */
    public ImagePlus removeBackground16(ImagePlus image) {
        // Get background currentImage
        ImagePlus bgImage;
        if (surface.equals(surfaceTypes[0])) {
            bgImage = getPlaneBackground16(image);
        } else {
            bgImage = getCubicSplineSurfaceBackground16(image);
        }

        if (showError) {
            bgImage.show();
        }

        // Find offset to add to the corrected currentImage so it stays above 0.
        int offset = getCorrectionOffset(image, bgImage);

        // Get corrected currentImage
        return getCorrectedImage(image, bgImage, offset);
    }

    public ImagePlus removeBackground32(ImagePlus image) {
        // Get background currentImage
        ImagePlus bgImage;
        if (surface.equals(surfaceTypes[0])) {
            bgImage = getPlaneBackground32(image);
        } else if (surface.equals(surfaceTypes[2])) {
            bgImage = getSphereBackground32(image);
        } else {
            bgImage = getCubicSplineSurfaceBackground32(image);
        }

        if (showError) {
            bgImage.show();
        }

        return getCorrectedImage(image, bgImage);
    }


    /**
     * Fits a background to a plane, returning the background currentImage.
     *
         * @param image
     * @return Estimated currentImage background.
     */
    public ImagePlus getPlaneBackground16(ImagePlus image) {
        // Create stack
        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        ImageStack outputStack = new ImageStack(stackWidth, stackHeight);
        ImageStack inputStack = image.getStack();

        // Initialize storage arrays.
        int numPixels = getNumberOfSamples();
        double xPts[] = new double[numPixels];
        double yPts[] = new double[numPixels];
        double vals[] = new double[numPixels];

        // Process slices independently.
        int sliceBegin = processStack ? 1 : image.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : image
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            ShortProcessor input = (ShortProcessor) inputStack
                                   .getProcessor(slice);
            ShortProcessor output = new ShortProcessor(stackWidth, stackHeight);

            // Collection points used for fitting and set up linear system to
            // solve.
            double m[][] = new double[3][3];
            double b[] = new double[3];
            getPixels(input, xPts, yPts, vals);
            getPlaneMatrixVector(xPts, yPts, vals, m, b);

            Matrix mmat = new Matrix(m);
            Matrix bvec = new Matrix(b, b.length);
            Matrix xvec = mmat.solve(bvec);

            // Generate background currentImage pixels (z = ax + by + c) and subtract
            // from slice.
            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    int z = (int) Math.floor(xvec.get(0, 0) * x
                                             + xvec.get(1, 0) * y + xvec.get(2, 0));
                    output.putPixel(x, y, z);
                }
            }
            IJ.showProgress(slice, 3 * sliceEnd);

            // Add this slice to the new currentImage.
            outputStack.addSlice("slice", output);
        }

        // Create a new ImagePlus object with this stack.
        ImagePlus bg = new ImagePlus(image.getTitle() + " - Plane Background",
                                     outputStack);

        return bg;
    }


    public ImagePlus getPlaneBackground32(ImagePlus image) {
        // Create stack
        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        ImageStack outputStack = new ImageStack(stackWidth, stackHeight);
        ImageStack inputStack = image.getStack();

        // Initialize storage arrays.
        int numPixels = getNumberOfSamples();
        double xPts[] = new double[numPixels];
        double yPts[] = new double[numPixels];
        double vals[] = new double[numPixels];

        // Process slices independently.
        int sliceBegin = processStack ? 1 : image.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : image
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            FloatProcessor input = (FloatProcessor) inputStack
                                   .getProcessor(slice);
            FloatProcessor output = new FloatProcessor(stackWidth, stackHeight);

            // Collection points used for fitting and set up linear system to
            // solve.
            double m[][] = new double[3][3];
            double b[] = new double[3];
            getPixels(input, xPts, yPts, vals);
            getPlaneMatrixVector(xPts, yPts, vals, m, b);

            Matrix mmat = new Matrix(m);
            Matrix bvec = new Matrix(b, b.length);
            Matrix xvec = mmat.solve(bvec);

            // Generate background currentImage pixels (z = ax + by + c) and subtract
            // from slice.
            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    float z = (float)(xvec.get(0, 0) * x
                                      + xvec.get(1, 0) * y + xvec.get(2, 0));
                    output.setf(x, y, z);
                }
            }
            //IJ.showProgress(slice, 3 * sliceEnd);
            IJ.showProgress((double)(slice) / sliceEnd);

            // Add this slice to the new currentImage.
            outputStack.addSlice("slice", output);
        }

        // Create a new ImagePlus object with this stack.
        ImagePlus bg = new ImagePlus(image.getTitle() + " - Plane Background",
                                     outputStack);

        return bg;
    }


    /**
     * Sets up linear system to solve for plane parameters.
     *
     * @param xPts
     *            Array of x values.
     * @param yPts
     *            Array of y values.
     * @param vals
     *            Array of intensity values.
     * @param m
     *            Matrix in system.
     * @param b
     *            Vector in system.
     */
    private void getPlaneMatrixVector(double xPts[], double yPts[],
                                      double vals[], double m[][], double b[]) {
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 3; i++) {
                m[i][j] = 0.0;
            }
            b[j] = 0.0;
        }

        int n = xPts.length;
        for (int i = 0; i < n; i++) {
            double x = xPts[i];
            double y = yPts[i];
            double z = vals[i];
            m[0][0] += x * x;
            m[0][1] += x * y;
            m[0][2] += x;
            m[1][0] += x * y;
            m[1][1] += y * y;
            m[1][2] += y;
            m[2][0] += x;
            m[2][1] += y;
            m[2][2] += 1.0f;
            b[0] += x * z;
            b[1] += y * z;
            b[2] += z;
        }
    }



    /**
    * Fits a background to a sphere, returning the background currentImage.
    *
        * @param image
    * @return Estimated currentImage background.
    */
    public ImagePlus getSphereBackground32(ImagePlus image) {
        // Create stack
        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        ImageStack outputStack = new ImageStack(stackWidth, stackHeight);
        ImageStack inputStack = image.getStack();

        // Initialize storage arrays.
        int numPixels = getNumberOfSamples();

        if (numPixels < 5) {
            IJ.error("ROI Manager contains < 5 point ROIs./n" +
                     "Add some ROIs and try again.");
        }

        double xPts[] = new double[numPixels];
        double yPts[] = new double[numPixels];
        double vals[] = new double[numPixels];

        // Process slices independently.
        int sliceBegin = processStack ? 1 : image.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : image
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            FloatProcessor input = (FloatProcessor) inputStack
                                   .getProcessor(slice);
            FloatProcessor output = new FloatProcessor(stackWidth, stackHeight);

            // Collection points used for fitting and set up linear system to
            // solve.
            double m[][] = new double[3][3];
            double b[] = new double[3];
            getPixels(input, xPts, yPts, vals);

//********************************* add here sphere fitting


            Calibration cal = image.getCalibration();
            double vW = cal.pixelWidth;
            double vH = cal.pixelHeight;
            String units = cal.getUnit();
            double[] datapoints = new double[3 * numPixels];
            double xSum = 0;
            double ySum = 0;
            double zSum = 0;

            for (int i = 0; i < numPixels; i++) {
                // Populate datapoints array with scaled coordinates
                datapoints[3 * i] = xPts[i] * vW;
                datapoints[3 * i + 1] = yPts[i] * vH;
                datapoints[3 * i + 2] = vals[i];

                // Accumulate sums for centroid calculation
                xSum += datapoints[3 * i];
                ySum += datapoints[3 * i + 1];
                zSum += datapoints[3 * i + 2];

            }


            int no_p = numPixels;

            double[] centroid = {xSum / no_p, ySum / no_p, zSum / no_p};
            double[] r = new double[no_p];
            double g_new = 100.0;
            double g_old = 1.0;
            double radius = 0;

            for (int i = 0; i < no_p; i++) {
                radius += Math.sqrt(Math.pow(datapoints[3 * i] - centroid[0], 2) + Math.pow(datapoints[3 * i + 1] - centroid[1], 2)
                                    + Math.pow(datapoints[3 * i + 2] - centroid[2], 2));
            }

            radius /= no_p;
            while (Math.abs(g_new - g_old) > 1e-8) {    // Convergence threshold for iterative refinement
                Matrix J = new Matrix(no_p, 4);
                double[][] Jp = J.getArray();
                Matrix d = new Matrix(no_p, 1);
                double[][] dp = d.getArray(); //dp is a pointer to d's values
                g_old = g_new;
                for (int i = 0; i < no_p; i++) {
                    r[i] = Math.sqrt(Math.pow(datapoints[3 * i] - centroid[0], 2) + Math.pow(datapoints[3 * i + 1] - centroid[1], 2)
                                     + Math.pow(datapoints[3 * i + 2] - centroid[2], 2));
                    dp[i][0] = r[i] - radius;
                    Jp[i][0] = -(datapoints[3 * i] - centroid[0]) / r[i];
                    Jp[i][1] = -(datapoints[3 * i + 1] - centroid[1]) / r[i];
                    Jp[i][2] = -(datapoints[3 * i + 2] - centroid[2]) / r[i];
                    Jp[i][3] = -1;
                }
                d = d.times(-1);
                Matrix J1 = J;
                J = J.transpose();
                Matrix J2 = J.times(J1);
                Matrix Jd = J.times(d);
                Matrix x = J2.inverse().times(Jd);
                double[][] xp = x.getArray();
                centroid[0] += xp[0][0];
                centroid[1] += xp[1][0];
                centroid[2] += xp[2][0];
                radius += xp[3][0];
                d = d.times(-1);
                Matrix G = J.times(d);
                double[][] Gp = G.getArray();
                g_new = 0.0;
                for (int i = 0; i < 4; i++) {
                    g_new += Gp[i][0];
                }

                IJ.log("Centroid = (" + centroid[0] + ", " + centroid[1] + ", " + centroid[2] + "): Radius = " + radius + " " + units);

            }
//********************************* add here background calculation with sphere parameters

            // Generate background currentImage pixels
            // Center at Arbitrary Point (h,k,l), Radius r
            // (x - h)*(x - h) + (y - k)*(y - k) + (z - l)*(z - l) = r*r
            // given x, y, z, r and h, k
            //      with h,k,l = centroid[..], x,y = image coord
            // solved for z
            // z - l = sqrt(r*r - (x-h)*(x-h) - (y-k)*(y-k));
            //     z = l + sqrt(r*r - (x-h)*(x-h) - (y-k)*(y-k));

            // and subtract from slice.
            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    // Sphere equation: z = l + sqrt(r² - (x-h)² - (y-k)²)
                    // where (h,k,l) = centroid, r = radius
                    float z = (float)(centroid[2] + Math.sqrt(radius * radius
                                      - ((x * vW) - centroid[0]) * ((x * vW) - centroid[0])
                                      - ((y * vH) - centroid[1]) * ((y * vH) - centroid[1])));
                    output.setf(x, y, z);
                }
            }
            //IJ.showProgress(slice, 3 * sliceEnd);
            IJ.showProgress((double)(slice) / sliceEnd);

            // Add this slice to the new currentImage.
            outputStack.addSlice("slice", output);
        }

        // Create a new ImagePlus object with this stack.
        ImagePlus bg = new ImagePlus(image.getTitle() + " - Fitted Sphere Background",
                                     outputStack);

        return bg;
    }



    /**
     * Fits and removes a background that fits a cubic surface profile.
     *
         * @param image
     * @return Image with background removed.
     */


    public ImagePlus getCubicSplineSurfaceBackground16(ImagePlus image) {
        // Create stack
        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        ImageStack outputStack = new ImageStack(stackWidth, stackHeight);
        ImageStack inputStack = image.getStack();

        // Collection points used for fitting.
        int numPixels = getNumberOfSamples();
        double xPts[] = new double[numPixels];
        double yPts[] = new double[numPixels];
        double vals[] = new double[numPixels];
        getPixels((ShortProcessor) image.getProcessor(), xPts, yPts, vals);

        // Process slices independently.
        int sliceBegin = processStack ? 1 : image.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : image
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            ShortProcessor input = (ShortProcessor) inputStack
                                   .getProcessor(slice);
            ShortProcessor output = new ShortProcessor(stackWidth, stackHeight);

            // Collection points and values.
            double m[][] = new double[numPixels][10];
            double b[] = new double[numPixels];
            getPixels(input, xPts, yPts, vals);
            getCubicMatrixVector(xPts, yPts, vals, m, b);

            Matrix mmat = new Matrix(m);
            Matrix bvec = new Matrix(b, b.length);
            Matrix mt = mmat.transpose();
            Matrix mtm = mt.times(mmat);
            Matrix mtc = mt.times(bvec);
            Matrix cvec = mtm.solve(mtc);
            double c[] = cvec.getColumnPackedCopy();

            // Generate background image pixels and subtract
            // from slice.
            // f(x,y) = c0 + c1x + c2y + c3xy + c4xx + c5yy + c6xxy + c7xyy +
            // c8xxx + c9yyy
            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    double z = c[0] + c[1] * x + c[2] * y + c[3] * x * y;
                    z += c[4] * x * x + c[5] * y * y + c[6] * x * x * y;
                    z += c[7] * x * y * y + c[8] * x * x * x + c[9] * y * y * y;
                    int zInt = (int) Math.floor(z);
                    output.putPixel(x, y, zInt);
                }
            }
            IJ.showProgress(slice, 3 * sliceEnd);

            // Add this slice to the new image.
            outputStack.addSlice("slice", output);
        }

        // Create a new ImagePlus object with this stack.
        ImagePlus bg = new ImagePlus(image.getTitle()
                                     + " - Cubic Polynomial Background", outputStack);

        return bg;
    }


    public ImagePlus getCubicSplineSurfaceBackground32(ImagePlus image) {
        // Create stack
        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        ImageStack outputStack = new ImageStack(stackWidth, stackHeight);
        ImageStack inputStack = image.getStack();

        // Collection points used for fitting.
        int numPixels = getNumberOfSamples();
        double xPts[] = new double[numPixels];
        double yPts[] = new double[numPixels];
        double vals[] = new double[numPixels];
        getPixels((FloatProcessor) image.getProcessor(), xPts, yPts, vals);

        // Process slices independently.
        int sliceBegin = processStack ? 1 : image.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : image
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            FloatProcessor input = (FloatProcessor) inputStack
                                   .getProcessor(slice);
            FloatProcessor output = new FloatProcessor(stackWidth, stackHeight);

            // Collection points and values.
            double m[][] = new double[numPixels][10];
            double b[] = new double[numPixels];
            getPixels(input, xPts, yPts, vals);
            getCubicMatrixVector(xPts, yPts, vals, m, b);

            Matrix mmat = new Matrix(m);
            Matrix bvec = new Matrix(b, b.length);
            Matrix mt = mmat.transpose();
            Matrix mtm = mt.times(mmat);
            Matrix mtc = mt.times(bvec);
            Matrix cvec = mtm.solve(mtc);
            double c[] = cvec.getColumnPackedCopy();

            // Generate background currentImage pixels and subtract
            // from slice.
            // f(x,y) = c0 + c1x + c2y + c3xy + c4xx + c5yy + c6xxy + c7xyy +
            // c8xxx + c9yyy
            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    double z = c[0] + c[1] * x + c[2] * y + c[3] * x * y;
                    z += c[4] * x * x + c[5] * y * y + c[6] * x * x * y;
                    z += c[7] * x * y * y + c[8] * x * x * x + c[9] * y * y * y;
                    output.setf(x, y, (float) z);
                }
            }
            IJ.showProgress(slice, 3 * sliceEnd);

            // Add this slice to the new currentImage.
            outputStack.addSlice("slice", output);
        }

        // Create a new ImagePlus object with this stack.
        ImagePlus bg = new ImagePlus(image.getTitle()
                                     + " - Cubic Polynomial Background", outputStack);

        return bg;
    }

    /**
     * Gets matrix and vector for solving cubic polynomial surface fit.
     *
     * @param xPts
     *            Array of x values.
     * @param yPts
     *            Array of y values.
     * @param vals
     *            Array of intensity values.
     * @param m
     *            Matrix in system.
     * @param b
     *            Vector in system.
     */
    private void getCubicMatrixVector(double xPts[], double yPts[],
                                      double vals[], double m[][], double b[]) {
        int n = xPts.length;
        for (int i = 0; i < n; i++) {
            double x = xPts[i];
            double y = yPts[i];
            double z = vals[i];
            m[i][0] = 1.0;
            m[i][1] = x;
            m[i][2] = y;
            m[i][3] = x * y;
            m[i][4] = x * x;
            m[i][5] = y * y;
            m[i][6] = x * x * y;
            m[i][7] = x * y * y;
            m[i][8] = x * x * x;
            m[i][9] = y * y * y;
            b[i] = z;
        }
    }

    /**
     * Gets pixels.
     *
     * @param input
     *            Short processor (source of pixel data).
     * @param x
     *            Storage for x coordinates.
     * @param y
     *            Storage for y coordinates.
     * @param z
     *            Storage for z intensity values.
     */
    private void getPixels(ShortProcessor input, double x[], double y[],
                           double z[]) {
        RoiManager rm = RoiManager.getInstance();
        Roi[] rois = rm.getRoisAsArray();
        int numPixels = 0;
        for (Roi region : rois) {
            Rectangle rect = region.getBounds();
            for (int j = rect.y; j < rect.y + rect.height; j++) {
                for (int i = rect.x; i < rect.x + rect.width; i++) {
                    if (region.contains(i, j) || region instanceof PointRoi) {
                        x[numPixels] = i;
                        y[numPixels] = j;
                        z[numPixels] = input.getPixelValue(i, j);
                        numPixels++;
                    }
                }
            }
        }
    }

    private void getPixels(FloatProcessor input, double x[], double y[],
                           double z[]) {
        RoiManager rm = RoiManager.getInstance();
        Roi[] rois = rm.getRoisAsArray();
        int numPixels = 0;
        for (Roi region : rois) {
            Rectangle rect = region.getBounds();
            for (int j = rect.y; j < rect.y + rect.height; j++) {
                for (int i = rect.x; i < rect.x + rect.width; i++) {
                    if (region.contains(i, j) || region instanceof PointRoi) {
                        x[numPixels] = i;
                        y[numPixels] = j;
                        z[numPixels] = input.getPixelValue(i, j);
                        numPixels++;
                    }
                }
            }
        }
    }


    /**
     * Gets the number of pixels in the selected regions.
     *
     * @return
     */
    private int getNumberOfSamples() {
        RoiManager rm = RoiManager.getInstance();
        Roi[] rois = rm.getRoisAsArray();
        int numPixels = 0;
        for (Roi region : rois) {
            Rectangle rect = region.getBounds();
            for (int j = rect.y; j < rect.y + rect.height; j++) {
                for (int i = rect.x; i < rect.x + rect.width; i++) {
                    if (region.contains(i, j) || region instanceof PointRoi) {
                        numPixels++;
                    }
                }
            }
        }
        return numPixels;
    }

    /**
     * Gets additive factor to ensure corrected currentImage pixels are greater than
     * zero.
     *
     * @param currentImage
     *            Original currentImage.
     * @param bgImage
     *            Estimated background currentImage.
     * @param processStack
     *            Process the entire stack?
     * @return
     */
    private int getCorrectionOffset(ImagePlus image, ImagePlus bgImage) {
        ImageStack imageStack = image.getStack();
        ImageStack bgStack = bgImage.getStack();

        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        int offset = Integer.MAX_VALUE;

        int sliceBegin = processStack ? 1 : bgImage.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : bgImage
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            ShortProcessor imageProc = (ShortProcessor) imageStack
                                       .getProcessor(slice);
            ShortProcessor bgProc = (ShortProcessor) bgStack
                                    .getProcessor(slice);

            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    int val = imageProc.get(x, y) - bgProc.get(x, y);
                    if (val < offset) {
                        offset = val;
                    }
                }
            }
            IJ.showProgress(slice + sliceEnd, 3 * sliceEnd);
        }

        return -offset;
    }

    /**
     * Corrects an currentImage given a background estimate.
     *
     * @param currentImage
     *            Input currentImage.
     * @param bgImage
     *            Background currentImage.
     * @param offset
     *            Corrective offset to keep values above zero.
     * @return
     */

    // for short images/stacks

    private ImagePlus getCorrectedImage(ImagePlus image, ImagePlus bgImage,
                                        int offset) {
        ImageStack imageStack = image.getStack();
        ImageStack bgStack = bgImage.getStack();
        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        ImageStack outputStack = new ImageStack(stackWidth, stackHeight);

        int sliceBegin = processStack ? 1 : bgImage.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : bgImage
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            ShortProcessor imageProc = (ShortProcessor) imageStack
                                       .getProcessor(slice);
            ShortProcessor bgProc = (ShortProcessor) bgStack
                                    .getProcessor(slice);
            ShortProcessor outputProc = new ShortProcessor(stackWidth,
                    stackHeight);

            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    int val = imageProc.get(x, y) - bgProc.get(x, y) + offset;
                    outputProc.putPixel(x, y, val);
                }
            }

            outputStack.addSlice("slice", outputProc);
            IJ.showProgress(slice + 2 * sliceEnd, 3 * sliceEnd);
        }

        ImagePlus output = new ImagePlus(image.getTitle() + " - Corrected",
                                         outputStack);

        return output;
    }

    // for float images/stacks

    private ImagePlus getCorrectedImage(ImagePlus image, ImagePlus bgImage) {
        ImageStack imageStack = image.getStack();
        ImageStack bgStack = bgImage.getStack();
        int stackWidth = image.getWidth();
        int stackHeight = image.getHeight();
        ImageStack outputStack = new ImageStack(stackWidth, stackHeight);

        int sliceBegin = processStack ? 1 : bgImage.getCurrentSlice();
        int sliceEnd = processStack ? image.getNSlices() : bgImage
                       .getCurrentSlice();
        for (int slice = sliceBegin; slice <= sliceEnd; slice++) {
            FloatProcessor imageProc = (FloatProcessor) imageStack
                                       .getProcessor(slice);
            FloatProcessor bgProc = (FloatProcessor) bgStack
                                    .getProcessor(slice);
            FloatProcessor outputProc = new FloatProcessor(stackWidth,
                    stackHeight);

            for (int y = 0; y < stackHeight; y++) {
                for (int x = 0; x < stackWidth; x++) {
                    float val = imageProc.getf(x, y) - bgProc.getf(x, y);
                    outputProc.setf(x, y, val);
                }
            }

            outputStack.addSlice("slice", outputProc);
            IJ.showProgress(slice + 2 * sliceEnd, 3 * sliceEnd);
        }

        ImagePlus output = new ImagePlus(image.getTitle() + " - Corrected",
                                         outputStack);

        return output;
    }

    /**
     * Gets preferences for this plugin.
     */
    private void getPreferences() {
        surface = Prefs.get(SURFACE_TYPE_PREF, surface);
        processStack = Prefs.get(PROCESS_STACK_PREF, processStack);
        showError = Prefs.get(SHOW_ERROR_PREF, showError);
    }

    /**
     * Saves the preferences for this plugin.
     */
    private void savePreferences() {
        Prefs.set(SURFACE_TYPE_PREF, surface);
        Prefs.set(PROCESS_STACK_PREF, processStack);
        Prefs.set(SHOW_ERROR_PREF, showError);
    }
}