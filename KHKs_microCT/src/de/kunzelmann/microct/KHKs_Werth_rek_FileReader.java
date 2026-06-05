/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

/**
 * Werth Messtechnik MicroCT File Reader (REK format)
 *
 * Original author: B. Koller, SCANCO Medical AG, April 2005
 * ROI selection modification: K.-H. Kunzelmann, Operative Dentistry,
 *                             LMU-Munich, Germany, April 2006
 * REK format adaptation: 24.08.10
 *
 * History:
 * 14.09.09 - Added information about the name[] field in the header
 * 22.03.08 - Removed obsolete code
 * 23.03.08 - Added 2x downsampling in x, y, z by averaging pixels
 *            including adjustment of fi.width, fi.height, fi.depth and fi.unit
 * 16.02.08 - Bugfix for files larger than 2 GB revisited
 * 29.06.06 - Pixel distance taken from ISQ file header for metric scaling
 * 02.08.06 - Bugfix for files larger than 2 GB (offset/longOffset adjustment)
 *
 * Werth REK File Format Information:
 *
 * Header Size: 2048 Bytes
 * Byte Order: Little Endian (standard PC format)
 * Word Size: Unsigned 16-bit Integer (short)
 *
 * typedef struct tagREKHEADER {
 *     short   width;          // Image Width
 *     short   height;         // Image Height
 *     short   bitsPerValue;   // Bits per Value (8, 16, 32)
 *     short   numSlices;      // Number of Images
 *     char    empty1[572];
 *     float   fRekNorm;       // Unused
 *     float   pixelSize;      // Pixel Size [um]
 *     float   sliceDist;      // Slice Distance [um]
 *     char    empty2[1456];
 * } REKHEADER;
 *
 * This implementation consolidates ImageJ's raw data import modules into a
 * single file to facilitate understanding and development.
 *
 * Usage:
 * Select a ROI for import by entering the upper left and lower right
 * coordinates of the rectangle. You can specify how many slices to import
 * and the starting slice number.
 *
 * Checkbox options:
 *
 * "Downsample by factor 2 in x,y,z (method = average)":
 * For preview on systems with limited RAM, the stack can be downscaled by
 * factor 2 in all directions by averaging 8 pixels into 1 new pixel.
 */

import ij.plugin.PlugIn;
import ij.*;
import ij.io.*;
import ij.gui.*;
import ij.process.*;
import ij.measure.*;
import java.io.*;

/**
 * This plugin imports Werth Messtechnik MicroCT files with REK extension.
 */
public class KHKs_Werth_rek_FileReader implements PlugIn {

    private FileInfo fi;
    private int width, height;
    private long skipCount;
    private int bytesPerPixel, bufferSize, byteCount, nPixels;
    private boolean showProgressBar = true;
    private int eofErrorCount;
    private String path;
    Calibration cal;
    Calibration calOrg;

    int record = 0;
    int recCount = 0;
    int xdimension, ydimension, zdimension;

    // Adaptation for files > 2 GB
    long offset;
    int tmpInt;

    boolean scale4096 = false;
    boolean downsample = false;
    boolean metricCalibrationOrPixels = false;
    boolean eightBitOnly = false;
    boolean debug = false;

    float el_size_mm_x, el_size_mm_y, el_size_mm_z;
    float tmp_float;
    String nameStringInHeader = "";

    // ROI clipping parameters
    private int upperLeftX, upperLeftY, lowerRightX, lowerRightY;
    int startROI, endROI, gapBetweenLines, heightROI, widthROI, nFirstSlice;
    float[] pixels;

    public void run(String arg) {
        // Select the REK file
        OpenDialog od = new OpenDialog("Open rek...", arg);
        String directory = od.getDirectory();
        String fileName = od.getFileName();
        path = directory + fileName;
        if (fileName == null) {
            return;
        }

        // Open FileInputStream to read the header
        try {
            File iFile = new File(directory + fileName);
            FileInputStream p = new FileInputStream(iFile);

            // Read REK file header
            // FileInputStream provides byte stream for reading from a file.
            // The read methods read single bytes (returned as int with upper
            // 3 bytes empty) or into a byte array buffer.
            // skip() can skip any number of bytes.

            xdimension = p.read() + p.read() * 256;
            ydimension = p.read() + p.read() * 256;
            p.skip(2);
            zdimension = p.read() + p.read() * 256;

            // REK header is fixed at 2048 bytes
            offset = 2048;

            p.close();
        } catch (IOException e) {
            // Handle exception silently
        }

        // Configure FileInfo
        fi = new FileInfo();
        fi.fileName = fileName;
        fi.directory = directory;
        fi.width = xdimension;
        fi.height = ydimension;

        // Adaptation for files > 2 GB
        if (offset <= 2147483647 && offset > 0) {
            fi.offset = (int) offset;
        }
        if (offset > 2147483647) {
            fi.longOffset = offset;
        }
        if (debug) System.out.println("checkpoint1");
        fi.nImages = zdimension;
        fi.gapBetweenImages = 0;
        fi.intelByteOrder = true;
        fi.whiteIsZero = false;
        fi.fileType = FileInfo.GRAY16_UNSIGNED;
        if (debug) System.out.println("checkpoint2");
        width = fi.width;
        height = fi.height;

        // Get ROI coordinates from user
        getRoiCoordinates();

        // Open the file
        if (debug) System.out.println("checkpoint4");
        openStack_kh();
    }

    /**
     * Display dialog to get ROI coordinates from user.
     */
    void getRoiCoordinates() {
        GenericDialog gd = new GenericDialog("Kunzelmann: Import Werth rek-Files");

        String text1 = new String("offset: " + offset + "\nxdimension: " + xdimension +
                "\nydimension: " + ydimension + "\nzdimension: " + zdimension);

        nFirstSlice = 0;

        gd.addMessage(nameStringInHeader + "\n");
        gd.addMessage(text1);

        gd.addMessage("\nEnter the coordinates for the \nbounding rectangle to crop the \nmicroCT stack during import");

        gd.addNumericField("x-coord_ul of the upper left corner: ", upperLeftX, 0);
        gd.addNumericField("y-coord_ul of the upper left corner: ", upperLeftY, 0);
        gd.addNumericField("x-coord_lr of the lower right corner: ", width - 1, 0);
        gd.addNumericField("y_coord_lr of the lower right corner: ", height - 1, 0);
        gd.addNumericField("no. of  z-slices: ", fi.nImages, 0);
        gd.addNumericField("start import at slice no.: ", nFirstSlice, 0);

        gd.addCheckbox("Downsample by factor 2 in x,y,z (method=average): ", downsample);

        gd.showDialog();
        if (gd.wasCanceled()) {
            fi.nImages = 0;
            nFirstSlice = 1;
            return;
        }

        upperLeftX = (int) gd.getNextNumber();
        upperLeftY = (int) gd.getNextNumber();
        lowerRightX = (int) gd.getNextNumber();
        lowerRightY = (int) gd.getNextNumber();
        fi.nImages = (int) gd.getNextNumber();
        nFirstSlice = (int) gd.getNextNumber();

        downsample = gd.getNextBoolean();

        startROI = upperLeftY * width + upperLeftX;
        gapBetweenLines = (width - lowerRightX) + upperLeftX - 1;
        widthROI = lowerRightX - upperLeftX + 1;
        heightROI = lowerRightY - upperLeftY + 1;

        // Adaptation for files > 2 GB
        if (nFirstSlice > 0) {
            long dummy;
            long area;
            long sliceTimesArea;
            long sliceTimesAreaTimes2;

            area = fi.width * fi.height;
            sliceTimesArea = area * nFirstSlice;
            sliceTimesAreaTimes2 = sliceTimesArea * 2; // * 2 because Short = 2 Bytes

            dummy = (long) fi.offset + sliceTimesAreaTimes2;

            if (dummy <= 2147483647 && dummy > 0) {
                fi.offset = fi.offset + (nFirstSlice * fi.width * fi.height * 2);
            } else {
                fi.longOffset = (long) (fi.offset + sliceTimesAreaTimes2);
            }
        }
        System.out.println("offset: " + fi.offset);
        System.out.println("longoffset: " + fi.longOffset);
        if (fi.nImages > zdimension - nFirstSlice) {
            fi.nImages = zdimension - nFirstSlice;
        }
    }

    /**
     * Opens a stack of images with optional downsampling.
     */
    void openStack_kh() {
        System.out.println("downsample: " + downsample);

        int widthStack = 0;
        int heightStack = 0;

        if (downsample == true) {
            fi.pixelWidth = fi.pixelWidth * 2;
            fi.pixelHeight = fi.pixelHeight * 2;
            fi.pixelDepth = el_size_mm_z * 2;
            widthStack = widthROI / 2;
            heightStack = heightROI / 2;
        } else {
            widthStack = widthROI;
            heightStack = heightROI;
        }

        // Temporary stack for z-direction downsampling
        float[] downsampledPixels32_temp = new float[(widthROI * heightROI) / (2 * 2)];

        // Stack sized to match ROI
        ImageStack stack = new ImageStack(widthStack, heightStack);
        long skip = fi.longOffset > 0 ? fi.longOffset : fi.offset;
        System.out.println("after Imagestack -> x: " + fi.pixelWidth + " ; y: " + fi.pixelHeight);

        try {
            FileInputStream is = new FileInputStream(path);

            System.out.println("Try FileInputStream");

            if (is == null) {
                return;
            }

            for (int i = 1; i <= fi.nImages; i++) {
                IJ.showStatus("Reading: " + i + "/" + fi.nImages);
                pixels = readPixels_kh(is, skip);

                // Extract pixels for ROI only
                int indexCountPixels = startROI;
                int indexCountROI = 0;

                float[] pixelsROI;
                pixelsROI = new float[widthROI * heightROI];

                for (int u = 0; u < heightROI; u++) {
                    System.arraycopy(pixels, indexCountPixels, pixelsROI, indexCountROI, widthROI);
                    indexCountPixels = indexCountPixels + widthROI + gapBetweenLines;
                    indexCountROI = indexCountROI + widthROI;
                }

                if (pixels == null) {
                    break;
                }

                // Process short data
                float[] pixels32 = new float[widthROI * heightROI];
                for (int s = 0; s < widthROI * heightROI; s++) {
                    pixels32[s] = (pixelsROI[s]);
                }

                if (downsample == true) {
                    float[] downsampledPixels32 = new float[(widthROI * heightROI) / (2 * 2)];
                    float[] downsampledPixels_av = new float[(widthROI * heightROI) / (2 * 2)];

                    int index = 0;
                    // Calculate average in the x,y plane
                    for (int h = 0; h < heightROI - 1; h = h + 2) {
                        for (int w = 0; w < widthROI - 1; w = w + 2) {
                            downsampledPixels32[index] = ((pixels32[(h * widthROI) + w] +
                                    pixels32[(h * widthROI) + w + 1] +
                                    pixels32[((h + 1) * widthROI) + w] +
                                    pixels32[((h + 1) * widthROI) + w + 1]) / 4);
                            index = index + 1;
                            if (index >= widthStack * heightStack) {
                                index = 0;
                            }
                        }
                    }
                    if (i % 2 > 0) {
                        System.arraycopy(downsampledPixels32, 0, downsampledPixels32_temp, 0,
                                downsampledPixels32.length);
                    } else {
                        float temp1, temp2, temp3 = 0;
                        for (int s = 0; s < heightStack * widthStack; s++) {
                            temp1 = downsampledPixels32[s];
                            temp2 = downsampledPixels32_temp[s];
                            temp3 = ((temp1 + temp2) / 2);
                            downsampledPixels_av[s] = temp3;
                        }

                        stack.addSlice("microCT-Import_by_KH_w_" + widthStack + "_h_" +
                                heightStack + "_slice." + i, downsampledPixels_av);
                    }
                } else {
                    stack.addSlice("microCT-Import_by_KH_w_" + widthROI + "_h_" +
                            heightROI + "_slice." + i, pixelsROI);
                }

                skip = fi.gapBetweenImages;
                IJ.showProgress((double) i / fi.nImages);
            }
            is.close();
        } catch (Exception e) {
            IJ.log("" + e);
        } catch (OutOfMemoryError e) {
            IJ.outOfMemory(fi.fileName);
            stack.trim();
        }
        IJ.showProgress(1.0);
        if (stack.getSize() == 0) {
            return;
        }
        if (fi.sliceLabels != null && fi.sliceLabels.length <= stack.getSize()) {
            for (int i = 0; i < fi.sliceLabels.length; i++) {
                stack.setSliceLabel(fi.sliceLabels[i], i + 1);
            }
        }
        ImagePlus imp = new ImagePlus(fi.fileName, stack);
        cal = imp.getCalibration();
        calOrg = cal.copy();

        if (fi.info != null) {
            imp.setProperty("Info", fi.info);
        }
        imp.show();
        imp.setFileInfo(fi);
        System.out.println("after imp.show() -> x: " + fi.pixelWidth + " ; y: " + fi.pixelHeight);

        if (metricCalibrationOrPixels == true) {
            cal.pixelWidth = (double) el_size_mm_x;
            cal.pixelHeight = (double) el_size_mm_y;
            cal.pixelDepth = (double) el_size_mm_z;
            cal.setUnit("mm");
            imp.setCalibration(cal);
        } else {
            cal.pixelWidth = 1.0D;
            cal.pixelHeight = 1.0D;
            cal.pixelDepth = 1.0D;
            cal.setUnit("pixel");
            imp.setCalibration(cal);
        }

        ImageProcessor ip = imp.getProcessor();
        if (ip.getMin() == ip.getMax()) {
            setStackDisplayRange_kh(imp);
        }
        IJ.showProgress(1.0);
        return;
    }

    /**
     * Calculate and set display range for the stack.
     */
    void setStackDisplayRange_kh(ImagePlus imp) {
        ImageStack stack = imp.getStack();
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        int n = stack.getSize();
        for (int i = 1; i <= n; i++) {
            IJ.showStatus("Calculating stack min and max: " + i + "/" + n);
            ImageProcessor ip = stack.getProcessor(i);
            ip.resetMinAndMax();
            if (ip.getMin() < min) {
                min = ip.getMin();
            }
            if (ip.getMax() > max) {
                max = ip.getMax();
            }
        }
        imp.getProcessor().setMinAndMax(min, max);
        imp.updateAndDraw();
    }

    /**
     * Skips the specified number of bytes, then reads an image and returns
     * the pixel array. Returns null if there was an IO exception.
     * Does not close the InputStream.
     */
    public float[] readPixels_kh(FileInputStream in, long skipCount) {
        this.skipCount = skipCount;
        showProgressBar = false;
        pixels = readPixels_kh(in);
        if (eofErrorCount > 0) {
            return null;
        } else {
            return pixels;
        }
    }

    /**
     * Reads the image from the InputStream and returns the pixel array.
     * Returns null if there was an IO exception. Does not close the InputStream.
     */
    public float[] readPixels_kh(FileInputStream in) {
        try {
            bytesPerPixel = 2;
            skip_kh(in);
            return read16bitImage_kh(in);
        } catch (IOException e) {
            IJ.log("" + e);
            return null;
        }
    }

    /**
     * Reads a 16-bit image as unsigned values.
     */
    float[] read16bitImage_kh(FileInputStream in) throws IOException {
        int pixelsRead;
        byte[] buffer = new byte[bufferSize];
        pixels = new float[nPixels];
        int totalRead = 0;
        int base = 0;
        int count;
        int bufferCount;

        while (totalRead < byteCount) {
            if ((totalRead + bufferSize) > byteCount) {
                bufferSize = byteCount - totalRead;
            }
            bufferCount = 0;

            while (bufferCount < bufferSize) {
                count = in.read(buffer, bufferCount, bufferSize - bufferCount);
                if (count == -1) {
                    eofError();
                }
                bufferCount += count;
            }
            totalRead += bufferSize;
            showProgress((double) totalRead / byteCount);
            pixelsRead = bufferSize / bytesPerPixel;

            for (int i = base, j = 0; i < (base + pixelsRead); i++, j += 2) {
                pixels[i] = (float) (((buffer[j + 1] & 0xff) << 8) | (buffer[j] & 0xff));
            }

            base += pixelsRead;
        }
        return pixels;
    }

    /**
     * Skip bytes in the input stream and initialize buffer parameters.
     */
    void skip_kh(FileInputStream in) throws IOException {
        // This routine is called for every slice
        if (skipCount > 0) {
            long bytesRead = 0;
            int skipAttempts = 0;
            long count;
            while (bytesRead < skipCount) {
                count = in.skip(skipCount - bytesRead);
                skipAttempts++;
                if (count == -1 || skipAttempts > 5) {
                    break;
                }
                bytesRead += count;
            }
        }
        byteCount = width * height * bytesPerPixel;

        nPixels = width * height;
        bufferSize = byteCount / 25;
        if (bufferSize < 8192) {
            bufferSize = 8192;
        } else {
            bufferSize = (bufferSize / 8192) * 8192;
        }
    }

    void eofError() {
        eofErrorCount++;
    }

    private void showProgress(double progress) {
        if (showProgressBar) {
            IJ.showProgress(progress);
        }
    }
}
