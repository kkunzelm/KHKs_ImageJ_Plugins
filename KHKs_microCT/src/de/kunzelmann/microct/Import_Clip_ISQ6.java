/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

/**
 * Scanco ISQ File Reader with ROI Selection and Downsampling Support
 *
 * Original author: B. Koller, SCANCO Medical AG, April 2005
 * ROI selection modification: K.-H. Kunzelmann, Operative Dentistry,
 *                             LMU-Munich, Germany, April 2006
 *
 * History:
 * 14.09.09 - Added information about the name[] field in the header
 * 21.08.09 - Copy protection added
 * 22.03.08 - Removed obsolete code, simplified structure
 * 23.03.08 - Added 2x downsampling in x, y, z by averaging pixels
 *            including adjustment of fi.width, fi.height, fi.depth and fi.unit
 * 29.06.06 - Pixel distance taken from ISQ file header for metric scaling
 * 02.08.06 - Bugfix for files larger than 2 GB (offset/longOffset adjustment)
 * 16.02.08 - Bugfix for files larger than 2 GB revisited
 *
 * This implementation consolidates ImageJ's raw data import modules into a
 * single file to facilitate understanding and development.
 *
 * Usage:
 * Select a ROI for import by entering the upper left and lower right
 * coordinates of the rectangle. You can specify how many slices to import
 * and the starting slice number.
 *
 * Note: This tool was developed to handle memory limitations on Windows PCs.
 * ImageJ is limited to approximately 1.7 GB memory even with sufficient RAM.
 *
 * Checkbox options:
 *
 * "Scale for lin. attenuation coeff. (4096)":
 * ISQ files contain signed integer (short) raw data. To obtain the linear
 * attenuation coefficient, divide the short values by 4096. This requires
 * using float (4 bytes) instead of 2-byte images, consuming more memory.
 * Use scaled images for grey level evaluation; skip scaling when only
 * morphology matters to save memory.
 *
 * "Downsample by factor 2 in x,y,z (method = average)":
 * For preview on systems with limited RAM, the stack can be downscaled by
 * factor 2 in all directions by averaging 8 pixels into 1 new pixel.
 *
 * "Check = distances in metric units, uncheck = pixels":
 * Choose whether to import images with metric units from the ISQ file or
 * keep distances in pixels. Pixel mode is useful for determining ROI
 * coordinates; metric mode is preferred for analysis.
 *
 * "8-bit-import (overrules 'Scale for LAC')":
 * To further reduce memory usage, import as 8-bit stacks. Values are
 * obtained by dividing short values by 256. Use auto-adjust brightness/
 * contrast for better visibility. Note that precision is reduced due to
 * rounding errors.
 */

import ij.plugin.PlugIn;
import ij.*;
import ij.io.*;
import ij.gui.*;
import ij.process.*;
import ij.measure.*;
import java.io.*;

/**
 * This plugin implements the Import > Scanco ISQ command.
 */
public class Import_Clip_ISQ6 implements PlugIn {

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
    int xdimension, ydimension, zdimension, mu_scaling;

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
    short[] pixels;

    public void run(String arg) {
        // Select the ISQ file
        OpenDialog od = new OpenDialog("Open ISQ...", arg);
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

            // Read ISQ file header
            // FileInputStream provides byte stream for reading from a file.
            // The read methods read single bytes (returned as int with upper
            // 3 bytes empty) or into a byte array buffer.
            // skip() can skip any number of bytes.

            p.skip(44);
            xdimension = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            ydimension = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            zdimension = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            tmpInt = (p.read() + p.read() * 256 + p.read() * 65536 + p.read() * 256 * 65536);
            el_size_mm_x = tmpInt / xdimension;
            tmpInt = (p.read() + p.read() * 256 + p.read() * 65536 + p.read() * 256 * 65536);
            el_size_mm_y = tmpInt / ydimension;
            tmpInt = (p.read() + p.read() * 256 + p.read() * 65536 + p.read() * 256 * 65536);
            el_size_mm_z = tmpInt / zdimension;
            el_size_mm_x = el_size_mm_x / 1000;
            el_size_mm_y = el_size_mm_y / 1000;
            el_size_mm_z = el_size_mm_z / 1000;

            p.skip(20);
            // mu_scaling at offset 82
            tmpInt = (p.read() + p.read() * 256 + p.read() * 65536 + p.read() * 256 * 65536);
            mu_scaling = tmpInt;

            p.skip(36);

            // Read name field from header (40 characters)
            for (int kh = 0; kh < 40; kh++) {
                char ch = (char) p.read();
                nameStringInHeader = nameStringInHeader + ch;
            }

            p.skip(340);

            offset = (p.read() + p.read() * 256 + p.read() * 65536 + 1) * 512;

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
        fi.fileType = FileInfo.GRAY16_SIGNED;
        if (debug) System.out.println("checkpoint2");
        width = fi.width;
        height = fi.height;

        if (debug) System.out.println("checkpoint3");

        fi.pixelWidth = (double) el_size_mm_x;
        if (debug) System.out.println("checkpoint3a");

        fi.pixelHeight = (double) el_size_mm_y;
        fi.pixelDepth = (double) el_size_mm_z;

        if (debug) System.out.println("checkpoint3a");

        fi.unit = "mm";

        System.out.println("Source code line: 252 - Message: Pixel width x: " + fi.pixelWidth + " ; y: " + fi.pixelHeight);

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
        GenericDialog gd = new GenericDialog("Kunzelmann: Import Scanco ISQ-Files");

        String text1 = new String("offset: " + offset + "\nxdimension: " + xdimension +
                "\nydimension: " + ydimension + "\nzdimension: " + zdimension);
        String text2 = new String("el_size x (in mm): " + el_size_mm_x +
                "\nel_size y (in mm): " + el_size_mm_y +
                "\nel_size z (in mm): " + el_size_mm_z);
        nFirstSlice = 0;

        gd.addMessage(nameStringInHeader + "\n");
        gd.addMessage(text1);
        gd.addMessage(text2);

        gd.addMessage("\nmu_scaling: " + mu_scaling + "\n");
        gd.addMessage("\nEnter the coordinates for the \nbounding rectangle to crop the \nmicroCT stack during import");

        gd.addNumericField("x-coord_ul of the upper left corner: ", upperLeftX, 0);
        gd.addNumericField("y-coord_ul of the upper left corner: ", upperLeftY, 0);
        gd.addNumericField("x-coord_lr of the lower right corner: ", width - 1, 0);
        gd.addNumericField("y_coord_lr of the lower right corner: ", height - 1, 0);
        gd.addNumericField("no. of  z-slices: ", fi.nImages, 0);
        gd.addNumericField("start import at slice no.: ", nFirstSlice, 0);
        gd.addCheckbox("Scale for lin. attenuation coeff. (4096): ", scale4096);
        gd.addCheckbox("Downsample by factor 2 in x,y,z (method=average): ", downsample);
        gd.addCheckbox("Check = distances in metric units, uncheck = pixels", metricCalibrationOrPixels);
        gd.addCheckbox("8-bit-import (overrules 'Scale for LAC')", eightBitOnly);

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
        scale4096 = gd.getNextBoolean();
        downsample = gd.getNextBoolean();
        metricCalibrationOrPixels = gd.getNextBoolean();
        eightBitOnly = gd.getNextBoolean();
        if (eightBitOnly == true) {
            scale4096 = false;
        }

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

            // Use long arithmetic to avoid integer overflow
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

                short[] pixelsROI;
                pixelsROI = new short[widthROI * heightROI];

                for (int u = 0; u < heightROI; u++) {
                    System.arraycopy(pixels, indexCountPixels, pixelsROI, indexCountROI, widthROI);
                    indexCountPixels = indexCountPixels + widthROI + gapBetweenLines;
                    indexCountROI = indexCountROI + widthROI;
                }

                if (pixels == null) {
                    break;
                }

                if (scale4096 == true) {
                    float[] pixels32 = new float[widthROI * heightROI];
                    for (int s = 0; s < widthROI * heightROI; s++) {
                        pixels32[s] = (pixelsROI[s] & 0xffff);
                        // Convert from unsigned representation back to signed
                        // The import routine adds 32768 to signed values
                        pixels32[s] = pixels32[s] - 32768;
                        // Scale for linear attenuation coefficient
                        pixels32[s] = pixels32[s] / 4096;
                        if (pixels32[s] < 0) {
                            pixels32[s] = 0;
                        }
                    }

                    if (downsample == true) {
                        System.out.println("Downsample loop ... ");
                        float[] downsampledPixels32 = new float[(widthROI * heightROI) / (2 * 2)];
                        float[] downsampledPixels32_av = new float[(widthROI * heightROI) / (2 * 2)];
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
                                System.out.print(".");
                            }
                        }
                        if (i % 2 > 0) {
                            System.out.println("i%2 reached" + i);
                            System.arraycopy(downsampledPixels32, 0, downsampledPixels32_temp, 0,
                                    downsampledPixels32.length);
                        } else {
                            System.out.println("Else part of i%2 reached" + i);
                            float temp1, temp2, temp3 = 0;
                            for (int s = 0; s < heightStack * widthStack; s++) {
                                temp1 = downsampledPixels32[s];
                                temp2 = downsampledPixels32_temp[s];
                                temp3 = (temp1 + temp2) / 2;
                                downsampledPixels32_av[s] = temp3;
                            }
                            stack.addSlice("microCT-Import_by_KH_w_" + widthROI / 2 + "_h_" +
                                    heightROI / 2 + "_slice." + i, downsampledPixels32_av);
                        }
                    } else {
                        stack.addSlice("microCT-Import_by_KH_w_" + widthROI + "_h_" + heightROI +
                                "_slice." + i, pixels32);
                    }
                } else {
                    // Short data processing
                    float[] pixels32 = new float[widthROI * heightROI];
                    for (int s = 0; s < widthROI * heightROI; s++) {
                        pixels32[s] = (pixelsROI[s] & 0xffff);
                        pixels32[s] = pixels32[s] - 32768;
                        pixels32[s] = pixels32[s] / 4096;
                        if (pixels32[s] < 0) {
                            pixels32[s] = 0;
                        }
                    }

                    if (downsample == true) {
                        float[] downsampledPixels32 = new float[(widthROI * heightROI) / (2 * 2)];
                        short[] downsampledPixels_av = new short[(widthROI * heightROI) / (2 * 2)];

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
                                temp3 = ((temp1 + temp2) / 2) * 4096;
                                if (temp3 < 0.0) {
                                    temp3 = 0.0f;
                                }
                                if (temp3 > 65535.0) {
                                    temp3 = 65535.0f;
                                }
                                downsampledPixels_av[s] = (short) temp3;
                            }

                            // Convert short to 8-bit
                            int value;
                            byte[] pixels8 = new byte[heightStack * widthStack];
                            for (int index2 = 0; index2 < heightStack * widthStack; index2++) {
                                value = downsampledPixels_av[index2] / 256;
                                if (value > 255) {
                                    value = 255;
                                }
                                pixels8[index2] = (byte) value;
                            }

                            if (eightBitOnly == true) {
                                stack.addSlice("microCT-Import_by_KH_w_" + widthStack + "_h_" +
                                        heightStack + "_slice." + i, pixels8);
                            } else {
                                stack.addSlice("microCT-Import_by_KH_w_" + widthStack + "_h_" +
                                        heightStack + "_slice." + i, downsampledPixels_av);
                            }
                        }
                    } else {
                        for (int index = 0; index < widthROI * heightROI; index++) {
                            pixelsROI[index] = (short) (pixelsROI[index] - 32768);
                            if (pixelsROI[index] < 0) {
                                pixelsROI[index] = 0;
                            }
                        }

                        // Convert short to 8-bit
                        int value;
                        byte[] pixels8 = new byte[widthROI * heightROI];
                        for (int index2 = 0; index2 < widthROI * heightROI; index2++) {
                            value = pixelsROI[index2] / 256;
                            if (value > 255) {
                                value = 255;
                            }
                            pixels8[index2] = (byte) value;
                        }

                        if (eightBitOnly == true) {
                            stack.addSlice("microCT-Import_by_KH_w_" + widthROI + "_h_" +
                                    heightROI + "_slice." + i, pixels8);
                        } else {
                            stack.addSlice("microCT-Import_by_KH_w_" + widthROI + "_h_" +
                                    heightROI + "_slice." + i, pixelsROI);
                        }
                    }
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
    public short[] readPixels_kh(FileInputStream in, long skipCount) {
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
    public short[] readPixels_kh(FileInputStream in) {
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
     * Reads a 16-bit image. Signed pixels are converted to unsigned by adding 32768.
     */
    short[] read16bitImage_kh(FileInputStream in) throws IOException {
        int pixelsRead;
        byte[] buffer = new byte[bufferSize];
        pixels = new short[nPixels];
        int totalRead = 0;
        int base = 0;
        int count, value;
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
                    if (fi.fileType == FileInfo.GRAY16_SIGNED) {
                        for (int i = base; i < pixels.length; i++) {
                            pixels[i] = (short) 32768;
                        }
                    }
                    return pixels;
                }
                bufferCount += count;
            }
            totalRead += bufferSize;
            showProgress((double) totalRead / byteCount);
            pixelsRead = bufferSize / bytesPerPixel;
            if (fi.intelByteOrder) {
                for (int i = base, j = 0; i < (base + pixelsRead); i++, j += 2) {
                    pixels[i] = (short) ((((buffer[j + 1] & 0xff) << 8) | (buffer[j] & 0xff)) + 32768);
                }
            } else {
                for (int i = base, j = 0; i < (base + pixelsRead); i++, j += 2) {
                    pixels[i] = (short) ((((buffer[j] & 0xff) << 8) | (buffer[j + 1] & 0xff)) + 32768);
                }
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
