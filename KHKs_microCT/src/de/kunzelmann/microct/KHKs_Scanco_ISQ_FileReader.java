/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

/**
 * Scanco ISQ File Reader with ROI Selection and Downsampling Support
 *
 * History:
 * 01.09.12 - Implemented VMS quadword timestamp decoder for creation date
 *            (converts big endian quadword to Unix timestamp and date/time)
 * 30.08.12 - Corrected errors in Scanco header information
 *            Updated comments
 *            Added header information to ImagePlus "Info" property
 *            (accessible via Show Info menu command)
 *            Format similar to Scanco web interface display:
 *
 *            Patient Name  : Syntricer_120620017_TCP06_16
 *            Patient Index : 2721
 *            Measurement Index : 3648
 *
 *            Creation Date : 14-AUG-2012 15:42:26.07
 *
 *            Scanner-ID :   4258
 *            Scanner_type :     10
 *
 *            Slice Thickness :      8 [um]
 *            Slice Increment :      8 [um]
 *
 *            Scan-Distance :  16384 [um]
 *            Sampletime : 300000 [us]
 *
 *            mu-Scaling :   4096
 *
 *            Energy :  70000 [V]
 *            Intensity :    114 [uA]
 *
 *            Hint: Use monospaced fonts like Courier to display "Show Info" output
 *
 * 26.08.12 - Removed unnecessary comments
 *            Added missing braces in if-else statements
 *            Formatted Scanco header information for readability
 * 14.09.09 - Added information about the name[] field in the header
 * 22.03.08 - Removed obsolete code
 * 23.03.08 - Added 2x downsampling in x, y, z by averaging pixels
 *            including adjustment of fi.width, fi.height, fi.depth and fi.unit
 * 16.02.08 - Bugfix for files larger than 2 GB revisited
 * 29.06.06 - Pixel distance taken from ISQ file header for metric scaling
 * 02.08.06 - Bugfix for files larger than 2 GB (offset/longOffset adjustment)
 *
 * This implementation consolidates ImageJ's raw data import modules into a
 * single file to facilitate understanding and development.
 *
 * Usage:
 * Select a ROI for import by entering the upper left and lower right
 * coordinates of the rectangle. You can specify how many slices to import
 * and the starting slice number.
 *
 * Scanco ISQ Header Information:
 * Note: Scanco uses OpenVMS on Alpha workstations
 * Little endian byte order (least significant bit in lowest memory position)
 *
 * Offset  Type    Field               Description
 * ------  ----    -----               -----------
 *   0     char    check[16]           "CTDATA-HEADER_V1"
 *  16     int     data_type
 *  20     int     nr_of_bytes
 *  24     int     nr_of_blocks
 *  28     int     patient_index
 *  32     int     scanner_id
 *  36     int     creation_date[2]    VMS quadword timestamp
 *  44     int     dimx_p              X dimension in pixels
 *  48     int     dimy_p              Y dimension in pixels
 *  52     int     dimz_p              Z dimension (number of slices)
 *  56     int     dimx_um             X dimension in micrometers
 *  60     int     dimy_um             Y dimension in micrometers
 *  64     int     dimz_um             Z dimension in micrometers
 *  68     int     slice_thickness_um
 *  72     int     slice_increment_um
 *  76     int     slice_1_pos_um
 *  80     int     min_data_value
 *  84     int     max_data_value
 *  88     int     mu_scaling          p(x,y,z)/mu_scaling = value [1/cm]
 *  92     int     nr_of_samples
 *  96     int     nr_of_projections
 * 100     int     scandist_um
 * 104     int     scanner_type
 * 108     int     sampletime_us
 * 112     int     index_measurement
 * 116     int     site                Coded value
 * 120     int     reference_line_um
 * 124     int     recon_alg           Coded value
 * 128     char    name[40]            Patient/sample name
 * 168     int     energy              [V]
 * 172     int     intensity           [uA]
 *  ...
 * 508     int     data_offset         In 512-byte blocks
 *
 * The first 16 bytes are the string 'CTDATA-HEADER_V1' to identify the format.
 * All 'int' values are 4-byte integers.
 *
 * The microCT calculates x-ray linear attenuation values. These float values
 * are scaled with mu_scaling (e.g., 4096) to produce the signed 2-byte integers
 * stored in the ISQ file.
 *
 * Example: Pixel value 8192 corresponds to lin. att. coeff. of 2.0 [1/cm]
 * (8192/4096)
 *
 * The data section follows the header as 2-byte signed integers, starting from
 * the top-left pixel of slice 1, proceeding left to right and top to bottom
 * through all slices.
 */

import ij.*;
import ij.gui.*;
import ij.io.*;
import ij.measure.*;
import ij.plugin.*;
import ij.process.*;
import java.io.*;
import java.math.*;
import java.text.*;
import java.util.*;

/**
 * This plugin implements the Import > Scanco ISQ command.
 *
 * @author B. Koller, SCANCO Medical AG, April 2005
 * @author K.-H. Kunzelmann, Operative Dentistry, LMU-Munich, Germany, April 2006
 */
public class KHKs_Scanco_ISQ_FileReader implements PlugIn {

    private static final String MAGIC = "CTDATA-HEADER_V1";

    private long skipCount;
    private int bytesPerPixel, bufferSize, byteCount, nPixels;
    private int eofErrorCount;
    private ImagePlus imp;
    private String scancoHeaderdata;

    public void run(String arg) {
        // Select the ISQ file
        OpenDialog od = new OpenDialog("Open ISQ...", arg);
        String directory = od.getDirectory();
        String fileName = od.getFileName();
        String path = directory + fileName;
        if (fileName == null) {
            return;
        }
        if (!isScancoISQ(path)) {
            IJ.error("ISQ Reader", "Not an ISQ file. Magic number (" +
                    getMagic(path) + ") does not match.");
            return;
        }

        int[] imageSize = getImageSize(path);
        int width = imageSize[0];
        int height = imageSize[1];
        int depth = imageSize[2];

        GenericDialog gd = new GenericDialog("Import Scanco ISQ file");
        String name = getName(path);
        gd.addMessage("Patient:" + name + "\n");
        gd.addMessage("\nEnter the coordinates for the bounding rectangle\n" +
                "to crop the microCT stack during import");

        gd.addNumericField("Upper_left_X: ", 0, 0);
        gd.addNumericField("Upper_left_Y: ", 0, 0);
        gd.addNumericField("Lower_right_X", width - 1, 0);
        gd.addNumericField("Lower_right_Y: ", height - 1, 0);
        gd.addNumericField("First_slice: ", 0, 0);
        gd.addNumericField("Number_of_slices: ", depth, 0);
        gd.addCheckbox("Downsample 2x", false);

        gd.showDialog();
        if (gd.wasCanceled()) {
            return;
        }

        int startX = (int) gd.getNextNumber();
        int startY = (int) gd.getNextNumber();
        int endX = (int) gd.getNextNumber();
        int endY = (int) gd.getNextNumber();
        int startZ = (int) gd.getNextNumber();
        int nSlices = (int) gd.getNextNumber();
        final boolean downsample = gd.getNextBoolean();

        // Open the file
        try {
            imp = openScancoISQ(path, downsample, startX, startY,
                    endX, endY, startZ, nSlices);
            imp.show();

            scancoHeaderdata = getHeaderData(path);
            imp.setProperty("Info", addsNewContentToImagePlusPropertyInfo(scancoHeaderdata));
        } catch (IllegalArgumentException e) {
            IJ.error("ISQ Reader", e.getMessage());
        }
    }

    /**
     * Opens a stack of images from a Scanco ISQ file.
     */
    public ImagePlus openScancoISQ(String path, boolean downsample, int startX,
            int startY, int endX, int endY, int startZ, int nSlices) {

        int[] imageSize = getImageSize(path);
        int width = imageSize[0];
        int height = imageSize[1];
        int depth = imageSize[2];
        double[] pixelSize = getPixelSize(path);
        int offset = getOffset(path);

        if (startX < 0 || startX >= width || startY < 0 || startY >= height ||
                endX < 0 || endX >= width || endY < 0 || endY >= height ||
                startZ < 0 || startZ >= depth || nSlices < 1 ||
                nSlices > depth - startZ) {
            throw new IllegalArgumentException("Crop parameters fall outside image bounds");
        }

        // Configure FileInfo
        FileInfo fi = new FileInfo();
        fi.fileName = new File(path).getName();
        fi.directory = new File(path).getParent() + ((IJ.isWindows()) ? "\\" : "/");
        fi.width = width;
        fi.height = height;

        // Adaptation for files > 2 GB
        if (startZ > 0) {
            long area = width * height;
            long sliceTimesArea = area * startZ;
            // Multiplication * 2 because a "short" value is 2 bytes long
            long sliceTimesAreaTimes2 = sliceTimesArea * 2;
            long dummy = (long) fi.offset + sliceTimesAreaTimes2;

            if (dummy <= Integer.MAX_VALUE && dummy > 0) {
                fi.offset += (startZ * width * height * 2);
            } else {
                fi.longOffset = (long) (fi.offset + sliceTimesAreaTimes2);
            }
        }
        if (nSlices > getImageSize(path)[2] - startZ) {
            nSlices = getImageSize(path)[2] - startZ;
        }

        if (offset <= Integer.MAX_VALUE && offset > 0) {
            fi.offset = (int) offset;
        }
        if (offset > Integer.MAX_VALUE) {
            fi.longOffset = offset;
        }
        fi.nImages = nSlices;
        fi.gapBetweenImages = 0;
        fi.intelByteOrder = true;
        fi.whiteIsZero = false;
        fi.fileType = FileInfo.GRAY16_SIGNED;
        fi.pixelWidth = pixelSize[0];
        fi.pixelHeight = pixelSize[1];
        fi.pixelDepth = pixelSize[2];
        fi.unit = "mm";

        int widthStack;
        int heightStack;

        final int widthROI = endX - startX + 1;
        final int heightROI = endY - startY + 1;

        if (downsample == true) {
            fi.pixelWidth = fi.pixelWidth * 2;
            fi.pixelHeight = fi.pixelHeight * 2;
            fi.pixelDepth = getPixelSize(path)[2] * 2;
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

        try {
            FileInputStream is = new FileInputStream(path);

            System.out.println("Try FileInputStream");

            for (int i = 1; i <= nSlices; i++) {
                IJ.showStatus("Reading: " + i + "/" + nSlices);

                short[] pixels = readPixels(is, skip, width, height);

                // Extract pixels for ROI only
                int indexCountPixels = startY * width + startX;
                int indexCountROI = 0;

                short[] pixelsROI;
                pixelsROI = new short[widthROI * heightROI];

                for (int u = 0; u < heightROI; u++) {
                    System.arraycopy(pixels, indexCountPixels, pixelsROI,
                            indexCountROI, widthROI);
                    indexCountPixels = indexCountPixels + widthROI +
                            (width - endX) + startX - 1;
                    indexCountROI = indexCountROI + widthROI;
                }

                if (pixels == null) {
                    break;
                }

                float[] pixels32 = new float[widthROI * heightROI];
                for (int s = 0; s < widthROI * heightROI; s++) {
                    pixels32[s] = (pixelsROI[s] & 0xffff);
                    pixels32[s] = pixels32[s] - 32768;

                    // Scale for linear attenuation coefficient using mu_scaling
                    // TODO: Use getMuScaling() instead of hardcoded 4096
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
                        System.arraycopy(downsampledPixels32, 0,
                                downsampledPixels32_temp, 0,
                                downsampledPixels32.length);
                    } else {
                        float temp1, temp2, temp3;
                        for (int s = 0; s < heightStack * widthStack; s++) {
                            temp1 = downsampledPixels32[s];
                            temp2 = downsampledPixels32_temp[s];
                            // Multiply by 4096 to restore original scale
                            temp3 = ((temp1 + temp2) / 2) * 4096;
                            if (temp3 < 0.0) {
                                temp3 = 0.0f;
                            }
                            if (temp3 > 65535.0) {
                                temp3 = 65535.0f;
                            }
                            downsampledPixels_av[s] = (short) temp3;
                        }

                        stack.addSlice("microCT-Import_by_KH_w_" + widthStack +
                                "_h_" + heightStack + "_slice." + i,
                                downsampledPixels_av);
                    }
                } else {
                    for (int index = 0; index < widthROI * heightROI; index++) {
                        pixelsROI[index] = (short) (pixelsROI[index] - 32768);
                        if (pixelsROI[index] < 0) {
                            pixelsROI[index] = 0;
                        }
                    }

                    stack.addSlice("microCT-Import_by_KHK_w_" + widthROI + "_h_" +
                            heightROI + "_slice." + i, pixelsROI);
                }

                skip = fi.gapBetweenImages;
                IJ.showProgress((double) i / nSlices);
            }
            is.close();
        } catch (Exception e) {
            IJ.log("" + e);
        } catch (OutOfMemoryError e) {
            IJ.outOfMemory(fi.fileName);
            stack.trim();
        }
        if (stack.getSize() == 0) {
            return null;
        }
        if (fi.sliceLabels != null && fi.sliceLabels.length <= stack.getSize()) {
            for (int i = 0; i < fi.sliceLabels.length; i++) {
                stack.setSliceLabel(fi.sliceLabels[i], i + 1);
            }
        }
        ImagePlus imp = new ImagePlus(fi.fileName, stack);
        Calibration cal = imp.getCalibration();

        if (fi.info != null) {
            imp.setProperty("Info", fi.info);
        }

        imp.setFileInfo(fi);

        cal.pixelWidth = (downsample) ? pixelSize[0] * 2 : pixelSize[0];
        cal.pixelHeight = (downsample) ? pixelSize[1] * 2 : pixelSize[1];
        cal.pixelDepth = (downsample) ? pixelSize[2] * 2 : pixelSize[2];
        cal.setUnit("mm");
        cal.xOrigin = -startX;
        cal.yOrigin = -startY;
        cal.zOrigin = -startZ;
        cal.setFunction(Calibration.STRAIGHT_LINE, new double[] { 0,
                1.0 / getMuScaling(path) }, "1/cm");
        imp.setCalibration(cal);

        // Set display range
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        final int n = stack.getSize();
        for (int i = 1; i <= n; i++) {
            IJ.showStatus("Calculating stack min and max: " + i + "/" + n);
            ImageProcessor ip = stack.getProcessor(i);
            max = Math.max(max, ip.getMax());
            min = Math.min(min, ip.getMin());
        }
        imp.getProcessor().setMinAndMax(min, max);
        IJ.showProgress(1.0);
        return imp;
    }

    /**
     * Skips the specified number of bytes, then reads an image and returns
     * the pixel array. Returns null if there was an IO exception.
     * Does not close the InputStream.
     */
    private short[] readPixels(FileInputStream in, long skipCount, int width,
            int height) {
        this.skipCount = skipCount;
        short[] pixels = readPixels(in, width, height);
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
    private short[] readPixels(FileInputStream in, int width, int height) {
        try {
            bytesPerPixel = 2;
            skip(in, width, height);
            return read16bitImage(in);
        } catch (IOException e) {
            IJ.log("" + e);
            return null;
        }
    }

    /**
     * Reads a 16-bit image. Signed pixels are converted to unsigned by adding 32768.
     */
    private short[] read16bitImage(FileInputStream in) throws IOException {
        int pixelsRead;
        byte[] buffer = new byte[bufferSize];
        short[] pixels = new short[nPixels];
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
                    eofErrorCount++;
                    for (int i = base; i < pixels.length; i++) {
                        pixels[i] = (short) 32768;
                    }
                    return pixels;
                }
                bufferCount += count;
            }
            totalRead += bufferSize;
            pixelsRead = bufferSize / bytesPerPixel;
            for (int i = base, j = 0; i < (base + pixelsRead); i++, j += 2) {
                pixels[i] = (short) ((((buffer[j + 1] & 0xff) << 8) |
                        (buffer[j] & 0xff)) + 32768);
            }
            base += pixelsRead;
        }
        return pixels;
    }

    /**
     * Skip bytes in the input stream and initialize buffer parameters.
     */
    private void skip(FileInputStream in, int width, int height)
            throws IOException {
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

    /**
     * Checks if the file is a valid Scanco ISQ file.
     */
    public boolean isScancoISQ(String path) {
        if (getMagic(path).equals(MAGIC)) {
            return true;
        } else {
            return false;
        }
    }

    /**
     * Reads the magic number (first 16 bytes) from the file.
     */
    public String getMagic(String path) {
        if (path == null) {
            throw new IllegalArgumentException();
        }
        try {
            File iFile = new File(path);
            FileInputStream p = new FileInputStream(iFile);
            String magic = "";
            for (int kh = 0; kh < 16; kh++) {
                char ch = (char) p.read();
                magic += ch;
            }
            p.close();
            return magic;
        } catch (IOException e) {
            IJ.handleException(e);
        }
        return null;
    }

    /**
     * Reads the image dimensions from the ISQ header.
     *
     * @return Array of [width, height, depth]
     */
    public int[] getImageSize(String path) {
        if (path == null) {
            throw new IllegalArgumentException();
        }
        try {
            File iFile = new File(path);
            FileInputStream p = new FileInputStream(iFile);
            p.skip(44);
            int width = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            int height = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            int depth = p.read() + p.read() * 256 + p.read() * 65536;
            int[] dimensions = { width, height, depth };
            p.close();
            return dimensions;
        } catch (IOException e) {
            IJ.handleException(e);
        }
        return null;
    }

    /**
     * Reads the real size in millimeters from the ISQ header.
     *
     * @return Array of [width, height, depth] in mm
     */
    public double[] getRealSize(String path) {
        if (path == null) {
            throw new IllegalArgumentException();
        }
        try {
            File iFile = new File(path);
            FileInputStream p = new FileInputStream(iFile);
            p.skip(56);
            double width = (p.read() + p.read() * 256 + p.read() * 65536 +
                    p.read() * 256 * 65536);
            double height = (p.read() + p.read() * 256 + p.read() * 65536 +
                    p.read() * 256 * 65536);
            double depth = (p.read() + p.read() * 256 + p.read() * 65536 +
                    p.read() * 256 * 65536);
            width /= 1000;
            height /= 1000;
            depth /= 1000;
            double[] dimensions = { width, height, depth };
            p.close();
            return dimensions;
        } catch (IOException e) {
            IJ.handleException(e);
        }
        return null;
    }

    /**
     * Calculates pixel size from image dimensions and real size.
     *
     * @return Array of [pixelWidth, pixelHeight, pixelDepth] in mm
     */
    public double[] getPixelSize(String path) {
        int[] numberOfPixels = getImageSize(path);
        double[] realSize = getRealSize(path);
        double[] pixelSize = {
            realSize[0] / numberOfPixels[0],
            realSize[1] / numberOfPixels[1],
            realSize[2] / numberOfPixels[2]
        };
        return pixelSize;
    }

    /**
     * Reads the mu_scaling value from the ISQ header.
     */
    public int getMuScaling(String path) {
        if (path == null) {
            throw new IllegalArgumentException();
        }
        try {
            File iFile = new File(path);
            FileInputStream p = new FileInputStream(iFile);
            p.skip(88);
            int muScaling = (p.read() + p.read() * 256 + p.read() * 65536 +
                    p.read() * 256 * 65536);
            p.close();
            return muScaling;
        } catch (IOException e) {
            IJ.handleException(e);
        }
        return -1;
    }

    /**
     * Reads the patient/sample name from the ISQ header.
     */
    public String getName(String path) {
        if (path == null) {
            throw new IllegalArgumentException();
        }
        try {
            File iFile = new File(path);
            FileInputStream p = new FileInputStream(iFile);
            p.skip(128);
            String name = "";
            for (int kh = 0; kh < 40; kh++) {
                char ch = (char) p.read();
                name += ch;
            }
            p.close();
            return name;
        } catch (IOException e) {
            IJ.handleException(e);
        }
        return null;
    }

    /**
     * Reads the data offset from the ISQ header.
     */
    public int getOffset(String path) {
        if (path == null) {
            throw new IllegalArgumentException();
        }
        try {
            File iFile = new File(path);
            FileInputStream p = new FileInputStream(iFile);
            p.skip(508);
            int offset = (p.read() + p.read() * 256 + p.read() * 65536 + 1) * 512;
            p.close();
            return offset;
        } catch (IOException e) {
            IJ.handleException(e);
        }
        return -1;
    }

    /**
     * Reads and formats header data for display.
     */
    public String getHeaderData(String path) {
        if (path == null) {
            throw new IllegalArgumentException();
        }
        try {
            File iFile = new File(path);
            FileInputStream p = new FileInputStream(iFile);

            String headerData = "    Scanco Header Data\n\n";
            String patientIndex = "    Patient Index : ";
            String scannerId = "       Scanner-ID : ";
            String creationDate = "    Creation Date : ";
            String sliceThickness = "  Slice Thickness : ";
            String sliceIncrement = "  Slice Increment : ";
            String muScaling = "        mu-Scaling : ";
            String scanDistUm = "    Scan-Distance : ";
            String scannerType = "     Scanner_type : ";
            String sampleTimeUs = "       Sampletime : ";
            String indexMeasurement = "Measurement Index : ";
            String patientName = "    Patient Name  : ";
            String energy = "           Energy : ";
            String intensity = "        Intensity : ";

            p.skip(28);

            patientIndex += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "\n";
            scannerId += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "\n";

            // Read VMS quadword timestamp (big endian byte order)
            int[] quadWordByteSequence = new int[8];
            for (int index = 7; index >= 0; index--) {
                quadWordByteSequence[index] = p.read();
            }
            creationDate += convertVmsQuadwordTimestamp(quadWordByteSequence) + "\n";

            p.skip(24);

            sliceThickness += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "[um]" + "\n";
            sliceIncrement += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "[um]" + "\n";

            p.skip(12);

            muScaling += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "\n";

            p.skip(8);

            scanDistUm += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "[um]" + "\n";
            scannerType += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "\n";
            sampleTimeUs += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "us" + "\n";
            indexMeasurement += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "\n";

            p.skip(12);

            for (int kh = 0; kh < 40; kh++) {
                char ch = (char) p.read();
                patientName += ch;
            }
            patientName += "\n";

            energy += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "[V]" + "\n";
            intensity += String.valueOf((p.read() + p.read() * 256 +
                    p.read() * 65536 + p.read() * 256 * 65536)) + "[uA]" + "\n";

            headerData += patientName + patientIndex + indexMeasurement + "\n\n" +
                    scannerId + scannerType + "\n\n" +
                    creationDate + "\n\n" +
                    sliceThickness + sliceIncrement + "\n\n" +
                    scanDistUm + sampleTimeUs + "\n" +
                    muScaling + "\n" + energy + intensity;

            p.close();

            return headerData;
        } catch (IOException e) {
            IJ.handleException(e);
        }
        return null;
    }

    /**
     * Converts a VMS quadword timestamp to a formatted date/time string.
     *
     * A VMS quadword is a 64-bit unsigned integer representing the number of
     * 100-nanosecond intervals since November 17, 1858 00:00:00.00 (OpenVMS Epoch).
     *
     * Conversion approach:
     * 1. Subtract the Unix epoch value (Jan 1, 1970) in VMS quadword format
     * 2. Divide by 10000 to convert from 100ns to milliseconds (Java uses ms)
     *
     * Reference: http://labs.hoffmanlabs.com/node/735
     */
    private String convertVmsQuadwordTimestamp(int[] timestampByteSequenceFromISQFile) {
        String hexString = "";

        // Build hex string from byte sequence (big endian order)
        for (int index = 0; index < 8; index++) {
            if (timestampByteSequenceFromISQFile[index] > 0xf) {
                hexString += Integer.toHexString(timestampByteSequenceFromISQFile[index]);
            } else {
                hexString += "0" + Integer.toHexString(timestampByteSequenceFromISQFile[index]);
            }
        }

        BigInteger bi = new BigInteger(hexString, 16);
        // 007C95674BEB4000 = Unix epoch (Jan 1, 1970) in VMS quadword format
        BigInteger epochAsBigInteger = new BigInteger("007C95674BEB4000", 16);

        bi = bi.subtract(epochAsBigInteger);
        BigInteger divisor = BigInteger.valueOf(10000);
        bi = bi.divide(divisor);
        long value = bi.longValue();

        System.out.print("bi-from-byte-sequence " + bi + " # " +
                "value of unix epoch " + epochAsBigInteger + "  ##  " +
                "bi after correction for unix epoch: " + value + "   ");

        Date date = new Date();
        date.setTime(value);
        System.out.println("Creation date: " + date);

        // Format the date for display
        DateFormat df = new SimpleDateFormat("yyyy-MM-dd'  'HH:mm:ss");
        String reportDate = df.format(date);

        System.out.println("Creation date formated:  " + reportDate);
        return reportDate;
    }

    /**
     * Adds new content to the ImagePlus "Info" property.
     */
    private String addsNewContentToImagePlusPropertyInfo(String newinfo) {
        String contentOfImagePlusPropertyInfo = (String) imp.getProperty("Info");

        if (contentOfImagePlusPropertyInfo == null) {
            contentOfImagePlusPropertyInfo = newinfo;
        } else {
            contentOfImagePlusPropertyInfo = contentOfImagePlusPropertyInfo +
                    "\n------------------------\n" + newinfo;
        }

        return contentOfImagePlusPropertyInfo;
    }
}
