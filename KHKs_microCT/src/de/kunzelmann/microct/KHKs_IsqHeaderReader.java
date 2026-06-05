/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

// Original author: B. Koller, SCANCO Medical AG, April 2005
// K.-H. Kunzelmann: Header reader implementation

import ij.plugin.PlugIn;
import java.io.*;
import ij.*;
import ij.io.*;

/**
 * Plugin to read and display header information from Scanco ISQ files.
 */
public class KHKs_IsqHeaderReader implements PlugIn {

    int record = 0;
    int recCount = 0;
    int i, offset, offset1, offset2, offset3, xdimension, ydimension, zdimension;
    int tmpInt;

    float el_size_mm_x, el_size_mm_y, el_size_mm_z;
    float tmp_float;

    private static String defaultDirectory = null;

    public void run(String arg) {
        OpenDialog od = new OpenDialog("Open ISQ...", arg);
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

            p.skip(440);

            offset = (p.read() + p.read() * 256 + p.read() * 65536 + 1) * 512;

            p.close();

            IJ.showMessage("offset: " + offset
                    + "\nxdimension: " + xdimension + "\nydimension: " + ydimension + "\nzdimension: " + zdimension
                    + "\nel_size x (in mm): " + el_size_mm_x + "\nel_size y (in mm): " + el_size_mm_y +
                    "\nel_size z (in mm): " + el_size_mm_z);

        } catch (IOException e) {
            System.out.println("IOException error!" + e.getMessage());
        }
    }
}
