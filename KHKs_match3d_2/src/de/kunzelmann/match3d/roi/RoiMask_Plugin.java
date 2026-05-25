package de.kunzelmann.match3d.roi;

import ij.IJ;
import ij.ImagePlus;
import ij.WindowManager;
import ij.gui.PolygonRoi;
import ij.gui.Roi;
import ij.plugin.PlugIn;

/**
 * Main plugin entry point for ROI Mask operations.
 *
 * Usage: Install via plugins.config with different arg values for each command.
 * Example: Plugins>Match3D>ROI Mask, "Select All", RoiMask_Plugin("selectAll")
 */
public class RoiMask_Plugin implements PlugIn {

    @Override
    public void run(String arg) {
        ImagePlus imp = WindowManager.getCurrentImage();

        if (imp == null) {
            IJ.noImage();
            return;
        }

        // Ensure image has mask slice
        if (!MaskStack.hasMaskSlice(imp)) {
            if (arg.equals("createMask")) {
                MaskStack.ensureMaskSlice(imp);
                IJ.showStatus("Mask slice added");
                imp.updateAndDraw();
                return;
            } else {
                IJ.error("ROI Mask", "Image does not have a mask slice.\n" +
                        "Use 'Create Mask' first.");
                return;
            }
        }

        // Process commands
        switch (arg) {
            case "createMask":
                // Already has mask, do nothing
                IJ.showStatus("Image already has mask slice");
                break;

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

            case "showAll":
                MaskRenderer.showRendered(imp, MaskRenderer.DisplayMode.SHOW_ALL);
                break;

            case "showRoiOnly":
                MaskRenderer.showRendered(imp, MaskRenderer.DisplayMode.ROI_ONLY);
                break;

            case "showRendered":
                showRenderedDialog(imp);
                break;

            case "info":
                showInfo(imp);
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

    private void showRenderedDialog(ImagePlus imp) {
        MaskRenderer.DisplayMode mode = MaskDialogs.showDisplayModeDialog();
        if (mode == null) return;

        MaskRenderer.showRendered(imp, mode);
    }

    private void showInfo(ImagePlus imp) {
        int total = MaskStack.getTotalPixelCount(imp);
        int selected = MaskStack.getSelectedCount(imp);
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
        int selected = MaskStack.getSelectedCount(imp);
        int total = MaskStack.getTotalPixelCount(imp);
        IJ.showStatus(String.format("%s - %d/%d pixels selected (%.1f%%)",
                action, selected, total, 100.0 * selected / total));
    }

    private void showHelp() {
        String help = "ROI Mask Plugin Commands:\n\n" +
                "createMask - Add mask slice to image\n" +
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
                "showAll - Show with red tint overlay\n" +
                "showRoiOnly - Show ROI only (black bg)\n" +
                "info - Show mask statistics";

        IJ.showMessage("ROI Mask Help", help);
    }
}
