/*
 * Command-line interface for Seeded Region Growing
 *
 * This program provides command-line access to the 3D Seeded Region Growing algorithm.
 * It processes grey value stacks with corresponding label mask stacks.
 *
 * Usage:
 *   java -Xmx7G -cp KHKs_StackSRG.jar de.kunzelmann.stacksrg.KHKsSRGMain grey.tif mask.tif
 *
 * Options:
 *   -Xmx7G  : Allocate 7GB memory to JVM (adjust as needed for large datasets)
 *
 * Arguments:
 *   args[0] : Path to grey value stack (TIFF format)
 *   args[1] : Path to label mask stack (TIFF format)
 *
 * Output:
 *   Creates <greystack>-SRG.tif with segmentation results
 *
 * Note: Uses ij-plugins-toolkit SRG3D for 3D region growing.
 *
 * @author Karl-Heinz Kunzelmann
 */

package de.kunzelmann.stacksrg;

import ij.ImagePlus;
import ij.ImageStack;
import ij.io.FileSaver;
import ij.io.Opener;
import net.sf.ij_plugins.im3d.grow.SRG3D;
import net.sf.ij_plugins.util.progress.DefaultProgressReporter;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Command-line utility for 3D Seeded Region Growing using ImageJ and ij-plugins-toolkit.
 */
public class KHKsSRGMain extends DefaultProgressReporter {

    private static final Logger LOGGER = Logger.getLogger(KHKsSRGMain.class.getName());

    /**
     * Main entry point for command-line execution.
     *
     * @param args args[0]=grey stack path, args[1]=label mask path
     */
    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            printUsage();
            System.exit(0);
        }

        System.out.println("Grey stack: " + args[0]);
        System.out.println("Label mask: " + args[1]);

        KHKsSRGMain srgManager = new KHKsSRGMain();
        srgManager.printMemoryInfo();
        srgManager.process(args[0], args[1]);
    }

    /**
     * Prints command-line usage information.
     */
    private static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java -Xmx7G -cp KHKs_StackSRG.jar de.kunzelmann.stacksrg.KHKsSRGMain <grey.tif> <mask.tif>");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  -Xmx    Maximum memory for JVM (e.g., -Xmx7G for 7GB)");
        System.out.println();
        System.out.println("Arguments:");
        System.out.println("  grey.tif  Grey value stack (TIFF format, full path)");
        System.out.println("  mask.tif  Label mask stack (TIFF format, full path)");
        System.out.println();
        System.out.println("Output:");
        System.out.println("  Creates <grey>-SRG.tif with segmentation result");
    }

    /**
     * Processes the grey stack and mask to produce SRG segmentation.
     *
     * @param greyPath path to grey value stack
     * @param maskPath path to label mask stack
     */
    private void process(String greyPath, String maskPath) throws IOException {
        Opener opener = new Opener();

        // Load grey value stack
        ImagePlus greyImage = opener.openImage(greyPath);
        if (greyImage == null) {
            throw new IOException("Cannot open grey stack: '" + greyPath + "'");
        }

        // Load label mask stack
        ImagePlus maskImage = opener.openImage(maskPath);
        if (maskImage == null) {
            throw new IOException("Cannot open mask stack: '" + maskPath + "'");
        }

        ImageStack greyStack = greyImage.getStack();
        ImageStack maskStack = maskImage.getStack();

        System.out.println("Grey stack: " + greyImage);
        System.out.println("Mask stack: " + maskImage);

        // Validate dimensions
        if (!checkStackCompatibility(greyImage, maskImage)) {
            System.err.println("ERROR: Stack dimensions do not match!");
            return;
        }
        System.out.println("Stack dimensions validated.");

        // Perform 3D seeded region growing
        System.out.println("Starting 3D SRG...");
        final SRG3D srg = new SRG3D();
        srg.setImage(greyStack);
        srg.setSeeds(maskStack);
        srg.run();

        // Save result
        String outputPath = generateOutputPath(greyPath);
        ImageStack resultStack = srg.getRegionMarkers();
        ImagePlus resultImage = new ImagePlus();
        resultImage.setStack(resultStack);

        try {
            saveAsTiff(resultImage, outputPath);
            System.out.println("\nResult saved to: '" + outputPath + "'");
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "Failed to save result to: " + outputPath, ex);
        }
    }

    /**
     * Generates output file path by appending -SRG before extension.
     */
    private String generateOutputPath(String inputPath) {
        if (inputPath.toLowerCase().endsWith(".tif") ||
            inputPath.toLowerCase().endsWith(".tiff")) {
            int extPos = inputPath.lastIndexOf('.');
            return inputPath.substring(0, extPos) + "-SRG.tif";
        }
        return inputPath + "-SRG.tif";
    }

    /**
     * Saves image as TIFF file.
     */
    private void saveAsTiff(ImagePlus image, String path) throws IOException {
        FileSaver saver = new FileSaver(image);
        boolean success;

        if (image.getStackSize() > 1) {
            success = saver.saveAsTiffStack(path);
        } else {
            success = saver.saveAsTiff(path);
        }

        if (!success) {
            throw new IOException("Error saving image to: '" + path + "'");
        }
    }

    /**
     * Prints JVM memory information.
     */
    private void printMemoryInfo() {
        final int MB = 1024 * 1024;
        Runtime runtime = Runtime.getRuntime();

        System.out.println("JVM Memory:");
        System.out.println("  Free:  " + runtime.freeMemory() / MB + " MB");
        System.out.println("  Total: " + runtime.totalMemory() / MB + " MB");
        System.out.println("  Max:   " + runtime.maxMemory() / MB + " MB");
    }

    /**
     * Validates that two stacks have compatible dimensions.
     */
    private boolean checkStackCompatibility(ImagePlus img1, ImagePlus img2) {
        int w1 = img1.getWidth(), h1 = img1.getHeight(), d1 = img1.getStackSize();
        int w2 = img2.getWidth(), h2 = img2.getHeight(), d2 = img2.getStackSize();

        return !((d1 > 1 && d2 > 1 && d1 != d2) ||
                 (w1 > 1 && w2 > 1 && w1 != w2) ||
                 (h1 > 1 && h2 > 1 && h1 != h2));
    }
}
