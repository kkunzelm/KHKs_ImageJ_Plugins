/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: MIT
 */




import ij.plugin.filter.PlugInFilter;
import java.io.*;
import ij.*;
import ij.io.*;
import ij.process.*;

/**
 * VIFF (Khoros Visualization Image File Format) Writer for ImageJ.
 *
 * Writes 32-bit float images to VIFF format with 1024-byte header.
 *
 * VIFF Header Structure (1024 bytes):
 *   Byte 0:     FileId (0xAB = Khoros file)
 *   Byte 1:     FileType (0x01 = VIFF)
 *   Byte 4:     MachineDep (0x02 = big-endian, 0x08 = little-endian)
 *   Byte 520-523: NumberOfRows
 *   Byte 524-527: NumberOfColumns
 *   Byte 540-543: XPixelSize (in meters)
 *   Byte 544-547: YPixelSize (in meters)
 *   Byte 564:    DataStorageType (0x05 = float)
 *
 * Note: Java uses signed bytes (-128 to 127), so values >= 128 require
 * conversion to int for proper handling of unsigned byte range (0-255).
 */


public class ViffWriter_ implements PlugInFilter {

    static ImagePlus imp;

    private FileInfo fi;
    private String name;
    private String directory;

    private boolean showProgressBar = true;

    public int setup(String arg, ImagePlus imp) {

        return DOES_32;
    }

    public void run(ImageProcessor ip) {
        imp = WindowManager.getCurrentImage();
        fi = imp.getFileInfo();
        //}

        /** Save the image or stack as raw data using a save file
        dialog. Returns false if the user selects cancel. */
        // public boolean saveAsRaw() {
        String path = getPath("Raw", ".xv");
        saveAsRaw(path);

    }

    private void showProgress(double progress) {
        if (showProgressBar) {
            IJ.showProgress(progress);
        }
    }

    String getPath(String type, String extension) {
        name = imp.getTitle();
        SaveDialog sd = new SaveDialog("Save as " + type, name, extension);
        name = sd.getFileName();
        if (name == null) {
            return null;
        }
        directory = sd.getDirectory();
        imp.startTiming();
        String path = directory + name;
        return path;
    }

    /** Save the image as raw data using the specified path. */
    /** Save the image as raw data using the specified path. */
    public boolean saveAsRaw(String path) {
        fi.nImages = 1;
        boolean signed16Bit = false;
        short[] pixels = null;
        int n = 0;
        try {
            signed16Bit = imp.getCalibration().isSigned16Bit();
            if (signed16Bit) {
                pixels = (short[])imp.getProcessor().getPixels();
                n = imp.getWidth() * imp.getHeight();
                for (int i = 0; i < n; i++) {
                    pixels[i] = (short)(pixels[i] - 32768);
                }
            }
            // BufferedOutputStream improves performance by buffering write operations
            OutputStream out = new BufferedOutputStream(new FileOutputStream(path));
            khWrite(out);
            out.close();
        } catch (IOException e) {
            //showErrorMessage(e);
            return false;
        }
        if (signed16Bit) {
            for (int i = 0; i < n; i++) {
                pixels[i] = (short)(pixels[i] + 32768);
            }
        }
        updateImp(fi, fi.RAW);
        return true;
    }

    private void updateImp(FileInfo fi, int fileFormat) {
        imp.changes = false;
        if (name != null) {
            fi.fileFormat = fileFormat;
            fi.fileName = name;
            fi.directory = directory;

            fi.description = null;
            imp.setTitle(name);
            imp.setFileInfo(fi);
        }
    }

    void khWriteFloatImage(OutputStream out, float[] pixels)  throws IOException {
        int bytesWritten = 0;
        int size = fi.width * fi.height * 4;
        int count = 8192;
        byte[] buffer = new byte[count];
        byte[] header = new byte[1024];
        byte[] b = new byte[4];
        int tmp;
        boolean java2 = IJ.isJava2();

        // Initialize and write VIFF header

        for (int kh = 0; kh < 1024; kh++) {
            header[kh] = (byte)0;
        }

        header[0] = -43;



        /**
           Convert a float to an array of bytes
           */
        // starting at decimal 520: NumberOfRows and NumberOfColumns (4 Bytes each)
        floatToBytes(fi.height);

        header[520] = b[0];
        header[521] = b[1];
        header[522] = b[2];
        header[523] = b[3];

        floatToBytes(fi.width);

        header[524] = b[0];
        header[525] = b[1];
        header[526] = b[2];
        header[527] = b[3];

        // starting at decimal 544: xPixelSize 4 Bytes, then yPixelSize 4 Bytes
        floatToBytes(fi.height);

        header[520] = b[0];
        header[521] = b[1];
        header[522] = b[2];
        header[523] = b[3];

        floatToBytes(fi.width);

        header[524] = b[0];
        header[525] = b[1];
        header[526] = b[2];
        header[527] = b[3];


        double pixelWidth = fi.pixelWidth / 1E6;
        double pixelHeight = fi.pixelHeight / 1E6;

        float pW = (float) pixelWidth;
        float pH = (float) pixelHeight;

        floatToBytes(pW);

        header[544] = b[0];
        header[545] = b[1];
        header[546] = b[2];
        header[547] = b[3];

        floatToBytes(pH);

        header[548] = b[0];
        header[549] = b[1];
        header[550] = b[2];
        header[551] = b[3];

        // fi.unit ="micrometer";


        out.write(header, 0, 1024);

        while (bytesWritten < size) {
            if ((bytesWritten + count) > size) {
                count = size - bytesWritten;
            }
            int j = bytesWritten / 4;
            if (fi.intelByteOrder)
                for (int i = 0; i < count; i += 4) {
                    if (java2) {
                        tmp = Float.floatToRawIntBits(pixels[j]);
                    } else {
                        tmp = Float.floatToIntBits(pixels[j]);
                    }
                    buffer[i]   = (byte)tmp;
                    buffer[i + 1] = (byte)(tmp >> 8);
                    buffer[i + 2] = (byte)(tmp >> 16);
                    buffer[i + 3] = (byte)(tmp >> 24);
                    j++;
                } else
                for (int i = 0; i < count; i += 4) {
                    if (java2) {
                        tmp = Float.floatToRawIntBits(pixels[j]);
                    } else {
                        tmp = Float.floatToIntBits(pixels[j]);
                    }
                    buffer[i]   = (byte)(tmp >> 24);
                    buffer[i + 1] = (byte)(tmp >> 16);
                    buffer[i + 2] = (byte)(tmp >> 8);
                    buffer[i + 3] = (byte)tmp;
                    j++;
                }
            out.write(buffer, 0, count);
            bytesWritten += count;
            showProgress((double)bytesWritten / size);
        }
    }
    /** Writes the image to the specified OutputStream.
    The OutputStream is not closed. The fi.pixels field
    must contain the image data. If fi.nImages>1
    then fi.pixels must be a 2D array, for example an
    array of images returned by ImageStack.getImageArray()).
    The fi.offset field is ignored. */
    public void khWrite(OutputStream out) throws IOException {
        if (fi.pixels == null) {
            throw new IOException("ImageWriter: fi.pixels==null");
        }
        if (fi.nImages > 1 && !(fi.pixels instanceof Object[])) {
            throw new IOException("ImageWriter: fi.pixels not a stack");
        }

        khWriteFloatImage(out, (float[])fi.pixels);

    }

    /**
    Convert an integer to an array of bytes
    */
    public byte[] intToBytes(int i) {
        byte b[] = {(byte)(i >> 0), (byte)(i >> 8), (byte)(i >> 16), (byte)(i >> 24)};
        return b;
    }

    /** Tools from the internet: not all are needed here:
     *
        Convert an array of bytes to an integer
    */
    public int bytesToInt(byte[] b) {
        int i = ((b[0] & 0xff) << 0) + ((b[1] & 0xff) << 8) + ((b[2] & 0xff) << 16) + ((b[3] & 0xff) << 24);
        return i;
    }

    /**
        Convert a float to an array of bytes
    */
    public byte[] floatToBytes(float f) {
        int i = Float.floatToIntBits(f);
        return intToBytes(i);
    }

    /**
        Convert an array of bytes to a float
    */
    public float bytesToFloat(byte[] b) {
        int i = bytesToInt(b);
        float f = Float.intBitsToFloat(i);
        return f;
    }


}