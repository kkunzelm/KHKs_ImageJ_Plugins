/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

/**
 * Utility class for 4x4 transformation matrix operations.
 *
 * <p>Provides methods to extract translation, rotation, and Euler angles
 * from homogeneous transformation matrices used in 3D registration.
 *
 * <p>The transformation matrix format is:
 * <pre>
 *     | R11 R12 R13 Tx |
 * T = | R21 R22 R23 Ty |
 *     | R31 R32 R33 Tz |
 *     |  0   0   0   1 |
 * </pre>
 *
 * @author Karl-Heinz Kunzelmann
 */
public final class TransformationUtils {

    private TransformationUtils() {
        // Utility class - prevent instantiation
    }

    /**
     * Extracts Euler angles (roll, pitch, yaw) from a 3x3 rotation matrix.
     * Uses the ZYX convention (yaw-pitch-roll, aerospace convention).
     *
     * <p>The ZYX convention applies rotations in order: Z (yaw), then Y (pitch), then X (roll).
     * This is also known as Tait-Bryan angles.
     *
     * <p>Note: This extraction has a singularity when pitch = ±90°. Near these values,
     * roll and yaw become ambiguous (gimbal lock).
     *
     * @param rotMatrix 3x3 rotation matrix
     * @return array of {roll, pitch, yaw} in degrees
     *         roll = rotation around X axis
     *         pitch = rotation around Y axis
     *         yaw = rotation around Z axis
     */
    public static double[] extractEulerAnglesZYX(double[][] rotMatrix) {
        double roll, pitch, yaw;

        // From 3x3 rotation matrix R with ZYX convention:
        // R = Rz(yaw) * Ry(pitch) * Rx(roll)
        //
        // R = | cos(y)cos(p)   cos(y)sin(p)sin(r)-sin(y)cos(r)   cos(y)sin(p)cos(r)+sin(y)sin(r) |
        //     | sin(y)cos(p)   sin(y)sin(p)sin(r)+cos(y)cos(r)   sin(y)sin(p)cos(r)-cos(y)sin(r) |
        //     | -sin(p)        cos(p)sin(r)                       cos(p)cos(r)                    |
        //
        // From this, we can extract:
        // pitch = -asin(R[2][0])
        // roll = atan2(R[2][1], R[2][2])
        // yaw = atan2(R[1][0], R[0][0])

        // Check for gimbal lock (pitch at ±90°)
        double sinPitch = -rotMatrix[2][0];
        if (sinPitch > 0.99999) {
            // Pitch = +90°, gimbal lock
            pitch = Math.PI / 2;
            roll = 0;
            yaw = Math.atan2(-rotMatrix[0][1], rotMatrix[1][1]);
        } else if (sinPitch < -0.99999) {
            // Pitch = -90°, gimbal lock
            pitch = -Math.PI / 2;
            roll = 0;
            yaw = Math.atan2(-rotMatrix[0][1], rotMatrix[1][1]);
        } else {
            pitch = Math.asin(sinPitch);
            roll = Math.atan2(rotMatrix[2][1], rotMatrix[2][2]);
            yaw = Math.atan2(rotMatrix[1][0], rotMatrix[0][0]);
        }

        // Convert to degrees
        return new double[] {
            Math.toDegrees(roll),
            Math.toDegrees(pitch),
            Math.toDegrees(yaw)
        };
    }

    /**
     * Extracts Euler angles from a 4x4 transformation matrix.
     * Convenience method that extracts the rotation part and delegates to
     * {@link #extractEulerAnglesZYX(double[][])}.
     *
     * @param matrix4x4 4x4 homogeneous transformation matrix
     * @return array of {roll, pitch, yaw} in degrees
     */
    public static double[] extractEulerAngles(double[][] matrix4x4) {
        double[][] rotMatrix = extractRotation(matrix4x4);
        return extractEulerAnglesZYX(rotMatrix);
    }

    /**
     * Extracts the translation vector from a 4x4 transformation matrix.
     *
     * @param matrix4x4 4x4 homogeneous transformation matrix
     * @return array of {tx, ty, tz}
     */
    public static double[] extractTranslation(double[][] matrix4x4) {
        return new double[] {
            matrix4x4[0][3],
            matrix4x4[1][3],
            matrix4x4[2][3]
        };
    }

    /**
     * Extracts the 3x3 rotation matrix from a 4x4 transformation matrix.
     *
     * @param matrix4x4 4x4 homogeneous transformation matrix
     * @return 3x3 rotation matrix (new array)
     */
    public static double[][] extractRotation(double[][] matrix4x4) {
        double[][] rotation = new double[3][3];
        for (int i = 0; i < 3; i++) {
            System.arraycopy(matrix4x4[i], 0, rotation[i], 0, 3);
        }
        return rotation;
    }

    /**
     * Creates a deep copy of a 2D matrix.
     *
     * @param src source matrix
     * @return new matrix with copied values
     */
    public static double[][] copyMatrix(double[][] src) {
        if (src == null) {
            return null;
        }
        double[][] copy = new double[src.length][];
        for (int i = 0; i < src.length; i++) {
            copy[i] = src[i].clone();
        }
        return copy;
    }

    /**
     * Creates a 4x4 identity matrix.
     *
     * @return new 4x4 identity matrix
     */
    public static double[][] identityMatrix() {
        return new double[][] {
            {1, 0, 0, 0},
            {0, 1, 0, 0},
            {0, 0, 1, 0},
            {0, 0, 0, 1}
        };
    }

    /**
     * Creates a 4x4 transformation matrix from rotation and translation.
     *
     * @param rotation 3x3 rotation matrix
     * @param translation array of {tx, ty, tz}
     * @return 4x4 homogeneous transformation matrix
     */
    public static double[][] composeMatrix(double[][] rotation, double[] translation) {
        double[][] matrix = new double[4][4];

        // Copy rotation part
        for (int i = 0; i < 3; i++) {
            System.arraycopy(rotation[i], 0, matrix[i], 0, 3);
        }

        // Set translation part
        matrix[0][3] = translation[0];
        matrix[1][3] = translation[1];
        matrix[2][3] = translation[2];

        // Set homogeneous row
        matrix[3][0] = 0;
        matrix[3][1] = 0;
        matrix[3][2] = 0;
        matrix[3][3] = 1;

        return matrix;
    }

    /**
     * Formats a transformation matrix as a multi-line string.
     *
     * @param matrix 4x4 transformation matrix
     * @return formatted string representation
     */
    public static String matrixToString(double[][] matrix) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            sb.append(String.format("| %9.6f %9.6f %9.6f %9.6f |%n",
                matrix[i][0], matrix[i][1], matrix[i][2], matrix[i][3]));
        }
        return sb.toString();
    }
}
