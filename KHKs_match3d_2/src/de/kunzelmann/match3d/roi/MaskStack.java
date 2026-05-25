package de.kunzelmann.match3d.roi;

import ij.ImagePlus;
import ij.ImageStack;
import ij.process.ByteProcessor;
import ij.process.FloatProcessor;
import ij.process.ImageProcessor;

/**
 * Utility class for managing ROI mask stacks.
 *
 * A mask stack consists of:
 * - Slice 1: Z-data (32-bit float height map)
 * - Slice 2: Mask (8-bit, 0=excluded, 255=selected)
 *
 * This approach leverages ImageJ's built-in image operations for mask manipulation.
 */
public class MaskStack {

    /** Slice index for Z-data (1-based as per ImageJ convention) */
    public static final int Z_SLICE = 1;

    /** Slice index for mask (1-based as per ImageJ convention) */
    public static final int MASK_SLICE = 2;

    /** Value for selected pixels in mask */
    public static final int SELECTED = 255;

    /** Value for unselected pixels in mask */
    public static final int UNSELECTED = 0;

    /**
     * Creates a new 2-slice stack from a single Z-data image.
     * The mask slice is initialized with all pixels selected (255).
     *
     * @param zDataImage Single-slice 32-bit float image with Z-data
     * @return New ImagePlus with 2-slice stack (Z-data + mask)
     */
    public static ImagePlus createMaskStack(ImagePlus zDataImage) {
        if (zDataImage == null) {
            throw new IllegalArgumentException("zDataImage cannot be null");
        }

        ImageProcessor zProcessor = zDataImage.getProcessor();
        int width = zProcessor.getWidth();
        int height = zProcessor.getHeight();

        // Create new stack
        ImageStack stack = new ImageStack(width, height);

        // Add Z-data as slice 1 (duplicate to avoid modifying original)
        stack.addSlice("Z-data", zProcessor.duplicate());

        // Create mask slice with all pixels selected
        ByteProcessor maskProcessor = new ByteProcessor(width, height);
        maskProcessor.setValue(SELECTED);
        maskProcessor.fill();
        stack.addSlice("Mask", maskProcessor);

        // Create new ImagePlus with the stack
        ImagePlus result = new ImagePlus(zDataImage.getTitle() + "_masked", stack);

        // Copy calibration from original
        result.setCalibration(zDataImage.getCalibration().copy());

        // Set to show Z-data slice
        result.setSlice(Z_SLICE);

        return result;
    }

    /**
     * Ensures the image has a mask slice. If the image is a single slice,
     * converts it to a 2-slice stack with mask. If already a stack with
     * 2+ slices, assumes slice 2 is the mask.
     *
     * @param imp Image to ensure has mask slice
     */
    public static void ensureMaskSlice(ImagePlus imp) {
        if (imp == null) {
            throw new IllegalArgumentException("ImagePlus cannot be null");
        }

        int nSlices = imp.getStackSize();

        if (nSlices == 1) {
            // Convert single image to stack with mask
            ImageProcessor zProcessor = imp.getProcessor();
            int width = zProcessor.getWidth();
            int height = zProcessor.getHeight();

            ImageStack stack = new ImageStack(width, height);
            stack.addSlice("Z-data", zProcessor);

            // Create mask with all selected
            ByteProcessor maskProcessor = new ByteProcessor(width, height);
            maskProcessor.setValue(SELECTED);
            maskProcessor.fill();
            stack.addSlice("Mask", maskProcessor);

            imp.setStack(stack);
            imp.setSlice(Z_SLICE);
        }
        // If already has 2+ slices, assume slice 2 is mask (or will be used as mask)
    }

    /**
     * Gets the Z-data processor (slice 1) from a mask stack.
     *
     * @param imp Image with mask stack
     * @return FloatProcessor with Z-data, or null if not a float image
     */
    public static FloatProcessor getZProcessor(ImagePlus imp) {
        if (imp == null) {
            throw new IllegalArgumentException("ImagePlus cannot be null");
        }

        ImageStack stack = imp.getStack();
        if (stack.getSize() < Z_SLICE) {
            throw new IllegalArgumentException("Image does not have Z-data slice");
        }

        ImageProcessor ip = stack.getProcessor(Z_SLICE);
        if (ip instanceof FloatProcessor) {
            return (FloatProcessor) ip;
        }

        // Convert to float if needed
        return ip.convertToFloatProcessor();
    }

    /**
     * Gets the mask processor (slice 2) from a mask stack.
     *
     * @param imp Image with mask stack
     * @return ByteProcessor with mask data
     */
    public static ByteProcessor getMaskProcessor(ImagePlus imp) {
        if (imp == null) {
            throw new IllegalArgumentException("ImagePlus cannot be null");
        }

        ImageStack stack = imp.getStack();
        if (stack.getSize() < MASK_SLICE) {
            throw new IllegalArgumentException("Image does not have mask slice");
        }

        ImageProcessor ip = stack.getProcessor(MASK_SLICE);
        if (ip instanceof ByteProcessor) {
            return (ByteProcessor) ip;
        }

        // Convert to byte if needed (shouldn't happen normally)
        return ip.convertToByteProcessor();
    }

    /**
     * Checks if a pixel is selected in the mask.
     *
     * @param imp Image with mask stack
     * @param x X coordinate (column)
     * @param y Y coordinate (row)
     * @return true if pixel is selected (mask value > 0)
     */
    public static boolean isSelected(ImagePlus imp, int x, int y) {
        ByteProcessor mask = getMaskProcessor(imp);
        return mask.get(x, y) > 0;
    }

    /**
     * Counts the number of selected pixels in the mask.
     *
     * @param imp Image with mask stack
     * @return Number of pixels with mask value > 0
     */
    public static int getSelectedCount(ImagePlus imp) {
        ByteProcessor mask = getMaskProcessor(imp);
        int width = mask.getWidth();
        int height = mask.getHeight();
        int count = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (mask.get(x, y) > 0) {
                    count++;
                }
            }
        }

        return count;
    }

    /**
     * Checks if the image has a valid mask stack structure.
     *
     * @param imp Image to check
     * @return true if image has at least 2 slices
     */
    public static boolean hasMaskSlice(ImagePlus imp) {
        if (imp == null) {
            return false;
        }
        return imp.getStackSize() >= MASK_SLICE;
    }

    /**
     * Gets the total number of pixels in the image.
     *
     * @param imp Image
     * @return width * height
     */
    public static int getTotalPixelCount(ImagePlus imp) {
        if (imp == null) {
            return 0;
        }
        return imp.getWidth() * imp.getHeight();
    }
}
