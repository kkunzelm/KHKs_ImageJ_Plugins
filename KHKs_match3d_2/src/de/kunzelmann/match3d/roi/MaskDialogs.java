package de.kunzelmann.match3d.roi;

import ij.IJ;
import ij.ImagePlus;
import ij.gui.GenericDialog;

/**
 * Dialog helpers for ROI mask operations.
 * Each method shows a dialog and returns user input, or null if cancelled.
 */
public class MaskDialogs {

    /**
     * Shows dialog for ellipse parameters.
     *
     * @param imp Image for default values (center of image)
     * @return float[]{centerX, centerY, radiusX, radiusY} or null if cancelled
     */
    public static float[] showEllipseDialog(ImagePlus imp) {
        int width = imp.getWidth();
        int height = imp.getHeight();

        GenericDialog gd = new GenericDialog("Ellipse Selection");
        gd.addNumericField("Center X:", width / 2.0, 1);
        gd.addNumericField("Center Y:", height / 2.0, 1);
        gd.addNumericField("Radius X:", width / 4.0, 1);
        gd.addNumericField("Radius Y:", height / 4.0, 1);
        gd.addCheckbox("Select (uncheck to unselect)", true);

        gd.showDialog();
        if (gd.wasCanceled()) return null;

        float cx = (float) gd.getNextNumber();
        float cy = (float) gd.getNextNumber();
        float rx = (float) gd.getNextNumber();
        float ry = (float) gd.getNextNumber();
        boolean select = gd.getNextBoolean();

        return new float[]{cx, cy, rx, ry, select ? 1 : 0};
    }

    /**
     * Shows dialog for horizontal strip parameters.
     *
     * @param imp Image for default values
     * @return int[]{rowMin, rowMax, select(0/1)} or null if cancelled
     */
    public static int[] showHorizontalStripDialog(ImagePlus imp) {
        int height = imp.getHeight();

        GenericDialog gd = new GenericDialog("Horizontal Strip Selection");
        gd.addNumericField("Row Min (Y):", 0, 0);
        gd.addNumericField("Row Max (Y):", height - 1, 0);
        gd.addCheckbox("Select (uncheck to unselect)", true);

        gd.showDialog();
        if (gd.wasCanceled()) return null;

        int rowMin = (int) gd.getNextNumber();
        int rowMax = (int) gd.getNextNumber();
        boolean select = gd.getNextBoolean();

        return new int[]{rowMin, rowMax, select ? 1 : 0};
    }

    /**
     * Shows dialog for vertical strip parameters.
     *
     * @param imp Image for default values
     * @return int[]{colMin, colMax, select(0/1)} or null if cancelled
     */
    public static int[] showVerticalStripDialog(ImagePlus imp) {
        int width = imp.getWidth();

        GenericDialog gd = new GenericDialog("Vertical Strip Selection");
        gd.addNumericField("Column Min (X):", 0, 0);
        gd.addNumericField("Column Max (X):", width - 1, 0);
        gd.addCheckbox("Select (uncheck to unselect)", true);

        gd.showDialog();
        if (gd.wasCanceled()) return null;

        int colMin = (int) gd.getNextNumber();
        int colMax = (int) gd.getNextNumber();
        boolean select = gd.getNextBoolean();

        return new int[]{colMin, colMax, select ? 1 : 0};
    }

    /**
     * Shows dialog for Z-range clipping.
     *
     * @param imp Image with mask stack
     * @return float[]{zMin, zMax} or null if cancelled
     */
    public static float[] showZRangeDialog(ImagePlus imp) {
        float[] currentRange = ZClipping.getSelectedZRange(imp);
        float defaultMin = Float.isNaN(currentRange[0]) ? 0 : currentRange[0];
        float defaultMax = Float.isNaN(currentRange[1]) ? 100 : currentRange[1];

        GenericDialog gd = new GenericDialog("Clip to Z Range");
        gd.addMessage("Pixels outside this range will be unselected.");
        gd.addNumericField("Z Min:", defaultMin, 3);
        gd.addNumericField("Z Max:", defaultMax, 3);

        gd.showDialog();
        if (gd.wasCanceled()) return null;

        float zMin = (float) gd.getNextNumber();
        float zMax = (float) gd.getNextNumber();

        return new float[]{zMin, zMax};
    }

    /**
     * Shows dialog for gradient clipping.
     *
     * @param imp Image with calibration for pixel size
     * @return float[]{maxAngleDegrees, pixelSize} or null if cancelled
     */
    public static float[] showGradientDialog(ImagePlus imp) {
        // Get pixel size from calibration
        double pixelSize = imp.getCalibration().pixelWidth;
        if (pixelSize <= 0) pixelSize = 1.0;

        GenericDialog gd = new GenericDialog("Clip to Gradient");
        gd.addMessage("Pixels with slope exceeding the angle will be unselected.");
        gd.addNumericField("Max Angle (degrees):", 45, 1);
        gd.addNumericField("Pixel Size:", pixelSize, 4);

        gd.showDialog();
        if (gd.wasCanceled()) return null;

        float angle = (float) gd.getNextNumber();
        float size = (float) gd.getNextNumber();

        // Validate angle
        if (angle <= 0 || angle >= 90) {
            IJ.error("Angle must be between 0 and 90 degrees (exclusive)");
            return null;
        }

        return new float[]{angle, size};
    }

    /**
     * Shows dialog to choose display mode.
     *
     * @return DisplayMode or null if cancelled
     */
    public static MaskRenderer.DisplayMode showDisplayModeDialog() {
        GenericDialog gd = new GenericDialog("Display Mode");
        String[] modes = {"Show All (red tint)", "ROI Only (black background)"};
        gd.addChoice("Mode:", modes, modes[0]);

        gd.showDialog();
        if (gd.wasCanceled()) return null;

        int choice = gd.getNextChoiceIndex();
        return choice == 0 ? MaskRenderer.DisplayMode.SHOW_ALL : MaskRenderer.DisplayMode.ROI_ONLY;
    }

    /**
     * Shows confirmation dialog for destructive operations.
     *
     * @param message Warning message to display
     * @return true if user confirms, false otherwise
     */
    public static boolean showConfirmDialog(String message) {
        GenericDialog gd = new GenericDialog("Confirm");
        gd.addMessage(message);
        gd.showDialog();
        return !gd.wasCanceled();
    }
}
