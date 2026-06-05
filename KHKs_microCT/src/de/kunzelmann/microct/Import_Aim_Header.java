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
 * Plugin to read and display header information from Scanco AIM files.
 * Supports AIM version 020 (less than 2GB, non-float format).
 */
public class Import_Aim_Header implements PlugIn {

    int record = 0;
    int recCount = 0;
    int i, offset, offset1, offset2, offset3, xdimension, ydimension, zdimensions;
    int xpos, ypos, zpos, aimtype;
    int tmpInt;

    float el_size_mm_x, el_size_mm_y, el_size_mm_z;
    float tmp_float;

    String typestring = null;
    String logstring = null;

    private static String defaultDirectory = null;

    public void run(String arg) {
        OpenDialog od = new OpenDialog("Open Aim Header...", arg);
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

            p.skip(29);
            aimtype = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            xpos = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            ypos = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);
            zpos = p.read() + p.read() * 256 + p.read() * 65536;
            p.skip(1);

            // Skip 45 bytes (excluding type and position fields already read)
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

            // Skip associated data pointer
            p.skip(4);

            if (aimtype == 131074)
                typestring = "signed 2 byte (short)";
            if (aimtype == 65537)
                typestring = "signed 1 byte (char)";
            if (aimtype == 1376257)
                typestring = "bin compressed";

            IJ.showMessage("For aim version 020 (< 2GB and not float aims):\n "
                + "\naim type: " + typestring
                + "\nheader byte offset: " + offset
                + "\nx dimension: " + xdimension + "\ny dimension: " + ydimension + "\nz dimension: " + zdimensions
                + "\nx pos: " + xpos + "\ny pos: " + ypos + "\nz pos: " + zpos
                + "\nel_size x (in mm): " + el_size_mm_x + "\nel_size y (in mm): " + el_size_mm_y + "\nel_size z (in mm): " + el_size_mm_z);

            p.close();
        } catch (IOException e) {
            System.out.println("IOException error!" + e.getMessage());
        }
    }
}
