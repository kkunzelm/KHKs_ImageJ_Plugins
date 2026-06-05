/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

// K.-H. Kunzelmann, LMU-Munich, Germany, August 2010 for Werth-rek-Files
// Based on B. Koller, SCANCO Medical AG, April 2005 for ISQ-files

import ij.plugin.PlugIn;
import java.io.*;
import ij.*;
import ij.io.*;

/**
 * Simple plugin to read Werth microCT files with the .rek extension.
 * Reads the header to extract dimensions and opens the image data.
 */
public class KHKs_simple_Werth_rek_FileReader implements PlugIn {

    int record = 0;
    int recCount = 0;
    int i, offset, offset1, offset2, offset3, xdimension, ydimension, zdimension;
    int tmpInt;

    float el_size_mm_x, el_size_mm_y, el_size_mm_z;
    float tmp_float;

    public void run(String arg) {
        OpenDialog od = new OpenDialog("Open Werth rek...", arg);
        String directory = od.getDirectory();
        String fileName = od.getFileName();
        if (fileName == null)
            return;

        try {
            File iFile = new File(directory + fileName);
            FileInputStream p = new FileInputStream(iFile);

            /**
             * A FileInputStream provides a byte stream for reading from a file.
             *
             * The read methods are used to read bytes. They can either read single bytes
             * (which are returned as int, with upper 3 bytes empty) or write their data
             * directly into a byte array buffer. The skip method allows skipping any
             * number of bytes.
             */

            xdimension = p.read() + p.read() * 256;
            ydimension = p.read() + p.read() * 256;
            p.skip(2);
            zdimension = p.read() + p.read() * 256;

            offset = 2048;

            IJ.showMessage("offset: " + offset
                    + "\nxdimension: " + xdimension + "\nydimension: " + ydimension + "\nzdimension: " + zdimension);

            p.close();
        } catch (IOException e) {
            System.out.println("IOException error!" + e.getMessage());
        }

        // Configure FileInfo for raw data import
        FileInfo fi = new FileInfo();
        fi.fileFormat = fi.RAW;
        fi.fileName = fileName;
        fi.directory = directory;
        fi.width = xdimension;
        fi.height = ydimension;
        fi.offset = offset;
        fi.nImages = zdimension;
        fi.gapBetweenImages = 0;
        fi.intelByteOrder = true;
        fi.whiteIsZero = false;
        fi.fileType = FileInfo.GRAY16_UNSIGNED;

        // Open the file
        FileOpener fo = new FileOpener(fi);
        fo.open();
    }
}
