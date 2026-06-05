/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.roi;

import ij.IJ;
import ij.ImagePlus;
import ij.WindowManager;
import ij.gui.Roi;
import ij.plugin.PlugIn;

/**
 * Main plugin entry point for ROI Mask operations.
 *
 * The mask is stored in memory (not as an image slice) to avoid
 * display scaling conflicts with Z-data and greyanimate images.
 */
public class RoiMask_Plugin implements PlugIn {

    @Override
    public void run(String arg) {
        ImagePlus imp = WindowManager.getCurrentImage();

        if (imp == null) {
            IJ.noImage();
            return;
        }

        // Handle mask creation separately
        if (arg.equals("createMask")) {
            if (MaskStore.hasMask(imp)) {
                IJ.showStatus("Image already has a mask");
            } else {
                MaskStore.create(imp);
                MaskOverlay.show(imp);  // Show overlay immediately
                IJ.showStatus("Mask created - all pixels selected");
            }
            return;
        }

        // All other commands require an existing mask
        if (!MaskStore.hasMask(imp)) {
            IJ.error("ROI Mask", "Image does not have a mask.\n" +
                    "Use 'Initialize Mask' first.");
            return;
        }

        // Process commands
        switch (arg) {
            case "selectAll":
                MaskOperations.selectAll(imp);
                showStatus(imp, "All pixels selected");
                break;

            case "unselectAll":
                MaskOperations.unselectAll(imp);
                showStatus(imp, "All pixels unselected");
                break;

            case "invert":
                MaskOperations.invert(imp);
                showStatus(imp, "Selection inverted");
                break;

            case "applyRoi":
                applyCurrentRoi(imp, true);
                break;

            case "unapplyRoi":
                applyCurrentRoi(imp, false);
                break;

            case "ellipse":
                applyEllipse(imp);
                break;

            case "hstrip":
                applyHorizontalStrip(imp);
                break;

            case "vstrip":
                applyVerticalStrip(imp);
                break;

            case "clipZRange":
                clipToZRange(imp);
                break;

            case "clipGradient":
                clipToGradient(imp);
                break;

            case "clipNaN":
                ZClipping.clipNaN(imp);
                showStatus(imp, "NaN pixels unselected");
                break;

            case "showOverlay":
                MaskOverlay.show(imp);
                showStatus(imp, "Overlay shown");
                break;

            case "showOutline":
                MaskOverlay.showOutline(imp, java.awt.Color.RED, 1.5f);
                showStatus(imp, "Outline shown");
                break;

            case "hideOverlay":
                MaskOverlay.hide(imp);
                showStatus(imp, "Overlay hidden");
                break;

            case "toggleOverlay":
                boolean visible = MaskOverlay.toggle(imp);
                showStatus(imp, visible ? "Overlay shown" : "Overlay hidden");
                break;

            case "info":
                showInfo(imp);
                break;

            case "removeMask":
                MaskStore.remove(imp);
                MaskOverlay.hide(imp);
                IJ.showStatus("Mask removed");
                break;

            default:
                showHelp();
                break;
        }
    }

    private void applyCurrentRoi(ImagePlus imp, boolean select) {
        Roi roi = imp.getRoi();
        if (roi == null) {
            IJ.error("ROI Mask", "No ROI selected.\nDraw a ROI first.");
            return;
        }
        MaskOperations.applyRoi(imp, roi, select);
        showStatus(imp, select ? "ROI selected" : "ROI unselected");
    }

    private void applyEllipse(ImagePlus imp) {
        float[] params = MaskDialogs.showEllipseDialog(imp);
        if (params == null) return;

        boolean select = params[4] > 0;
        MaskOperations.applyEllipse(imp, params[0], params[1], params[2], params[3], select);
        showStatus(imp, select ? "Ellipse selected" : "Ellipse unselected");
    }

    private void applyHorizontalStrip(ImagePlus imp) {
        int[] params = MaskDialogs.showHorizontalStripDialog(imp);
        if (params == null) return;

        boolean select = params[2] > 0;
        MaskOperations.applyHorizontalStrip(imp, params[0], params[1], select);
        showStatus(imp, select ? "H-strip selected" : "H-strip unselected");
    }

    private void applyVerticalStrip(ImagePlus imp) {
        int[] params = MaskDialogs.showVerticalStripDialog(imp);
        if (params == null) return;

        boolean select = params[2] > 0;
        MaskOperations.applyVerticalStrip(imp, params[0], params[1], select);
        showStatus(imp, select ? "V-strip selected" : "V-strip unselected");
    }

    private void clipToZRange(ImagePlus imp) {
        float[] params = MaskDialogs.showZRangeDialog(imp);
        if (params == null) return;

        ZClipping.clipToZRange(imp, params[0], params[1]);
        showStatus(imp, "Clipped to Z range");
    }

    private void clipToGradient(ImagePlus imp) {
        float[] params = MaskDialogs.showGradientDialog(imp);
        if (params == null) return;

        ZClipping.clipToGradient(imp, params[0], params[1]);
        showStatus(imp, "Clipped to gradient");
    }

    private void showInfo(ImagePlus imp) {
        int total = MaskStore.getTotalCount(imp);
        int selected = MaskStore.getSelectedCount(imp);
        float[] zRange = ZClipping.getSelectedZRange(imp);

        String msg = String.format(
                "Mask Info:\n" +
                "Total pixels: %d\n" +
                "Selected: %d (%.1f%%)\n" +
                "Unselected: %d\n" +
                "Z range (selected): %.3f to %.3f",
                total, selected, 100.0 * selected / total,
                total - selected,
                zRange[0], zRange[1]);

        IJ.showMessage("ROI Mask Info", msg);
    }

    private void showStatus(ImagePlus imp, String action) {
        int selected = MaskStore.getSelectedCount(imp);
        int total = MaskStore.getTotalCount(imp);
        IJ.showStatus(String.format("%s - %d/%d pixels selected (%.1f%%)",
                action, selected, total, 100.0 * selected / total));
    }

    private void showHelp() {
        String help = "ROI Mask Plugin Commands:\n\n" +
                "createMask - Create mask (all selected)\n" +
                "selectAll - Select all pixels\n" +
                "unselectAll - Unselect all pixels\n" +
                "invert - Invert selection\n" +
                "applyRoi - Select pixels in current ROI\n" +
                "unapplyRoi - Unselect pixels in current ROI\n" +
                "ellipse - Select/unselect ellipse\n" +
                "hstrip - Select/unselect horizontal strip\n" +
                "vstrip - Select/unselect vertical strip\n" +
                "clipZRange - Unselect pixels outside Z range\n" +
                "clipGradient - Unselect steep pixels\n" +
                "clipNaN - Unselect NaN pixels\n" +
                "showOverlay - Show transparent overlay\n" +
                "showOutline - Show selection outline\n" +
                "hideOverlay - Hide overlay\n" +
                "toggleOverlay - Toggle overlay visibility\n" +
                "info - Show mask statistics\n" +
                "removeMask - Remove mask from image";

        IJ.showMessage("ROI Mask Help", help);
    }
}
