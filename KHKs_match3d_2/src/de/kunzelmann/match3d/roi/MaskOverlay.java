/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.process.ByteProcessor;

import java.awt.Color;
import java.awt.Rectangle;

/**
 * Creates transparent overlays to visualize the ROI mask.
 *
 * Uses ImageJ's Overlay system to show unselected regions with
 * semi-transparent coloring, without obscuring the underlying image.
 */
public class MaskOverlay {

    /** Default overlay color (red) */
    public static final Color DEFAULT_COLOR = new Color(255, 0, 0);

    /** Default opacity (0-255), 77 = ~30% */
    public static final int DEFAULT_OPACITY = 77;

    /**
     * Shows the mask as a transparent overlay on the image.
     * Unselected pixels are tinted with a semi-transparent color.
     *
     * @param imp Image with mask
     */
    public static void show(ImagePlus imp) {
        show(imp, DEFAULT_COLOR, DEFAULT_OPACITY);
    }

    /**
     * Shows the mask as a transparent overlay with custom color and opacity.
     *
     * @param imp Image with mask
     * @param color Overlay color
     * @param opacity Opacity (0=transparent, 255=opaque)
     */
    public static void show(ImagePlus imp, Color color, int opacity) {
        if (!MaskStore.hasMask(imp)) {
            return;
        }

        byte[] mask = MaskStore.getMask(imp);
        int width = imp.getWidth();
        int height = imp.getHeight();

        // Create a binary image from unselected pixels
        ByteProcessor unselectedMask = new ByteProcessor(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                if (mask[index] == MaskStore.UNSELECTED) {
                    unselectedMask.set(x, y, 255);
                }
            }
        }

        // Create ROI from the unselected regions
        unselectedMask.setThreshold(128, 255, ByteProcessor.NO_LUT_UPDATE);
        Roi unselectedRoi = new ij.plugin.filter.ThresholdToSelection().convert(unselectedMask);

        if (unselectedRoi == null) {
            // No unselected pixels, remove overlay
            imp.setOverlay(null);
            return;
        }

        // Create overlay with semi-transparent fill
        Overlay overlay = new Overlay();
        Color fillColor = new Color(color.getRed(), color.getGreen(), color.getBlue(), opacity);

        unselectedRoi.setFillColor(fillColor);
        unselectedRoi.setStrokeColor(null); // No outline
        overlay.add(unselectedRoi);

        imp.setOverlay(overlay);
        imp.updateAndDraw();
    }

    /**
     * Shows the mask boundary as an outline overlay (no fill).
     * Useful for seeing the exact mask boundary without obscuring data.
     *
     * @param imp Image with mask
     * @param color Outline color
     * @param lineWidth Line width in pixels
     */
    public static void showOutline(ImagePlus imp, Color color, float lineWidth) {
        if (!MaskStore.hasMask(imp)) {
            return;
        }

        byte[] mask = MaskStore.getMask(imp);
        int width = imp.getWidth();
        int height = imp.getHeight();

        // Create a binary image from selected pixels
        ByteProcessor selectedMask = new ByteProcessor(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                if (mask[index] == MaskStore.SELECTED) {
                    selectedMask.set(x, y, 255);
                }
            }
        }

        // Create ROI from the selected regions
        selectedMask.setThreshold(128, 255, ByteProcessor.NO_LUT_UPDATE);
        Roi selectedRoi = new ij.plugin.filter.ThresholdToSelection().convert(selectedMask);

        if (selectedRoi == null) {
            imp.setOverlay(null);
            return;
        }

        // Create overlay with outline only
        Overlay overlay = new Overlay();
        selectedRoi.setStrokeColor(color);
        selectedRoi.setStrokeWidth(lineWidth);
        selectedRoi.setFillColor(null); // No fill
        overlay.add(selectedRoi);

        imp.setOverlay(overlay);
        imp.updateAndDraw();
    }

    /**
     * Removes the mask overlay from the image.
     *
     * @param imp Image with overlay
     */
    public static void hide(ImagePlus imp) {
        if (imp != null) {
            imp.setOverlay(null);
            imp.updateAndDraw();
        }
    }

    /**
     * Toggles overlay visibility.
     *
     * @param imp Image
     * @return true if overlay is now visible, false if hidden
     */
    public static boolean toggle(ImagePlus imp) {
        if (imp.getOverlay() == null) {
            show(imp);
            return true;
        } else {
            hide(imp);
            return false;
        }
    }
}
