/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.qlf;

/**
 * Gaussian elimination solver for computing barycentric coordinates.
 *
 * This class solves a system of linear equations to determine the weights
 * (barycentric coordinates) of a point within a triangle defined by three
 * corner points.
 */
public class Gauss {

    float[][] matrix = new float[3][4];
    float[] coeffs = new float[3];

    /**
     * Constructs a new Gauss object for the given triangle corners.
     *
     * @param x1 the X-coordinate of the first corner
     * @param y1 the Y-coordinate of the first corner
     * @param x2 the X-coordinate of the second corner
     * @param y2 the Y-coordinate of the second corner
     * @param x3 the X-coordinate of the third corner
     * @param y3 the Y-coordinate of the third corner
     */
    Gauss(int x1, int y1, int x2, int y2, int x3, int y3) {

        matrix[0][0] = x1;      // X of first corner
        matrix[0][1] = x2;      // X of second corner
        matrix[0][2] = x3;      // X of third corner
        matrix[0][3] = -1.0f;   // X of point, to be set in solve(xP, yP)

        matrix[1][0] = y1;      // Y of first corner
        matrix[1][1] = y2;      // Y of second corner
        matrix[1][2] = y3;      // Y of third corner
        matrix[1][3] = -1.0f;   // Y of point, to be set in solve(xP, yP)

        matrix[2][0] = 1.0f;    // c1 + c2 + c3 = 1 (point is in convex hull)
        matrix[2][1] = 1.0f;
        matrix[2][2] = 1.0f;
        matrix[2][3] = 1.0f;

        computeStairs();
    }

    /**
     * Computes the staircase (row echelon) form of the matrix.
     * Does not initialize the right-hand side.
     */
    private void computeStairs() {

        float currentCoeff;
        int j, k;

        for (int i = 0; i < 2; i++) { // i is column number

            for (j = (i + 1); j < 3; j++) { // j is row number

                currentCoeff = matrix[j][i] / matrix[i][i];

                // Initialize coefficients
                if (i == 0) { // first row's coefficients
                    coeffs[j - 1] = currentCoeff;
                } else { // second row's coefficient
                    coeffs[2] = currentCoeff;
                }

                // Compute the left part of the matrix
                for (k = 0; k < 3; k++) { // subtract lines
                    matrix[j][k] = (matrix[j][k] - (currentCoeff * matrix[i][k]));
                }
            }
        }
    }

    /**
     * Computes the barycentric coordinates c1, c2, c3 and overwrites the
     * right-hand side of the matrix.
     *
     * @param xP the X-coordinate of a point inside the triangle
     * @param yP the Y-coordinate of a point inside the triangle
     * @return the weights of the three corner vectors that construct the point (xP, yP)
     */
    float[] solve(int xP, int yP) {

        matrix[0][3] = xP;
        matrix[1][3] = (yP - (xP * coeffs[0]));
        matrix[2][3] = (1.0f - (xP * coeffs[1]) - (matrix[1][3] * coeffs[2]));

        float[] c = new float[3];
        c[2] = matrix[2][3] / matrix[2][2];
        c[1] = ((matrix[1][3] - (c[2] * matrix[1][2])) / matrix[1][1]);
        c[0] = ((matrix[0][3] - ((c[2] * matrix[0][2]) + (c[1] * matrix[0][1]))) / matrix[0][0]);
        return c;
    }

    /**
     * Prints the current state of the matrix to standard output.
     */
    void printMatrix() {
        System.out.println(matrix[0][0] + "*C1 + " + matrix[0][1] + "*C2 + " + matrix[0][2] + "*C3 = " + matrix[0][3]);
        System.out.println(matrix[1][0] + "*C1 + " + matrix[1][1] + "*C2 + " + matrix[1][2] + "*C3 = " + matrix[1][3]);
        System.out.println(matrix[2][0] + "*C1 + " + matrix[2][1] + "*C2 + " + matrix[2][2] + "*C3 = " + matrix[2][3]);
    }

    /**
     * Test method for validating the Gaussian elimination solver.
     */
    public static void main(String argv[]) {

        Gauss g = new Gauss(1, 1, 3, 1, 1, 3);
        // Gauss g = new Gauss(12, 2, 14, 2, 12, 4);
        // Gauss g = new Gauss(45, 50, 321, 38, 124, 400);

        float[] c = g.solve(2, 2);
        // float[] c = g.solve(13, 3);
        // float[] c = g.solve(150, 150);

        System.out.println("\nmatrix in stairform:");
        g.printMatrix();

        System.out.println("\nResult of (2/2):\nC1=" + c[0] + "   C2=" + c[1] + "   C3=" + c[2]);
    }
}
