/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

/**
 * ISQ File Cropping Utility for ImageJ
 *
 * This plugin is a conversion utility to downsize Scanco ISQ files. It keeps
 * the ISQ header and crops the area outside the user-defined ROI.
 *
 * @author Prof. Dr. Karl-Heinz Kunzelmann
 * @author karl-heinz@kunzelmann.de
 */

import ij.plugin.PlugIn;
import ij.*;
import ij.io.*;
import ij.gui.*;
import java.io.*;

/**
 * This plugin implements the ISQ cropping command.
 */
public class KHKs_Crop_ISQ implements PlugIn {

    private int width, height;
    private long skipCount;
    private int bytesPerPixel, bufferSize, byteCount, nPixels;
    private int eofErrorCount;
    private String path;

    int i, offset, xdimension, ydimension, zdimension;
    long skipSlices = 0;
    int tmpInt;

    float el_size_mm_x, el_size_mm_y, el_size_mm_z;

    // Necessary for the clip ROI
    private int upperLeftX, upperLeftY, lowerRightX, lowerRightY;
    int startROI, endROI, gapBetweenLines, heightROI, widthROI, nFirstSlice;

    short[] pixels;

    private static String defaultDirectory = null;

    // Buffer counter: number of buffers = no. of zdimension plus 1 x offset
    private int bufferCounter = 0;

    public void run(String arg) {
        // Select the ISQ-File
        OpenDialog od = new OpenDialog("Open ISQ...", arg);
        String directory = od.getDirectory();
        String fileName = od.getFileName();
        path = directory + fileName;
        if (fileName == null)
            return;

        // Open a FileInputStream with the selected file
        try {
            File iFile = new File(directory + fileName);
            FileInputStream p = new FileInputStream(iFile);

            // Read the ASCII file header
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
            width = xdimension;
            height = ydimension;

            p.skip(440);

            offset = (p.read() + p.read() * 256 + p.read() * 65536 + 1) * 512;

            p.close();

        } catch (IOException e) {
        }

        // Generic dialog to input the ROI-coordinates
        getRoiCoordinates();

        // Open the file
        IJ.showStatus("Cropping started.");

        try {
            copyISQ(path);
        } catch (IOException e) {
            IJ.showStatus("Cropping encountered an error.");
        }
        IJ.showStatus("Cropping finished.");
    }

    /**
     * Generic dialog to input the ROI-coordinates.
     */
    void getRoiCoordinates() {
        GenericDialog gd = new GenericDialog("Coordinates for the input selection");

        String text1 = new String("offset: " + offset + "\nxdimension: " + xdimension
                + "\nydimension: " + ydimension + "\nzdimension: " + zdimension);
        String text2 = new String("el_size x (in mm): " + el_size_mm_x + "\nel_size y (in mm): " + el_size_mm_y
                + "\nel_size z (in mm): " + el_size_mm_z);
        nFirstSlice = 0;

        gd.addMessage(text1);
        gd.addMessage(text2);
        gd.addMessage("\nEnter the coordinates for the \nbounding rectangle to crop the \nmicroCT stack during conversion");

        gd.addNumericField("x-coord. of the upper left corner: ", upperLeftX, 0);
        gd.addNumericField("y-coord. of the upper left corner: ", upperLeftY, 0);
        gd.addNumericField("x-coord. of the lower right corner: ", width - 1, 0);
        gd.addNumericField("y-coord. of the lower right corner: ", height - 1, 0);
        gd.addNumericField("no. of  z-slices: ", zdimension, 0);
        gd.addNumericField("start import at slice no.: ", nFirstSlice, 0);

        gd.showDialog();
        if (gd.wasCanceled())
            return;

        upperLeftX = (int) gd.getNextNumber();
        upperLeftY = (int) gd.getNextNumber();
        lowerRightX = (int) gd.getNextNumber();
        lowerRightY = (int) gd.getNextNumber();
        zdimension = (int) gd.getNextNumber();
        nFirstSlice = (int) gd.getNextNumber();

        startROI = upperLeftY * width + upperLeftX;

        gapBetweenLines = (width - lowerRightX) + upperLeftX - 1;
        widthROI = lowerRightX - upperLeftX + 1;
        heightROI = lowerRightY - upperLeftY + 1;

        if (nFirstSlice > 0) {
            // Note: skipSlices variable appears to be unused
            skipSlices = (offset + nFirstSlice * width * height * 2); // 2 is hardcoded bytesPerPixel (short)
        }

        if (zdimension > zdimension - nFirstSlice) {
            zdimension = zdimension - nFirstSlice;
        }
    }

    /**
     * Performs the file copy with cropping.
     * Before copying the file, it performs validation checks.
     */
    public void copyISQ(String in) throws IOException {
        String to_file = path + "_cropped";
        FileInputStream from = null;
        FileOutputStream to = null;

        try {
            from = new FileInputStream(in);
            to = new FileOutputStream(to_file);

            // Section 1: Read the header and write back a modified version
            // Strategy: Based on offset, choose first buffer as large as offset,
            // then patch this header with crop data and write it out

            byte[] headerBuffer = new byte[offset];
            byte[] sliceBuffer = new byte[width * height * 2];
            byte[] sliceBufferROI = new byte[widthROI * heightROI * 2];

            // Patch headerBuffer with the new settings
            while (bufferCounter < 1) {
                from.read(headerBuffer);

                // Convert dimensions to little-endian byte format
                int temp1 = widthROI / 65536;
                int temp2 = (widthROI - temp1) / 256;
                int temp3 = (widthROI - temp1) % 256;
                headerBuffer[44] = (byte) temp3;
                headerBuffer[45] = (byte) temp2;
                headerBuffer[46] = (byte) temp1;

                int temp4 = heightROI / 65536;
                int temp5 = (heightROI - temp4) / 256;
                int temp6 = (heightROI - temp4) % 256;
                headerBuffer[48] = (byte) temp6;
                headerBuffer[49] = (byte) temp5;
                headerBuffer[50] = (byte) temp4;

                int temp7 = zdimension / 65536;
                int temp8 = (zdimension - temp7) / 256;
                int temp9 = (zdimension - temp7) % 256;
                headerBuffer[52] = (byte) temp9;
                headerBuffer[53] = (byte) temp8;
                headerBuffer[54] = (byte) temp7;

                to.write(headerBuffer);
                bufferCounter = bufferCounter + 1;
            }

            int count;

            // Section 2: Skip the bytes that should not be imported
            for (int z = 0; z <= nFirstSlice; z++) {
                count = from.read(sliceBuffer);
                if (count == -1) {
                    eofError();
                }
            }

            // Section 3: Import the ROI data and write them back as an ISQ file
            // zdimension is the number of slices to be imported
            while (bufferCounter <= zdimension) {
                count = from.read(sliceBuffer);

                if (count == -1) {
                    eofError();
                }

                // Copy only the content of the ROI into the output buffer
                int temp = 0;

                for (int u = 0; u < heightROI; u++) {
                    for (int v = 0, j = 0; v < widthROI; v++, j = j + 2) {
                        // Note: short = 2 byte data
                        sliceBufferROI[u * widthROI * 2 + j] = sliceBuffer[startROI * 2 + u * (widthROI + gapBetweenLines) * 2 + j];
                        sliceBufferROI[u * widthROI * 2 + j + 1] = sliceBuffer[startROI * 2 + u * (widthROI + gapBetweenLines) * 2 + j + 1];
                    }
                }

                IJ.showProgress((double) bufferCounter / zdimension);
                to.write(sliceBufferROI);

                bufferCounter++;
            }

        } catch (IOException e) {
            IJ.showStatus("Cropping encountered an error in write loop.");
        } finally {
            // Always close the streams, even if exceptions were thrown
            if (from != null) try { from.close(); } catch (IOException e) { }
            if (to != null) try { to.close(); } catch (IOException e) { }
        }
    }

    void eofError() {
        eofErrorCount++;
    }
}
