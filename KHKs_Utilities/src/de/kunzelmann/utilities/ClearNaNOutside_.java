/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

// This plugin is derived from ij/plugins/filter/Filler.java
// This code is similar to FillNaN_.java
// The difference is in the method call in the run() method

import ij.*;
import ij.gui.*;
import ij.plugin.filter.*;
import ij.process.*;
import ij.measure.*;
import java.awt.*;

/**
 * This plugin implements ImageJ's Fill, Clear, Clear Outside and Draw commands.
 * NaN fill and clearNanOutside functionality added.
 */
public class ClearNaNOutside_ implements PlugInFilter, Measurements {

    String arg;
    Roi roi;
    ImagePlus imp;
    int sliceCount;
    ImageProcessor mask;
    int baseCapabilities = DOES_ALL + ROI_REQUIRED;

    public int setup(String arg, ImagePlus imp) {
        this.imp = imp;

        if (imp != null) {
            roi = imp.getRoi();
        }

        // The SUPPORTS_MASKING flag is essential
        // Without it, only a bounding rectangle around the ROI would be filled
        return IJ.setupDialog(imp, baseCapabilities + SUPPORTS_MASKING);
    }

    public void run(ImageProcessor ip) {
        clearNanOutside(ip);
    }

    boolean isLineSelection() {
        return roi != null && roi.isLine();
    }

    boolean isStraightLine() {
        return roi != null && roi.getType() == Roi.LINE;
    }

    /**
     * Fills the selected region with NaN values.
     */
    public void nanfill(ImageProcessor ip) {
        ip.setValue(Float.NaN);
        if (isLineSelection()) {
            if (isStraightLine() && Line.getWidth() > 1) {
                ip.fillPolygon(roi.getPolygon());
            } else {
                roi.drawPixels(ip);
            }
        } else {
            ip.fill();
        }
    }

    /**
     * Fills the area outside the selected region with NaN values.
     */
    public synchronized void clearNanOutside(ImageProcessor ip) {
        if (isLineSelection()) {
            IJ.error("\"Clear Outside\" does not work with line selections.");
            return;
        }
        sliceCount++;
        Rectangle r = ip.getRoi();
        if (mask == null) {
            makeMask(ip, r);
        }
        ip.setValue(Float.NaN);
        int stackSize = imp.getStackSize();
        if (stackSize > 1) {
            ip.snapshot();
        }
        ip.fill();
        ip.reset(mask);
        int width = ip.getWidth();
        int height = ip.getHeight();
        ip.setRoi(0, 0, r.x, height);
        ip.fill();
        ip.setRoi(r.x, 0, r.width, r.y);
        ip.fill();
        ip.setRoi(r.x, r.y + r.height, r.width, height - (r.y + r.height));
        ip.fill();
        ip.setRoi(r.x + r.width, 0, width - (r.x + r.width), height);
        ip.fill();
        ip.setRoi(r);
        if (sliceCount == stackSize) {
            ip.setColor(Toolbar.getForegroundColor());
            Roi roi = imp.getRoi();
            imp.killRoi();
            imp.updateAndDraw();
            imp.setRoi(roi);
        }
    }

    /**
     * Creates an inverted mask for the current ROI.
     */
    public void makeMask(ImageProcessor ip, Rectangle r) {
        mask = ip.getMask();
        if (mask == null) {
            mask = new ByteProcessor(r.width, r.height);
            mask.invert();
        } else {
            // Duplicate mask (needed because getMask caches masks)
            mask = mask.duplicate();
        }
        mask.invert();
    }
}
