/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

/**
 * Container for 3D registration results.
 *
 * <p>Holds the transformation matrix and derived parameters
 * (translation, Euler angles) as well as quality metrics from ICP.
 *
 * <p>Example usage:
 * <pre>{@code
 * RegistrationResult result = plugin.performRegistration(...);
 * if (result.isSuccess()) {
 *     double[] translation = result.getTranslation();
 *     double[] angles = result.getEulerAngles();
 *     System.out.printf("Moved: X=%.3f Y=%.3f Z=%.3f%n",
 *         translation[0], translation[1], translation[2]);
 * } else {
 *     System.err.println("Registration failed: " + result.getErrorMessage());
 * }
 * }</pre>
 *
 * @author Karl-Heinz Kunzelmann
 */
public class RegistrationResult {

    private final double[][] transformationMatrix;
    private final double[] translation;
    private final double[] eulerAngles;
    private final int icpSteps;
    private final double finalError;
    private final int validPoints;
    private final boolean success;
    private final String errorMessage;

    /**
     * Private constructor - use static factory methods.
     */
    private RegistrationResult(double[][] transformationMatrix,
                               double[] translation,
                               double[] eulerAngles,
                               int icpSteps,
                               double finalError,
                               int validPoints,
                               boolean success,
                               String errorMessage) {
        this.transformationMatrix = transformationMatrix;
        this.translation = translation;
        this.eulerAngles = eulerAngles;
        this.icpSteps = icpSteps;
        this.finalError = finalError;
        this.validPoints = validPoints;
        this.success = success;
        this.errorMessage = errorMessage;
    }

    /**
     * Creates a successful registration result.
     *
     * @param transformationMatrix 4x4 transformation matrix
     * @param icpSteps number of ICP iterations performed
     * @param finalError final mean squared error
     * @param validPoints number of valid point pairs used
     * @return new RegistrationResult instance
     */
    public static RegistrationResult success(double[][] transformationMatrix,
                                              int icpSteps,
                                              double finalError,
                                              int validPoints) {
        double[] translation = TransformationUtils.extractTranslation(transformationMatrix);
        double[] eulerAngles = TransformationUtils.extractEulerAngles(transformationMatrix);

        return new RegistrationResult(
            TransformationUtils.copyMatrix(transformationMatrix),
            translation,
            eulerAngles,
            icpSteps,
            finalError,
            validPoints,
            true,
            null
        );
    }

    /**
     * Creates a failed registration result.
     *
     * @param errorMessage description of what went wrong
     * @return new RegistrationResult instance representing failure
     */
    public static RegistrationResult failure(String errorMessage) {
        return new RegistrationResult(
            null,
            null,
            null,
            0,
            Double.NaN,
            0,
            false,
            errorMessage
        );
    }

    /**
     * Returns whether the registration was successful.
     *
     * @return true if registration completed successfully
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * Returns the error message if registration failed.
     *
     * @return error message, or null if successful
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Returns the 4x4 transformation matrix.
     * The matrix is in homogeneous coordinates:
     * <pre>
     *     | R11 R12 R13 Tx |
     * T = | R21 R22 R23 Ty |
     *     | R31 R32 R33 Tz |
     *     |  0   0   0   1 |
     * </pre>
     *
     * @return copy of the transformation matrix, or null if failed
     */
    public double[][] getTransformationMatrix() {
        return transformationMatrix != null
            ? TransformationUtils.copyMatrix(transformationMatrix)
            : null;
    }

    /**
     * Returns the translation vector.
     *
     * @return array of {tx, ty, tz}, or null if failed
     */
    public double[] getTranslation() {
        return translation != null ? translation.clone() : null;
    }

    /**
     * Returns the Euler angles in degrees.
     * Uses ZYX convention (yaw-pitch-roll, aerospace convention).
     *
     * @return array of {Rx, Ry, Rz} in degrees, or null if failed
     *         Rx = rotation around X axis (roll)
     *         Ry = rotation around Y axis (pitch)
     *         Rz = rotation around Z axis (yaw)
     */
    public double[] getEulerAngles() {
        return eulerAngles != null ? eulerAngles.clone() : null;
    }

    /**
     * Returns the number of ICP iterations performed.
     *
     * @return number of ICP steps
     */
    public int getIcpSteps() {
        return icpSteps;
    }

    /**
     * Returns the final mean squared error.
     *
     * @return final error value
     */
    public double getFinalError() {
        return finalError;
    }

    /**
     * Returns the number of valid point pairs used in the final iteration.
     *
     * @return number of valid points
     */
    public int getValidPoints() {
        return validPoints;
    }

    @Override
    public String toString() {
        if (!success) {
            return "RegistrationResult[FAILED: " + errorMessage + "]";
        }

        StringBuilder sb = new StringBuilder("RegistrationResult[\n");
        sb.append(String.format("  Translation: X=%.4f, Y=%.4f, Z=%.4f%n",
            translation[0], translation[1], translation[2]));
        sb.append(String.format("  Rotation (deg): Rx=%.4f, Ry=%.4f, Rz=%.4f%n",
            eulerAngles[0], eulerAngles[1], eulerAngles[2]));
        sb.append(String.format("  ICP Steps: %d%n", icpSteps));
        sb.append(String.format("  Final Error: %.6f%n", finalError));
        sb.append(String.format("  Valid Points: %d%n", validPoints));
        sb.append("]");
        return sb.toString();
    }
}
