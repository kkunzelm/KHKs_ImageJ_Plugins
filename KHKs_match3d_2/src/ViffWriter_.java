/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

import ij.*;
import ij.io.*;
import ij.plugin.filter.PlugInFilter;
import ij.process.*;

import java.io.*;

/**
 * VIFF (Khoros Visualization Image File Format) Writer for ImageJ.
 *
 * <p>Writes 32-bit float images to VIFF format with a 1024-byte header.
 *
 * <h3>VIFF Header Structure (1024 bytes)</h3>
 * <ul>
 *   <li>Byte 0: FileId (0xAB = Khoros file, written as -43 in signed byte)</li>
 *   <li>Byte 1: FileType (0x01 = VIFF)</li>
 *   <li>Byte 4: MachineDep (0x02 = big-endian, 0x08 = little-endian)</li>
 *   <li>Bytes 520-523: NumberOfRows (4 bytes, int)</li>
 *   <li>Bytes 524-527: NumberOfColumns (4 bytes, int)</li>
 *   <li>Bytes 544-547: XPixelSize in meters (4 bytes, float)</li>
 *   <li>Bytes 548-551: YPixelSize in meters (4 bytes, float)</li>
 *   <li>Byte 564: DataStorageType (0x05 = float)</li>
 * </ul>
 *
 * <p>Note: Java uses signed bytes (-128 to 127), so the Khoros file ID 0xAB
 * is written as -43 (the signed equivalent).
 */
public class ViffWriter_ implements PlugInFilter {

    /** VIFF header size in bytes. */
    private static final int HEADER_SIZE = 1024;

    /** Khoros file identifier (0xAB as signed byte). */
    private static final byte KHOROS_FILE_ID = (byte) 0xAB;

    /** Buffer size for writing pixel data. */
    private static final int BUFFER_SIZE = 8192;

    private ImagePlus imp;
    private FileInfo fi;
    private String name;
    private String directory;
    private boolean showProgressBar = true;

    @Override
    public int setup(String arg, ImagePlus imp) {
        return DOES_32;
    }

    @Override
    public void run(ImageProcessor ip) {
        imp = WindowManager.getCurrentImage();
        fi = imp.getFileInfo();

        String path = getPath("Raw", ".xv");
        if (path != null) {
            saveAsRaw(path);
        }
    }

    /**
     * Prompts user for save location and returns the path.
     *
     * @param type file type description
     * @param extension file extension
     * @return full path to save file, or null if canceled
     */
    private String getPath(String type, String extension) {
        name = imp.getTitle();
        SaveDialog sd = new SaveDialog("Save as " + type, name, extension);
        name = sd.getFileName();
        if (name == null) {
            return null;
        }
        directory = sd.getDirectory();
        imp.startTiming();
        return directory + name;
    }

    /**
     * Saves the image as raw VIFF data to the specified path.
     *
     * @param path the file path to save to
     * @return true if successful, false on error
     */
    public boolean saveAsRaw(String path) {
        fi.nImages = 1;
        boolean signed16Bit = false;
        short[] pixels = null;
        int n = 0;

        try {
            signed16Bit = imp.getCalibration().isSigned16Bit();
            if (signed16Bit) {
                pixels = (short[]) imp.getProcessor().getPixels();
                n = imp.getWidth() * imp.getHeight();
                for (int i = 0; i < n; i++) {
                    pixels[i] = (short) (pixels[i] - 32768);
                }
            }

            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(path))) {
                writeViff(out);
            }
        } catch (IOException e) {
            IJ.error("ViffWriter", "Error writing file: " + e.getMessage());
            return false;
        } finally {
            // Restore signed 16-bit pixels if modified
            if (signed16Bit && pixels != null) {
                for (int i = 0; i < n; i++) {
                    pixels[i] = (short) (pixels[i] + 32768);
                }
            }
        }

        updateImp(fi, FileInfo.RAW);
        return true;
    }

    /**
     * Updates the ImagePlus with new file information after saving.
     */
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

    /**
     * Writes the image in VIFF format to the output stream.
     *
     * @param out the output stream (not closed by this method)
     * @throws IOException if writing fails
     */
    public void writeViff(OutputStream out) throws IOException {
        if (fi.pixels == null) {
            throw new IOException("ViffWriter: fi.pixels is null");
        }
        if (fi.nImages > 1 && !(fi.pixels instanceof Object[])) {
            throw new IOException("ViffWriter: fi.pixels is not a stack");
        }

        writeViffFloatImage(out, (float[]) fi.pixels);
    }

    /**
     * Writes a float image with VIFF header to the output stream.
     */
    private void writeViffFloatImage(OutputStream out, float[] pixels) throws IOException {
        // Build and write header
        byte[] header = buildViffHeader();
        out.write(header);

        // Write pixel data
        writePixelData(out, pixels);
    }

    /**
     * Builds the 1024-byte VIFF header.
     */
    private byte[] buildViffHeader() {
        byte[] header = new byte[HEADER_SIZE];

        // File identifier
        header[0] = KHOROS_FILE_ID;

        // Number of rows (bytes 520-523)
        writeIntToBytes(header, 520, fi.height);

        // Number of columns (bytes 524-527)
        writeIntToBytes(header, 524, fi.width);

        // Pixel sizes in meters (ImageJ uses micrometers, convert to meters)
        float pixelWidthMeters = (float) (fi.pixelWidth / 1E6);
        float pixelHeightMeters = (float) (fi.pixelHeight / 1E6);

        // X pixel size (bytes 544-547)
        writeFloatToBytes(header, 544, pixelWidthMeters);

        // Y pixel size (bytes 548-551)
        writeFloatToBytes(header, 548, pixelHeightMeters);

        return header;
    }

    /**
     * Writes pixel data to the output stream with progress reporting.
     */
    private void writePixelData(OutputStream out, float[] pixels) throws IOException {
        int totalBytes = fi.width * fi.height * 4;
        byte[] buffer = new byte[BUFFER_SIZE];
        int bytesWritten = 0;

        while (bytesWritten < totalBytes) {
            int count = Math.min(BUFFER_SIZE, totalBytes - bytesWritten);
            int pixelIndex = bytesWritten / 4;

            // Convert floats to bytes
            for (int i = 0; i < count; i += 4) {
                int bits = Float.floatToRawIntBits(pixels[pixelIndex++]);
                if (fi.intelByteOrder) {
                    // Little-endian
                    buffer[i] = (byte) bits;
                    buffer[i + 1] = (byte) (bits >> 8);
                    buffer[i + 2] = (byte) (bits >> 16);
                    buffer[i + 3] = (byte) (bits >> 24);
                } else {
                    // Big-endian
                    buffer[i] = (byte) (bits >> 24);
                    buffer[i + 1] = (byte) (bits >> 16);
                    buffer[i + 2] = (byte) (bits >> 8);
                    buffer[i + 3] = (byte) bits;
                }
            }

            out.write(buffer, 0, count);
            bytesWritten += count;
            showProgress((double) bytesWritten / totalBytes);
        }
    }

    /**
     * Writes an integer to a byte array at the specified offset (big-endian).
     */
    private void writeIntToBytes(byte[] array, int offset, int value) {
        array[offset] = (byte) (value >> 24);
        array[offset + 1] = (byte) (value >> 16);
        array[offset + 2] = (byte) (value >> 8);
        array[offset + 3] = (byte) value;
    }

    /**
     * Writes a float to a byte array at the specified offset (big-endian).
     */
    private void writeFloatToBytes(byte[] array, int offset, float value) {
        int bits = Float.floatToIntBits(value);
        writeIntToBytes(array, offset, bits);
    }

    private void showProgress(double progress) {
        if (showProgressBar) {
            IJ.showProgress(progress);
        }
    }
}
