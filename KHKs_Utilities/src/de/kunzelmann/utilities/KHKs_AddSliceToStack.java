/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

import ij.*;
import ij.gui.GenericDialog;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.PlotWindow;
import ij.gui.Toolbar;
import ij.process.*;
import ij.plugin.*;

/**
 * This plugin implements the Image/Adjust/Canvas Size command.
 * It changes the canvas size of an image or stack without resizing the image.
 * The border is filled with the current background color.
 *
 * Extended to support adding empty slices before or after the existing stack.
 *
 * @author Jeffrey Kuhn (jkuhn at ccwf.cc.utexas.edu)
 */
public class KHKs_AddSliceToStack implements PlugIn {

    boolean zeroFill = Prefs.get("resizer.zero", false);
    int beforeFirstSlice = 0;
    int afterLastSlice = 0;

    public void run(String arg) {
        int wOld, hOld, wNew, hNew, lastSlice;

        boolean fIsStack = false;

        ImagePlus imp = IJ.getImage();
        wOld = imp.getWidth();
        hOld = imp.getHeight();

        ImageStack stackOld = imp.getStack();
        if ((stackOld != null) && (stackOld.getSize() > 1)) {
            fIsStack = true;
            lastSlice = imp.getStackSize();
        }

        String[] sPositions = {
            "Top-Left", "Top-Center", "Top-Right",
            "Center-Left", "Center", "Center-Right",
            "Bottom-Left", "Bottom-Center", "Bottom-Right"
        };

        String strTitle = fIsStack ? "Resize Stack Canvas" : "Resize Image Canvas";
        GenericDialog gd = new GenericDialog(strTitle);
        gd.addNumericField("Width:", wOld, 0, 5, "pixels");
        gd.addNumericField("Height:", hOld, 0, 5, "pixels");
        gd.addChoice("Position:", sPositions, sPositions[4]);
        gd.addNumericField("Slices before current stack:", beforeFirstSlice, 0, 5, "pixels");
        gd.addNumericField("Slices_after current stack:", afterLastSlice, 0, 5, "pixels");
        gd.addCheckbox("Zero Fill", zeroFill);
        gd.showDialog();
        if (gd.wasCanceled()) {
            return;
        }

        wNew = (int) gd.getNextNumber();
        hNew = (int) gd.getNextNumber();
        int iPos = gd.getNextChoiceIndex();
        beforeFirstSlice = (int) gd.getNextNumber();
        afterLastSlice = (int) gd.getNextNumber();
        zeroFill = gd.getNextBoolean();
        Prefs.set("resizer.zero", zeroFill);

        int xOff, yOff;
        int xC = (wNew - wOld) / 2;  // Offset for centered
        int xR = (wNew - wOld);       // Offset for right
        int yC = (hNew - hOld) / 2;  // Offset for centered
        int yB = (hNew - hOld);       // Offset for bottom

        switch (iPos) {
            case 0:  // Top-Left
                xOff = 0;
                yOff = 0;
                break;
            case 1:  // Top-Center
                xOff = xC;
                yOff = 0;
                break;
            case 2:  // Top-Right
                xOff = xR;
                yOff = 0;
                break;
            case 3:  // Center-Left
                xOff = 0;
                yOff = yC;
                break;
            case 4:  // Center
                xOff = xC;
                yOff = yC;
                break;
            case 5:  // Center-Right
                xOff = xR;
                yOff = yC;
                break;
            case 6:  // Bottom-Left
                xOff = 0;
                yOff = yB;
                break;
            case 7:  // Bottom-Center
                xOff = xC;
                yOff = yB;
                break;
            case 8:  // Bottom-Right
                xOff = xR;
                yOff = yB;
                break;
            default:  // Center
                xOff = xC;
                yOff = yC;
                break;
        }

        if (fIsStack) {
            ImageStack stackNew = expandStack(stackOld, wNew, hNew, xOff, yOff);
            imp.setStack(null, stackNew);
        } else {
            if (!IJ.macroRunning()) {
                Undo.setup(Undo.COMPOUND_FILTER, imp);
            }
            ImageWindow win = imp.getWindow();
            if (win != null && (win instanceof PlotWindow)) {
                IJ.log("Resizing of Plot Windows currently not supported.");
            }
            ImageProcessor newIP = expandImage(imp.getProcessor(), wNew, hNew, xOff, yOff);
            imp.setProcessor(null, newIP);
            if (!IJ.macroRunning()) {
                Undo.setup(Undo.COMPOUND_FILTER_DONE, imp);
            }
        }
        Overlay overlay = imp.getOverlay();
        if (overlay != null) {
            overlay.translate(xOff, yOff);
        }
    }

    public ImageStack expandStack(ImageStack stackOld, int wNew, int hNew, int xOff, int yOff) {
        int nFrames = stackOld.getSize();
        ImageProcessor ipOld = stackOld.getProcessor(1);
        java.awt.Color colorBack = Toolbar.getBackgroundColor();

        ImageStack stackNew = new ImageStack(wNew, hNew, stackOld.getColorModel());
        ImageProcessor ipNew;

        // Add empty slices before the stack
        if (beforeFirstSlice > 0) {
            for (int i = 1; i <= beforeFirstSlice; i++) {
                IJ.showProgress((double) i / nFrames);
                ipNew = ipOld.createProcessor(wNew, hNew);
                if (zeroFill) {
                    ipNew.setValue(0.0);
                } else {
                    ipNew.setColor(colorBack);
                }
                ipNew.fill();
                stackNew.addSlice(ipNew);
            }
        }

        // Process existing stack frames
        for (int i = 1; i <= nFrames; i++) {
            IJ.showProgress((double) i / nFrames);
            ipNew = ipOld.createProcessor(wNew, hNew);
            if (zeroFill) {
                ipNew.setValue(0.0);
            } else {
                ipNew.setColor(colorBack);
            }
            ipNew.fill();
            ipNew.insert(stackOld.getProcessor(i), xOff, yOff);
            stackNew.addSlice(stackOld.getSliceLabel(i), ipNew);
        }

        // Add empty slices after the stack
        if (afterLastSlice > 0) {
            for (int i = 1; i <= afterLastSlice; i++) {
                IJ.showProgress((double) i / nFrames);
                ipNew = ipOld.createProcessor(wNew, hNew);
                if (zeroFill) {
                    ipNew.setValue(0.0);
                } else {
                    ipNew.setColor(colorBack);
                }
                ipNew.fill();
                stackNew.addSlice(ipNew);
            }
        }

        return stackNew;
    }

    public ImageProcessor expandImage(ImageProcessor ipOld, int wNew, int hNew, int xOff, int yOff) {
        ImageProcessor ipNew = ipOld.createProcessor(wNew, hNew);
        if (zeroFill) {
            ipNew.setValue(0.0);
        } else {
            ipNew.setColor(Toolbar.getBackgroundColor());
        }
        ipNew.fill();
        ipNew.insert(ipOld, xOff, yOff);
        return ipNew;
    }
}
