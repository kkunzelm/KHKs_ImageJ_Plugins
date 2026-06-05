/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

import ij.IJ;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringTokenizer;
import javax.swing.JFileChooser;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Utility class for reading and writing 4x4 transformation matrices.
 * Supports tab, comma, and space delimited formats.
 *
 * Based on TransformJ matrix I/O functionality.
 */
public final class MatrixIO {

    private static final int MATRIX_SIZE = 4;
    private static final double CHOP_LIMIT = 1.0E-12;
    private static final double SCIENTIFIC_NOTATION_LOWER = 1.0E-10;
    private static final double SCIENTIFIC_NOTATION_UPPER = 1.0E7;

    // Prevent instantiation
    private MatrixIO() {}

    /**
     * Opens a file chooser dialog and writes the transformation matrix to the selected file.
     *
     * @param matrix 4x4 transformation matrix to write
     * @throws IllegalArgumentException if writing fails
     */
    public static void writeWithDialog(double[][] matrix) {
        setSystemLookAndFeel();

        JFileChooser saveDialog = new JFileChooser();
        FileNameExtensionFilter txtFilter = new FileNameExtensionFilter("Text File (*.txt)", "txt");
        saveDialog.addChoosableFileFilter(txtFilter);
        saveDialog.setFileFilter(txtFilter);

        int result = saveDialog.showSaveDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            String filename = saveDialog.getSelectedFile().getAbsolutePath();
            write(matrix, filename);
        }
    }

    /**
     * Writes a 4x4 transformation matrix to a file.
     *
     * @param matrix 4x4 transformation matrix
     * @param filename path to output file
     * @throws IllegalArgumentException if writing fails
     */
    public static void write(double[][] matrix, String filename) {
        if (matrix == null || matrix.length != MATRIX_SIZE) {
            throw new IllegalArgumentException("Matrix must be 4x4");
        }

        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < MATRIX_SIZE; row++) {
            for (int col = 0; col < MATRIX_SIZE; col++) {
                sb.append(formatDouble(matrix[row][col]));
                if (col < MATRIX_SIZE - 1) {
                    sb.append("\t");
                }
            }
            sb.append("\n");
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filename))) {
            bw.write(sb.toString());
        } catch (IOException e) {
            throw new IllegalArgumentException("Error writing to " + filename + ": " + e.getMessage());
        }
    }

    /**
     * Reads a 4x4 transformation matrix from a file.
     * Supports tab, comma, and space delimited formats.
     *
     * @param filename path to input file
     * @return 4x4 transformation matrix, or null if reading fails
     */
    public static double[][] read(String filename) {
        if (filename == null || filename.isEmpty()) {
            IJ.error("Empty matrix file name");
            return null;
        }

        try {
            return load(filename);
        } catch (IllegalArgumentException e) {
            IJ.error(e.getMessage());
            return null;
        } catch (OutOfMemoryError e) {
            IJ.error("Not enough memory for this operation");
            return null;
        }
    }

    /**
     * Loads matrix from file, detecting delimiter automatically.
     */
    private static double[][] load(String filename) {
        List<String> lines = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    lines.add(line);
                }
            }
        } catch (FileNotFoundException e) {
            throw new IllegalArgumentException("Unable to find " + filename);
        } catch (IOException e) {
            throw new IllegalArgumentException("Error reading from " + filename);
        }

        if (lines.size() != MATRIX_SIZE) {
            throw new IllegalArgumentException("File " + filename + " does not contain a 4x4 matrix");
        }

        // Auto-detect delimiter
        String delim = detectDelimiter(lines.get(0));

        double[][] matrix = new double[MATRIX_SIZE][MATRIX_SIZE];
        for (int row = 0; row < MATRIX_SIZE; row++) {
            StringTokenizer st = new StringTokenizer(lines.get(row), delim);
            if (st.countTokens() != MATRIX_SIZE) {
                throw new IllegalArgumentException("File " + filename + " does not contain a 4x4 matrix");
            }
            for (int col = 0; col < MATRIX_SIZE; col++) {
                try {
                    matrix[row][col] = Double.parseDouble(st.nextToken());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Error reading element (" + row + "," + col + ") in " + filename);
                }
            }
        }

        return matrix;
    }

    /**
     * Detects the delimiter used in a line (tab, comma, or space).
     */
    private static String detectDelimiter(String line) {
        if (line.contains("\t")) {
            return "\t";
        }
        if (line.contains(",")) {
            return ",";
        }
        return " ";
    }

    /**
     * Formats a double value for matrix output.
     * Uses scientific notation for very small or large values.
     */
    private static String formatDouble(double d) {
        if (Double.isNaN(d)) {
            return "NaN";
        }
        if (Double.isInfinite(d)) {
            return (d < 0) ? "-Inf" : "+Inf";
        }

        // Check if it's an integer value
        long rounded = Math.round(d);
        if (rounded == d) {
            return String.valueOf(rounded);
        }

        double abs = Math.abs(d);
        if (abs < CHOP_LIMIT) {
            return "0";
        }

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        if (abs < SCIENTIFIC_NOTATION_LOWER || abs > SCIENTIFIC_NOTATION_UPPER) {
            return new DecimalFormat("0.########E0", symbols).format(d);
        } else {
            DecimalFormat ndf = new DecimalFormat("0.########", symbols);
            return ndf.format(d);
        }
    }

    /**
     * Sets the system look and feel for file dialogs.
     */
    private static void setSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Silently fall back to default L&F
        }
    }
}
