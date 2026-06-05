/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

import ij.plugin.PlugIn;
import java.awt.*;
import java.io.*;
import ij.*;
import ij.io.*;
import java.util.*;
import ij.plugin.frame.*;

/**
 * Plugin to import Scanco AIM files into ImageJ.
 * Reads the AIM header to extract dimensions and voxel sizes, then opens the image data.
 */
public class Import_Aim implements PlugIn {

    int record = 0;
    int recCount = 0;
    int i, offset, offset1, offset2, offset3, xdimension, ydimension, zdimensions;
    int tmpInt;

    float el_size_mm_x, el_size_mm_y, el_size_mm_z;
    float tmp_float;

    private static String defaultDirectory = null;

    public void run(String arg) {
        OpenDialog od = new OpenDialog("Open Aim...", arg);
        String directory = od.getDirectory();
        String fileName = od.getFileName();
        if (fileName == null)
            return;

        try {
            File iFile = new File(directory + fileName);
            FileInputStream p = new FileInputStream(iFile);

            offset1 = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            offset2 = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            offset3 = p.read() + p.read() * 256 + p.read() * 65536;

            p.skip(45);

            xdimension = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            ydimension = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            zdimensions = p.read() + p.read() * 256 + p.read() * 65536;

            offset = offset1 + offset2 + offset3;

            p.skip(61);

            // Find element size
            tmpInt = (p.read() << 16) | (p.read() << 24) | p.read() | (p.read() << 8);
            el_size_mm_x = Float.intBitsToFloat(tmpInt) / 4;
            tmpInt = (p.read() << 16) | (p.read() << 24) | p.read() | (p.read() << 8);
            el_size_mm_y = Float.intBitsToFloat(tmpInt) / 4;
            tmpInt = (p.read() << 16) | (p.read() << 24) | p.read() | (p.read() << 8);
            el_size_mm_z = Float.intBitsToFloat(tmpInt) / 4;

            IJ.showMessage("el_size x (in mm): " + el_size_mm_x + "\nel_size y (in mm): " + el_size_mm_y +
                    "\nel_size z (in mm): " + el_size_mm_z);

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
        fi.nImages = zdimensions;
        fi.gapBetweenImages = 0;
        fi.intelByteOrder = true;
        fi.whiteIsZero = true;
        fi.fileType = FileInfo.GRAY16_SIGNED;

        // Open the file
        FileOpener fo = new FileOpener(fi);
        fo.open();
    }
}
