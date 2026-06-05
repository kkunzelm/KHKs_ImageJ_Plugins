/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

/**
 * Shimadzu MicroCT Header File Reader Plugin for ImageJ
 *
 * ImageJ comes already with some useful routines to read the Shimadzu microCT files.
 * However, the files will not contain the necessary information on the resolution
 * and the voxel dimensions. To attach this information to an ImageJ file you will
 * need this plugin.
 *
 * This plugin retrieves a subset of information from the header files which are
 * associated with the Shimadzu microCT data files. The data files have the extension
 * *.tif, while the header files have the extension *.inf. Please ensure the *.inf
 * files are in the same directory as the data files.
 *
 * Usage:
 * 1. To import the Shimadzu microCT files use Files > Import > Image Sequence
 *    and enter:
 *    - the number of images to open
 *    - the starting image
 *    - "tif" in the "File Name Contains" field
 *
 * 2. After importing the tif-files into ImageJ as an image stack, open
 *    Plugins > KHKs: Shimadzu microCT HeaderfileReader to import the scaling information.
 *
 * Technical Notes:
 * - This version does not import the LEDataStream package; it only needs
 *   LEDataInputStream.java in the same directory.
 * - Little endian import routines: Copyright (c) 1999-2008 Roedy Green,
 *   Canadian Mind Products, http://mindprod.com
 *
 * Data Type Considerations:
 * - In Java all data types except char are signed
 * - In Java char is 2 bytes, in C only 1 byte
 * - C char (0-256) corresponds to Java byte (-127 to +127)
 * - When converting bytes to other types in Java, the sign bit must be masked
 * - Intel = Little Endian (least significant byte first)
 * - Java uses Big Endian, so byte order rearrangement is required
 *
 * @author Prof. Dr. Karl-Heinz Kunzelmann
 * @author www.kunzelmann.de
 */

/***********************************************************************************
 * File header of Shimadzu microCT files
 *
 * The data are saved in little endian byte format.
 * This makes importing them into Java complicated, especially double variables.
 * Java uses big endian file format.
 *
 * Data types in C (Shimadzu format):
 * - char = 1 Byte
 * - Long = 4 Byte (note: long in Java is 8 Byte)
 * - Double = 8 Byte
 *
 * 2004.11.29 SHIMADZU corporation NDIBU
 * CT data *.inf file structure:
 *
 * No.  Type    Name                Application
 * 1    char    cFileCreateYMD[10]  Created date and time
 * 2    char    c2xxxx[6]
 * 3    char    cFolderName[260]    Folder name
 * 4    char    cFileName[256]      File name
 * 5    long    lDispSizeX          Lengthwise size of the image
 * 6    long    lDispSizeY          Crosswise size of the image
 * 7    long    lXrayVol            X-ray tube voltage
 * 8    long    lXrayCur            Tube current
 * 9    double  dIISize             Sensor size
 * 10   double  dSID                SID value
 * 11   double  dSOD                SOD value
 * 12   double  d12xxxx
 * 13   double  d13xxxx
 * 14   long    l14xxxx
 * 15   long    l15xxxx
 * 16   long    l16xxxx
 * 17   char    c17xxxx[10]
 * **  char    c_dummy[6]
 * 18   long    l18xxxx
 * 19   long    l19xxxx
 * 20   long    l20xxxx
 * 21   double  dSliceWidth         Thickness of the slice
 * 22   long    lViews              View number
 * 23   long    lAveCnt             Average number
 * 24   double  dImageConvC1        Scaling coefficient
 * 25   char    c25xxxx[32]
 * 26   long    lCTMode             CT mode 1 (0:2DCT 1:cone CT)
 * 27   long    lOffsetScan         CT mode 2 (0:Normal 1:Offset)
 * 28   BOOL    bHalfScan           CT mode 3 (0:Full Scan 1:Half scan)
 * 29   double  dFovXY              FOV (XY)
 * 30   double  dFovZ               FOV (Z)
 * 31   double  dPitchX             Pixel equivalent length X
 * 32   double  dPitchY             Pixel equivalent length Y
 * 33   double  dSlicePitch         Slice pitch
 * 34   long    l34xxxx
 * 35   BOOL    bReverseImage       (0:BottomView 1:TopView)
 * 36   long    l36xxxx
 * 37   double  d37xxxx
 * 38   double  d38xxxx
 * 39   double  d39xxxx
 * 40   short   n40xxxx
 * 41   double  d41xxxx
 * 42   double  d42xxxx
 * 43   double  d43xxxx
 * 44   short   n44xxxx
 * 45   double  d45xxxx
 * 46   double  d46xxxx
 * 47   char    c47xxxx[400]
 ***********************************************************************************/

import ij.plugin.filter.PlugInFilter;
import ij.*;
import ij.io.*;
import ij.gui.*;
import ij.process.*;
import ij.measure.*;
import java.io.*;
import java.util.*;
import java.text.DecimalFormat;

public class KHKs_Shimadzu_uCT_FileReader implements PlugInFilter {

    private String path;
    static ImagePlus orgImg;
    FileInfo fi;
    Calibration cal;
    Calibration calOrg;
    boolean infFileFound = true;
    String label;
    String defaultDir;

    public int setup(String arg, ImagePlus imp) {
        orgImg = imp;
        fi = imp.getFileInfo();
        cal = imp.getCalibration();
        calOrg = cal.copy();

        // Get the complete path including trailing separator
        defaultDir = OpenDialog.getDefaultDirectory();
        System.out.println("defDir: " + defaultDir);

        ImageStack stack = imp.getStack();
        label = stack.getSliceLabel(1);
        System.out.println("slicelabel: " + label);

        fi.directory = defaultDir;
        fi.fileName = label;

        path = defaultDir + label;

        return DOES_8G + DOES_16 + DOES_32;
    }

    public void run(ImageProcessor processor) {
        checkFile(path);

        System.out.println("boolean: " + infFileFound);

        if (infFileFound == false) {
            negativeFeedback();
            return;
        }

        String infFileName = labelTif2Inf(label);

        fi.unit = "mm";
        cal.setUnit("mm");

        path = defaultDir + infFileName;
        System.out.println("path: " + path);

        // Open inf-File
        FileInputStream fis;
        try {
            fis = new FileInputStream(path);
        } catch (FileNotFoundException e) {
            IJ.log("Inf-File not found" + e);
            System.out.println("Inf-File not found - fis exception");
            return;
        }

        LEDataInputStream ledis = new LEDataInputStream(fis);
        try {
            for (int i = 0; i < 704; i++) {
                // First the signed byte is cast to an int, then the int is cast to char
                ledis.readByte();
            }

            double d1 = ledis.readDouble();
            System.out.println("dFovXY: " + d1);

            double d2 = ledis.readDouble();
            System.out.println("dFovZ: " + d2);

            double d3 = ledis.readDouble();
            System.out.println("dPitchX: " + d3);

            double d4 = ledis.readDouble();
            System.out.println("dPitchY: " + d4);

            double d5 = ledis.readDouble();
            System.out.println("dSlicePitch: " + d5);

            ledis.close();

            cal.pixelWidth = d3;
            cal.pixelHeight = d4;
            cal.pixelDepth = d5;

        } catch (IOException e) {
            IJ.log("Error opening LEDataInputStream" + e);
            System.out.println("Unexpected IOException opening LEDataInputStream");
            return;
        }

        orgImg.setCalibration(cal);
        positiveFeedback();
    }

    void negativeFeedback() {
        GenericDialog gd = new GenericDialog("Prof. Kunzelmann's: Import Shimadzu MicroCT Files");

        gd.addMessage("Header-file could not be found");
        gd.addMessage("Please check that it is in the same directory");
        gd.addMessage("as the Tif-File sequence");

        gd.showDialog();
        if (gd.wasCanceled()) {
        }
    }

    void positiveFeedback() {
        GenericDialog gd = new GenericDialog("Prof. Kunzelmann's: Import Shimadzu MicroCT Files");

        String text1 = "pixelSize in x: " + formatDouble(cal.pixelWidth) + " " + fi.unit;
        String text2 = "pixelSize in y: " + formatDouble(cal.pixelHeight) + " " + fi.unit;
        String text3 = "pixelSize in z: " + formatDouble(cal.pixelDepth) + " " + fi.unit;

        gd.addMessage("Header-file successfully read!");
        gd.addMessage("Click 'OK', if the following data are correct!");
        gd.addMessage(text1);
        gd.addMessage(text2);
        gd.addMessage(text3);

        gd.showDialog();
        if (gd.wasCanceled()) {
            cal = calOrg.copy();
            orgImg.setCalibration(cal);
            System.out.println("Original calibration info restored");
        }
    }

    boolean checkFile(String path) {
        File infFile = new File(path);
        if (infFile.exists() == true) {
            System.out.println("inf-File found at " + path);
            return infFileFound = true;
        } else {
            System.out.println("no inf-File found at " + fi.directory);
            return infFileFound = false;
        }
    }

    String labelTif2Inf(String orgLabel) {
        String oldLabel = orgLabel;
        String newLabel = oldLabel.replace(".tif", ".inf");
        System.out.println("Method: labelTif2Inf: " + newLabel);
        return newLabel;
    }

    public String formatDouble(double in) {
        Locale.setDefault(Locale.US);
        DecimalFormat format = new DecimalFormat("#,##0.0000");
        return format.format(in);
    }
}
