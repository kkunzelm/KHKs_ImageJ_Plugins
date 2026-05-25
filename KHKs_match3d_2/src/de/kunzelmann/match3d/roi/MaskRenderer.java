package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.process.ByteProcessor;
import ij.process.ColorProcessor;
import ij.process.FloatProcessor;

/**
 * Renders Z-data with mask visualization as RGB image.
 *
 * Two display modes:
 * - SHOW_ALL: Selected pixels normal, unselected with red tint
 * - ROI_ONLY: Selected pixels normal, unselected pixels black
 */
public class MaskRenderer {

    /**
     * Display mode for mask visualization.
     */
    public enum DisplayMode {
        /** Show all pixels, unselected with red tint overlay */
        SHOW_ALL,
        /** Show only selected pixels, others black */
        ROI_ONLY
    }

    /**
     * Renders Z-data with mask overlay as RGB image.
     *
     * @param imp Image with mask stack
     * @param mode Display mode (SHOW_ALL or ROI_ONLY)
     * @param minZ Minimum Z-value for colormap scaling
     * @param maxZ Maximum Z-value for colormap scaling
     * @return ColorProcessor with rendered image
     */
    public static ColorProcessor render(ImagePlus imp, DisplayMode mode,
                                         float minZ, float maxZ) {
        FloatProcessor zData = MaskStack.getZProcessor(imp);
        ByteProcessor mask = MaskStack.getMaskProcessor(imp);

        int width = zData.getWidth();
        int height = zData.getHeight();

        ColorProcessor result = new ColorProcessor(width, height);
        int[] pixels = (int[]) result.getPixels();

        float range = maxZ - minZ;
        if (range <= 0) range = 1; // Avoid division by zero

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                float z = zData.getf(x, y);
                boolean selected = mask.get(x, y) > 0;

                int rgb;

                if (Float.isNaN(z)) {
                    // NaN always black
                    rgb = 0xFF000000;
                } else if (selected) {
                    // Selected: normal grayscale colormap
                    rgb = zToGrayscale(z, minZ, range);
                } else {
                    // Unselected
                    if (mode == DisplayMode.ROI_ONLY) {
                        // Black
                        rgb = 0xFF000000;
                    } else {
                        // Red tint overlay
                        rgb = zToRedTint(z, minZ, range);
                    }
                }

                pixels[index] = rgb;
            }
        }

        return result;
    }

    /**
     * Renders with auto-detected Z range from selected pixels.
     *
     * @param imp Image with mask stack
     * @param mode Display mode
     * @return ColorProcessor with rendered image
     */
    public static ColorProcessor render(ImagePlus imp, DisplayMode mode) {
        float[] range = ZClipping.getSelectedZRange(imp);
        float minZ = range[0];
        float maxZ = range[1];

        // Fallback if no valid selected pixels
        if (Float.isNaN(minZ)) {
            FloatProcessor zData = MaskStack.getZProcessor(imp);
            minZ = (float) zData.getMin();
            maxZ = (float) zData.getMax();
        }

        return render(imp, mode, minZ, maxZ);
    }

    /**
     * Creates and displays a new window with the rendered mask visualization.
     *
     * @param imp Image with mask stack
     * @param mode Display mode
     * @return The created ImagePlus with RGB visualization
     */
    public static ImagePlus showRendered(ImagePlus imp, DisplayMode mode) {
        ColorProcessor cp = render(imp, mode);
        String title = imp.getTitle() + "_mask_" + mode.name().toLowerCase();
        ImagePlus result = new ImagePlus(title, cp);
        result.show();
        return result;
    }

    /**
     * Converts Z-value to grayscale RGB.
     */
    private static int zToGrayscale(float z, float minZ, float range) {
        // Normalize to 0-255
        int gray = (int) (255 * (z - minZ) / range);
        gray = Math.max(0, Math.min(255, gray));

        // Pack as RGB (with alpha)
        return 0xFF000000 | (gray << 16) | (gray << 8) | gray;
    }

    /**
     * Converts Z-value to red-tinted RGB.
     * Formula: R = min(255, gray * 0.7 + 77), G = gray * 0.7, B = gray * 0.7
     */
    private static int zToRedTint(float z, float minZ, float range) {
        // Normalize to 0-255
        int gray = (int) (255 * (z - minZ) / range);
        gray = Math.max(0, Math.min(255, gray));

        // Apply red tint
        int r = Math.min(255, (int) (gray * 0.7 + 77));
        int g = (int) (gray * 0.7);
        int b = (int) (gray * 0.7);

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * Creates a simple colormap visualization (grayscale).
     * Can be extended to support other colormaps.
     *
     * @param imp Image with mask stack (uses Z-data only, ignores mask)
     * @param minZ Minimum Z for scaling
     * @param maxZ Maximum Z for scaling
     * @return ColorProcessor with grayscale rendering
     */
    public static ColorProcessor renderZData(ImagePlus imp, float minZ, float maxZ) {
        FloatProcessor zData = MaskStack.getZProcessor(imp);

        int width = zData.getWidth();
        int height = zData.getHeight();

        ColorProcessor result = new ColorProcessor(width, height);
        int[] pixels = (int[]) result.getPixels();

        float range = maxZ - minZ;
        if (range <= 0) range = 1;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                float z = zData.getf(x, y);

                if (Float.isNaN(z)) {
                    pixels[index] = 0xFF000000; // Black for NaN
                } else {
                    pixels[index] = zToGrayscale(z, minZ, range);
                }
            }
        }

        return result;
    }
}
