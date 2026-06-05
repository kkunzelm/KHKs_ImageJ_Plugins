/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

import ij.*;
import ij.process.*;
import ij.plugin.*;
import ij.plugin.filter.Analyzer;
import ij.measure.*;
import ij.gui.*;
import java.awt.*;

/**
 * Counts thresholded voxels in a stack and displays the count, average count
 * per slice, and the volume fraction.
 *
 * History:
 * - 2002/01/11: First version
 * - 2002/01/28: Works with binary stacks
 * - 2002/08/19: Volume fraction based on ROI
 * - 2006/05/11: Measures volume in real-world units (e.g., mm^3)
 *
 * This plugin counts the thresholded voxels in a stack and displays the count,
 * the average count per slice, and the volume fraction (ratio of thresholded
 * voxels to all voxels). If there is an ROI, the voxel counts and volume fraction
 * are based on the substack defined by that ROI.
 *
 * Before running, threshold the stack using Image/Adjust/Threshold.
 * With binary stacks, black voxels are assumed to be thresholded.
 *
 * The following summary information is provided:
 * - Thresholded voxels: count of thresholded voxels inside ROI
 * - Average voxels per slice: average number of thresholded voxels per slice
 * - Total ROI voxels: count of all voxels within ROI
 * - Volume fraction: 100*(Thresholded voxels)/(Total ROI voxels)
 * - Voxels in stack: number of voxels in stack (same as Total ROI voxels if no ROI)
 *
 * Additional information is provided if the stack is spatially calibrated:
 * - Voxel size: width, height, and depth of a single voxel
 * - Thresholded volume: thresholded voxels * voxel size
 * - Average volume per slice: average voxels per slice * voxel size
 * - Total ROI volume: total ROI voxels * voxel size
 * - Volume of stack: voxels in stack * voxel size
 *
 * Note: The Analyze > Histogram command also counts thresholded voxels when
 * "Limit to Threshold" is checked in Analyze > Set Measurements.
 */
public class Voxel_Counter implements PlugIn {

    public void run(String arg) {
        ImagePlus imp = WindowManager.getCurrentImage();
        if (imp == null) {
            IJ.noImage();
            return;
        }
        if (!(imp.getProcessor() instanceof ByteProcessor)) {
            IJ.showMessage("Voxel Counter", "8-bit image or stack required.");
            return;
        }
        if (imp.getProcessor().getMinThreshold() == ImageProcessor.NO_THRESHOLD && !binaryImage(imp)) {
            IJ.showMessage("Voxel Counter", "Thresolded or binary stack required.");
            return;
        }
        Calibration cal = imp.getCalibration();
        double pw = cal.pixelWidth;
        double ph = cal.pixelHeight;
        double pd = cal.pixelDepth;
        cal.pixelWidth = 1.0;
        cal.pixelHeight = 1.0;

        int nslices = imp.getStackSize();
        Roi roi = imp.getRoi();
        int roiCount = 0;
        ResultsTable rt;
        int volumeCount = imp.getWidth() * imp.getHeight() * nslices;
        if (roi == null)
            roiCount = volumeCount;
        else if (roi.getType() == Roi.RECTANGLE) {
            Rectangle r = roi.getBounds();
            roiCount = r.width * r.height * nslices;
        } else {
            IJ.run("Clear Results");
            IJ.run("Set Measurements...", "area decimal=2");
            for (int i = 1; i <= nslices; i++) {
                imp.setSlice(i);
                IJ.run("Measure");
            }
            rt = Analyzer.getResultsTable();
            roiCount = 0;
            for (int i = 0; i < rt.getCounter(); i++)
                roiCount += rt.getValue("Area", i);
        }

        IJ.run("Clear Results");
        IJ.run("Set Measurements...", "area limit decimal=2");
        for (int i = 1; i <= nslices; i++) {
            imp.setSlice(i);
            IJ.run("Measure");
        }
        cal.pixelWidth = pw;
        cal.pixelHeight = ph;
        rt = Analyzer.getResultsTable();
        double sum = 0;
        for (int i = 0; i < rt.getCounter(); i++)
            sum += rt.getValue("Area", i);
        IJ.log("");
        IJ.log("Thresholded voxels: " + (int) sum);
        IJ.log("Average voxels per slice:  " + IJ.d2s(sum / nslices, 2));
        IJ.log("Total ROI Voxels: " + roiCount);
        IJ.log("Volume fraction:  " + IJ.d2s((sum * 100) / roiCount, 2) + "%");
        IJ.log("Voxels in stack: " + volumeCount);
        if (cal.scaled()) {
            int digits = Analyzer.getPrecision();
            String units = cal.getUnits();
            double scale = pw * ph * pd;
            IJ.log("");
            IJ.log("Voxel size: " + IJ.d2s(cal.pixelWidth, digits) + "x" + IJ.d2s(cal.pixelHeight, digits) + "x" + IJ.d2s(cal.pixelDepth, digits) + " " + units);
            IJ.log("Thresholded volume: " + IJ.d2s(sum * scale, digits) + " " + units + "^3");
            IJ.log("Average volume per slice:  " + IJ.d2s(sum * scale / nslices, digits) + " " + cal.getUnits() + "^3");
            IJ.log("Total ROI volume: " + IJ.d2s(roiCount * scale, digits) + " " + units + "^3");
            IJ.log("Volume of stack: " + IJ.d2s(volumeCount * scale, digits) + " " + units + "^3");
        }
    }

    boolean binaryImage(ImagePlus imp) {
        ImageStatistics stats = imp.getStatistics();
        boolean isBinary = stats.histogram[0] + stats.histogram[255] == stats.pixelCount;
        if (isBinary) {
            boolean invertedLut = imp.isInvertedLut();
            ImageProcessor ip = imp.getProcessor();
            if (invertedLut)
                ip.setThreshold(255, 255, ImageProcessor.RED_LUT);
            else
                ip.setThreshold(0, 0, ImageProcessor.RED_LUT);
        }
        return isBinary;
    }
}
