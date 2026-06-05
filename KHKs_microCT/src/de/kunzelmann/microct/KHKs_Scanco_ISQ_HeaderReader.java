/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

/**
 * Reads and displays header information from Scanco ISQ files.
 * Uses the "patient name" variable which describes project information.
 *
 * @author Prof. Dr. Karl-Heinz Kunzelmann
 * @author karl-heinz@kunzelmann.de
 */

import ij.plugin.PlugIn;
import java.io.*;
import ij.*;
import ij.io.*;

/**
 * Plugin to read and display Scanco ISQ file header information.
 */
public class KHKs_Scanco_ISQ_HeaderReader implements PlugIn {

    int i, offset, offset1, offset2, offset3, xdimension, ydimension, zdimension, mu_scaling;

    int tmpInt;
    String nameStringInHeader = "";
    float el_size_mm_x, el_size_mm_y, el_size_mm_z;

    public void run(String arg) {
        OpenDialog od = new OpenDialog("Open ISQ Header...", arg);
        String directory = od.getDirectory();
        String fileName = od.getFileName();
        if (fileName == null)
            return;

        try {
            File iFile = new File(directory + fileName);
            FileInputStream p = new FileInputStream(iFile);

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
            // Offset 82: int mu_scaling
            tmpInt = (p.read() + p.read() * 256 + p.read() * 65536 + p.read() * 256 * 65536);
            mu_scaling = tmpInt;

            p.skip(36); // Adjusted for mu_scaling field

            for (int kh = 0; kh < 40; kh++) {
                char ch = (char) p.read();
                nameStringInHeader = nameStringInHeader + ch;
            }

            p.skip(340);

            offset = (p.read() + p.read() * 256 + p.read() * 65536 + 1) * 512;

            IJ.showMessage("Header Data:\n "
                    + "\ninfo: " + nameStringInHeader
                    + "\nmu_scaling: " + mu_scaling
                    + "\n..................."
                    + "\nheader byte offset: " + offset
                    + "\nx dimension: " + xdimension + "\ny dimension: " + ydimension + "\nz dimension: " + zdimension
                    + "\nel_size x (in mm): " + el_size_mm_x + "\nel_size y (in mm): " + el_size_mm_y + "\nel_size z (in mm): " + el_size_mm_z);

            p.close();
        } catch (IOException e) {
            System.out.println("IOException error!" + e.getMessage());
        }
    }
}

/* Scanco ISQ Header Information:
 *
 * typedef struct {
 *---------------------------------------------
 *  00   char    check[16];          // Char is in Java 2 Byte
 *  16   int     data_type;          // Int = 4 Byte
 *  20   int     nr_of_bytes;         // either one of them
 *  24   int     nr_of_blocks;        // or both, but min. of 1
 *  28   int     patient_index;       // 1 block = 512 bytes
 *  32   int     scanner_id;
 *  36   int     creation_date[2];
 *---------------------------------------------
 *  40   int     dimx_p;
 *  44   int     dimy_p;
 *  48   int     dimz_p;
 *  52   int     dimx_um;
 *  56   int     dimy_um;
 *  60   int     dimz_um;
 *  64   int     slice_thickness_um;
 *  68   int     slice_increment_um;
 *  72   int     slice_1_pos_um;
 *  76   int     min_data_value;
 *  78   int     max_data_value;
 *  82   int     mu_scaling;         // p(x,y,z)/mu_scaling = value [1/cm]
 *  86   int     nr_of_samples;
 *  90   int     nr_of_projections;
 *  94   int     scandist_um;
 *  98   int     scanner_type;
 *  102  int     sampletime_us;
 *  106  int     index_measurement;
 *  110  int     site;               // Coded value
 *  114  int     reference_line_um;
 *  120  int     recon_alg;          // Coded value
 *  124  char    name[40];           // char is possibly only 1 Byte
 *       int     energy;             // V
 *       int     intensity;          // uA
 *       int     fill[83];
 *---------------------------------------------
 *       int     data_offset;        // in 512-byte-blocks
 * } ima_data_type, *ima_data_typeP;
 *
 * The first 16 bytes are the string 'CTDATA-HEADER_V1', used to identify the data type.
 * The 'int' values are all 4-byte integers.
 *
 * dimx_p is the dimension in pixels, dimx_um the dimension in microns.
 * dimx_p is at byte-offset 40, dimy_p at 44, dimz_p (number of slices) at 48.
 *
 * The microCT calculates x-ray linear attenuation values. These float values are scaled
 * with 'mu_scaling' (e.g., 4096) to get the signed 2-byte integers stored in the .isq file.
 *
 * Example: Pixel value 8192 corresponds to lin. att. coeff. of 2.0 [1/cm] (8192/4096)
 *
 * The data section follows the header and contains 2-byte signed short integers,
 * starting from the top-left pixel of slice 1, proceeding left to right by line,
 * until the last pixel of the last slice in the lower right.
 */
