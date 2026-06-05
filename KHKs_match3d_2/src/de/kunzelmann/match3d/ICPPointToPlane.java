/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

import javax.vecmath.*;
import ij.ImagePlus;
import ij.process.ImageProcessor;

import static de.kunzelmann.match3d.RotationRepresentation.QUATERNION;

/**
 * Point-to-Plane ICP algorithm for 3D point cloud registration.
 *
 * <p>This implementation is based on Peter Neugebauer's thesis
 * "Feinjustierung von Tiefenbildern" (1991) and minimizes the sum of
 * squared distances along surface normals rather than Euclidean distances.
 *
 * <p>The algorithm uses:
 * <ul>
 *   <li>6-DOF transformation with ZYX Euler angles (α, β, γ, tx, ty, tz)</li>
 *   <li>Small-angle linearization for rotation</li>
 *   <li>Surface normals computed via central differences on the model heightmap</li>
 *   <li>Cholesky decomposition to solve the 6x6 normal equations</li>
 *   <li>Damping when angle changes exceed thresholds</li>
 * </ul>
 *
 * <p>References:
 * <ul>
 *   <li>Neugebauer (1991), "Feinjustierung von Tiefenbildern"</li>
 *   <li>Chen &amp; Medioni (1992), "Object modelling by registration of multiple range images"</li>
 *   <li>Low (2004), "Linear Least-Squares Optimization for Point-to-Plane ICP"</li>
 * </ul>
 *
 * @author Karl-Heinz Kunzelmann
 * @see ICPAlgorithm2014
 */
public class ICPPointToPlane {

    // Convergence thresholds
    private static final double RMS_THRESHOLD = 1e-6;
    private static final double RELATIVE_CHANGE_THRESHOLD = 1e-6;
    private static final int MAX_ITERATIONS = 100;

    // Damping thresholds
    private static final double ANGLE_DAMPING_THRESHOLD = Math.toRadians(10.0);  // 10 degrees
    // Translation damping is now computed relative to image size (see calculateTranslationDampingThreshold)
    private static final double TRANSLATION_DAMPING_FRACTION = 0.1;  // 10% of image diagonal
    private static final double DAMPING_FACTOR = 0.1;

    // Computed at runtime based on actual image dimensions
    private double translationDampingThreshold;

    // Current transformation state (ZYX Euler angles + translation)
    private double alpha;  // rotation around Z
    private double beta;   // rotation around Y
    private double gamma;  // rotation around X
    private double tx, ty, tz;  // translation

    // Quaternion representation (used when rotationRepresentation == QUATERNION)
    private Quat4d quaternion;

    // Rotation representation mode
    private RotationRepresentation rotationRepresentation = RotationRepresentation.EULER_ANGLES;

    // Point arrays
    private Point3d[] modelPoints;
    private Point3d[] dataPoints;

    // Model heightmap for normal computation
    private float[][] modelHeightmap;
    private int modelWidth;
    private int modelHeight;
    private double pixelSizeX;
    private double pixelSizeY;

    // Surface normals at model points
    private Vector3d[] modelNormals;

    // KD-tree for nearest neighbor search
    private KDNode modelTree;
    private Point3d modelCorner0;
    private Point3d modelCorner1;

    // Refinement parameters
    private ParameterICP parameters;

    // Statistics
    private int steps;
    private double lastRMS;
    private int lastValidPoints;

    // Working arrays
    private Point3d[] workPoints;
    private int[] corresp;
    private int[] distOrder;
    private int[] modelUnique;

    /**
     * Creates a new Point-to-Plane ICP instance.
     */
    public ICPPointToPlane() {
        this.steps = 0;
    }

    /**
     * Initializes the algorithm with point clouds and initial transformation.
     *
     * @param modelPts the model (target) point cloud
     * @param dataPts the data (source) point cloud to be transformed
     * @param modelTree KD-tree built from model points
     * @param corner0 minimum corner of model bounding box
     * @param corner1 maximum corner of model bounding box
     * @param initialRotation initial rotation matrix from pre-alignment
     * @param initialTranslation initial translation vector from pre-alignment
     * @param params ICP refinement parameters
     */
    public void init(Point3d[] modelPts, Point3d[] dataPts,
                     KDNode modelTree,
                     Point3d corner0, Point3d corner1,
                     Matrix3d initialRotation, Vector3d initialTranslation,
                     ParameterICP params) {

        this.modelPoints = modelPts;
        this.dataPoints = dataPts;
        this.modelTree = modelTree;
        this.modelCorner0 = corner0;
        this.modelCorner1 = corner1;
        this.parameters = params;
        this.rotationRepresentation = params.getRotationRepresentation();

        // Extract Euler angles from initial rotation matrix
        extractEulerAnglesZYX(initialRotation);
        this.tx = initialTranslation.x;
        this.ty = initialTranslation.y;
        this.tz = initialTranslation.z;

        // Initialize quaternion from rotation matrix if using quaternion mode
        if (rotationRepresentation == QUATERNION) {
            this.quaternion = matrixToQuaternion(initialRotation);
            System.out.println("Point-to-Plane ICP: Using QUATERNION rotation representation (exact composition)");
        } else {
            System.out.println("Point-to-Plane ICP: Using EULER ANGLES rotation representation (approximation)");
        }

        // Initialize working arrays
        this.workPoints = new Point3d[dataPts.length];
        this.corresp = new int[dataPts.length];
        this.distOrder = new int[dataPts.length];

        if (params.getRefineUnique()) {
            this.modelUnique = new int[modelPts.length];
        }

        // Initialize model normals (will be computed per-point during iteration)
        this.modelNormals = new Vector3d[modelPts.length];
        for (int i = 0; i < modelPts.length; i++) {
            modelNormals[i] = new Vector3d(0, 0, 1);  // Default to Z-up
        }
    }

    /**
     * Initializes with a heightmap image for proper normal computation.
     *
     * @param modelImage the model heightmap image
     * @param pixelSizeX pixel spacing in X direction
     * @param pixelSizeY pixel spacing in Y direction
     */
    public void setModelHeightmap(ImagePlus modelImage, double pixelSizeX, double pixelSizeY) {
        ImageProcessor ip = modelImage.getProcessor();
        this.modelWidth = ip.getWidth();
        this.modelHeight = ip.getHeight();
        this.pixelSizeX = pixelSizeX;
        this.pixelSizeY = pixelSizeY;

        // Calculate translation damping threshold based on image dimensions
        // Use a fraction of the image diagonal in physical units
        double imageDiagonalX = modelWidth * pixelSizeX;
        double imageDiagonalY = modelHeight * pixelSizeY;
        double imageDiagonal = Math.sqrt(imageDiagonalX * imageDiagonalX + imageDiagonalY * imageDiagonalY);
        this.translationDampingThreshold = TRANSLATION_DAMPING_FRACTION * imageDiagonal;

        System.out.println("Point-to-Plane ICP: Image dimensions " + modelWidth + "x" + modelHeight +
            " pixels, pixel size " + pixelSizeX + "x" + pixelSizeY +
            " (units from image calibration)");
        System.out.println("Point-to-Plane ICP: Image diagonal = " + imageDiagonal +
            ", translation damping threshold = " + translationDampingThreshold +
            " (" + (TRANSLATION_DAMPING_FRACTION * 100) + "% of diagonal)");

        // Extract heightmap
        this.modelHeightmap = new float[modelHeight][modelWidth];
        for (int row = 0; row < modelHeight; row++) {
            for (int col = 0; col < modelWidth; col++) {
                modelHeightmap[row][col] = ip.getPixelValue(col, row);
            }
        }

        // Compute normals for all model points
        computeAllNormals();
    }

    /**
     * Computes surface normals for all model points using central differences.
     */
    private void computeAllNormals() {
        if (modelHeightmap == null) {
            return;
        }

        for (int i = 0; i < modelPoints.length; i++) {
            Point3d pt = modelPoints[i];

            // Convert world coordinates to pixel coordinates
            int col = (int) Math.round(pt.x / pixelSizeX);
            int row = (int) Math.round(pt.y / pixelSizeY);

            modelNormals[i] = computeNormalAtPixel(row, col);
        }
    }

    /**
     * Computes the surface normal at a given pixel using central differences.
     *
     * <p>The gradient is computed as:
     * <pre>
     *   dz/dx = (z[row, col+1] - z[row, col-1]) / (2 * pixel_size_x)
     *   dz/dy = (z[row+1, col] - z[row-1, col]) / (2 * pixel_size_y)
     *   normal = normalize(-dz/dx, -dz/dy, 1)
     * </pre>
     *
     * @param row pixel row
     * @param col pixel column
     * @return normalized surface normal vector
     */
    private Vector3d computeNormalAtPixel(int row, int col) {
        Vector3d normal = new Vector3d(0, 0, 1);

        if (modelHeightmap == null) {
            return normal;
        }

        // Clamp to valid range
        row = Math.max(1, Math.min(row, modelHeight - 2));
        col = Math.max(1, Math.min(col, modelWidth - 2));

        // Central differences
        float zLeft = modelHeightmap[row][col - 1];
        float zRight = modelHeightmap[row][col + 1];
        float zUp = modelHeightmap[row - 1][col];
        float zDown = modelHeightmap[row + 1][col];

        // Check for NaN values
        if (Float.isNaN(zLeft) || Float.isNaN(zRight) || Float.isNaN(zUp) || Float.isNaN(zDown)) {
            return normal;
        }

        double dzdx = (zRight - zLeft) / (2.0 * pixelSizeX);
        double dzdy = (zDown - zUp) / (2.0 * pixelSizeY);

        // Normal is perpendicular to the tangent plane
        normal.set(-dzdx, -dzdy, 1.0);
        normal.normalize();

        return normal;
    }

    /**
     * Extracts ZYX Euler angles from a rotation matrix.
     *
     * <p>Rotation order: R = Rz(α) · Ry(β) · Rx(γ)
     */
    private void extractEulerAnglesZYX(Matrix3d R) {
        // Handle gimbal lock case
        double sinBeta = -R.m20;
        if (Math.abs(sinBeta) >= 0.9999) {
            // Gimbal lock
            beta = sinBeta > 0 ? Math.PI / 2 : -Math.PI / 2;
            alpha = 0;
            gamma = Math.atan2(-R.m12, R.m11);
        } else {
            beta = Math.asin(sinBeta);
            alpha = Math.atan2(R.m10, R.m00);
            gamma = Math.atan2(R.m21, R.m22);
        }
    }

    /**
     * Builds the rotation matrix from current state.
     * Uses quaternion if in quaternion mode, otherwise builds from Euler angles.
     *
     * <p>For Euler angles: R = Rz(α) · Ry(β) · Rx(γ)
     */
    private Matrix3d buildRotationMatrix() {
        if (rotationRepresentation == QUATERNION && quaternion != null) {
            return quaternionToMatrix(quaternion);
        }
        return buildRotationMatrixFromEuler();
    }

    /**
     * Builds the rotation matrix from Euler angles (ZYX convention).
     *
     * <p>R = Rz(α) · Ry(β) · Rx(γ)
     */
    private Matrix3d buildRotationMatrixFromEuler() {
        double ca = Math.cos(alpha), sa = Math.sin(alpha);
        double cb = Math.cos(beta), sb = Math.sin(beta);
        double cg = Math.cos(gamma), sg = Math.sin(gamma);

        Matrix3d R = new Matrix3d();
        R.m00 = ca * cb;
        R.m01 = ca * sb * sg - sa * cg;
        R.m02 = ca * sb * cg + sa * sg;

        R.m10 = sa * cb;
        R.m11 = sa * sb * sg + ca * cg;
        R.m12 = sa * sb * cg - ca * sg;

        R.m20 = -sb;
        R.m21 = cb * sg;
        R.m22 = cb * cg;

        return R;
    }

    /**
     * Converts a rotation matrix to a unit quaternion.
     *
     * <p>Uses Shepperd's method for numerical stability.
     *
     * @param R the rotation matrix
     * @return unit quaternion (x, y, z, w) where w is the scalar part
     */
    private Quat4d matrixToQuaternion(Matrix3d R) {
        Quat4d q = new Quat4d();

        double trace = R.m00 + R.m11 + R.m22;

        if (trace > 0) {
            double s = 0.5 / Math.sqrt(trace + 1.0);
            q.w = 0.25 / s;
            q.x = (R.m21 - R.m12) * s;
            q.y = (R.m02 - R.m20) * s;
            q.z = (R.m10 - R.m01) * s;
        } else if (R.m00 > R.m11 && R.m00 > R.m22) {
            double s = 2.0 * Math.sqrt(1.0 + R.m00 - R.m11 - R.m22);
            q.w = (R.m21 - R.m12) / s;
            q.x = 0.25 * s;
            q.y = (R.m01 + R.m10) / s;
            q.z = (R.m02 + R.m20) / s;
        } else if (R.m11 > R.m22) {
            double s = 2.0 * Math.sqrt(1.0 + R.m11 - R.m00 - R.m22);
            q.w = (R.m02 - R.m20) / s;
            q.x = (R.m01 + R.m10) / s;
            q.y = 0.25 * s;
            q.z = (R.m12 + R.m21) / s;
        } else {
            double s = 2.0 * Math.sqrt(1.0 + R.m22 - R.m00 - R.m11);
            q.w = (R.m10 - R.m01) / s;
            q.x = (R.m02 + R.m20) / s;
            q.y = (R.m12 + R.m21) / s;
            q.z = 0.25 * s;
        }

        q.normalize();
        return q;
    }

    /**
     * Converts a unit quaternion to a rotation matrix.
     *
     * @param q unit quaternion (x, y, z, w) where w is the scalar part
     * @return 3x3 rotation matrix
     */
    private Matrix3d quaternionToMatrix(Quat4d q) {
        Matrix3d R = new Matrix3d();

        double xx = q.x * q.x;
        double xy = q.x * q.y;
        double xz = q.x * q.z;
        double xw = q.x * q.w;
        double yy = q.y * q.y;
        double yz = q.y * q.z;
        double yw = q.y * q.w;
        double zz = q.z * q.z;
        double zw = q.z * q.w;

        R.m00 = 1 - 2 * (yy + zz);
        R.m01 = 2 * (xy - zw);
        R.m02 = 2 * (xz + yw);

        R.m10 = 2 * (xy + zw);
        R.m11 = 1 - 2 * (xx + zz);
        R.m12 = 2 * (yz - xw);

        R.m20 = 2 * (xz - yw);
        R.m21 = 2 * (yz + xw);
        R.m22 = 1 - 2 * (xx + yy);

        return R;
    }

    /**
     * Creates an incremental rotation quaternion from axis-angle representation.
     *
     * <p>The delta vector [δrx, δry, δrz] represents small rotations around
     * the X, Y, Z axes respectively. This is converted to an axis-angle
     * representation and then to a quaternion.
     *
     * @param delta rotation increments [δrx, δry, δrz] in radians
     * @return incremental rotation as unit quaternion
     */
    private Quat4d axisAngleToQuaternion(double[] delta) {
        double rx = delta[0];
        double ry = delta[1];
        double rz = delta[2];

        double angle = Math.sqrt(rx * rx + ry * ry + rz * rz);

        Quat4d q = new Quat4d();
        if (angle < 1e-10) {
            // Near-zero rotation: use identity quaternion
            q.set(0, 0, 0, 1);
        } else {
            double halfAngle = angle / 2.0;
            double sinHalf = Math.sin(halfAngle);
            double cosHalf = Math.cos(halfAngle);

            // Normalize axis and scale by sin(angle/2)
            double scale = sinHalf / angle;
            q.x = rx * scale;
            q.y = ry * scale;
            q.z = rz * scale;
            q.w = cosHalf;
        }

        q.normalize();
        return q;
    }

    /**
     * Composes two quaternion rotations: result = q1 * q2.
     *
     * <p>This represents applying q2 first, then q1 (rotation composition order).
     * For world-frame rotations applied to already-transformed points, use
     * q_new = q_delta * q_current.
     *
     * @param q1 first quaternion (applied second)
     * @param q2 second quaternion (applied first)
     * @return composed quaternion q1 * q2
     */
    private Quat4d multiplyQuaternions(Quat4d q1, Quat4d q2) {
        Quat4d result = new Quat4d();

        result.w = q1.w * q2.w - q1.x * q2.x - q1.y * q2.y - q1.z * q2.z;
        result.x = q1.w * q2.x + q1.x * q2.w + q1.y * q2.z - q1.z * q2.y;
        result.y = q1.w * q2.y - q1.x * q2.z + q1.y * q2.w + q1.z * q2.x;
        result.z = q1.w * q2.z + q1.x * q2.y - q1.y * q2.x + q1.z * q2.w;

        result.normalize();
        return result;
    }

    /**
     * Main ICP iteration loop. Returns 4x4 transformation matrix.
     *
     * @return 4x4 homogeneous transformation matrix
     */
    public double[][] runICP() {
        System.out.println("Starting Point-to-Plane ICP...");

        boolean finished = false;
        double lastError = Double.POSITIVE_INFINITY;
        steps = 0;

        // Initial transformation of data points
        Matrix3d R = buildRotationMatrix();
        Vector3d t = new Vector3d(tx, ty, tz);

        for (int i = 0; i < dataPoints.length; i++) {
            workPoints[i] = new Point3d(dataPoints[i]);
            R.transform(workPoints[i]);
            workPoints[i].add(t);
        }

        while (!finished && steps < MAX_ITERATIONS) {
            steps++;

            // 1. Find correspondences using KD-tree
            findCorrespondences();

            // 2. Apply outlier rejection
            int validCount = applyOutlierRejection();

            System.out.println("Step " + steps + ": " + validCount + " valid point pairs");

            if (validCount < parameters.getMinValidPoints()) {
                System.out.println("Not enough valid points: " + validCount +
                    " (need " + parameters.getMinValidPoints() + ")");
                finished = true;
                continue;
            }

            // 3. Build and solve normal equations
            double[] delta = solveNormalEquations(validCount);

            if (delta == null) {
                System.out.println("Failed to solve normal equations");
                finished = true;
                continue;
            }

            // 4. Apply damping if needed
            delta = applyDamping(delta);

            // 5. Update transformation parameters
            // delta[0] = rotation around X (gamma), delta[1] = around Y (beta), delta[2] = around Z (alpha)
            if (rotationRepresentation == QUATERNION) {
                // Quaternion mode: proper rotation composition
                // Create incremental rotation quaternion from delta angles
                double[] rotationDelta = {delta[0], delta[1], delta[2]};
                Quat4d deltaQ = axisAngleToQuaternion(rotationDelta);

                // Compose: q_new = q_delta * q_current (world-frame rotation)
                quaternion = multiplyQuaternions(deltaQ, quaternion);

                // Also update Euler angles for output/debugging
                R = quaternionToMatrix(quaternion);
                extractEulerAnglesZYX(R);
            } else {
                // Euler angle mode: direct angle addition (approximation)
                gamma += delta[0];  // Rotation around X-axis
                beta += delta[1];   // Rotation around Y-axis
                alpha += delta[2];  // Rotation around Z-axis
                R = buildRotationMatrixFromEuler();
            }

            // Update translation
            tx += delta[3];
            ty += delta[4];
            tz += delta[5];

            // 6. Apply updated transformation to data points
            t.set(tx, ty, tz);

            for (int i = 0; i < dataPoints.length; i++) {
                workPoints[i] = new Point3d(dataPoints[i]);
                R.transform(workPoints[i]);
                workPoints[i].add(t);
            }

            // 7. Compute RMS error
            double rms = computeRMS(validCount);
            lastValidPoints = validCount;
            lastRMS = rms;

            System.out.println("  RMS: " + String.format("%.6f", rms) +
                " (change: " + String.format("%.6f", rms - lastError) + ")");

            // 8. Check convergence
            if (rms < RMS_THRESHOLD) {
                System.out.println("Converged: RMS below threshold");
                finished = true;
            } else if (Math.abs(rms - lastError) / Math.max(rms, 1e-10) < RELATIVE_CHANGE_THRESHOLD) {
                System.out.println("Converged: relative change below threshold");
                finished = true;
            } else if (rms > lastError * 1.5 && steps > 3) {
                // RMS increased significantly - stop to prevent divergence
                System.out.println("Stopping: RMS increased by " +
                    String.format("%.1f%%", (rms / lastError - 1) * 100) +
                    " - potential divergence");
                finished = true;
            }

            lastError = rms;
        }

        // Build final transformation matrix
        System.out.println("\n*******************************");
        System.out.println("Point-to-Plane ICP finished after " + steps + " steps.");
        System.out.println("Final RMS: " + lastRMS + " with " + lastValidPoints + " points");
        System.out.println("*******************************\n");

        return buildTransformationMatrix();
    }

    /**
     * Finds nearest neighbors for all work points using the KD-tree.
     */
    private void findCorrespondences() {
        for (int i = 0; i < workPoints.length; i++) {
            Point3d pt = workPoints[i];

            // Compute distances outside model bounding box
            double x0 = Math.max(0, modelCorner0.x - pt.x);
            double x1 = Math.max(0, pt.x - modelCorner1.x);
            double y0 = Math.max(0, modelCorner0.y - pt.y);
            double y1 = Math.max(0, pt.y - modelCorner1.y);
            double z0 = Math.max(0, modelCorner0.z - pt.z);
            double z1 = Math.max(0, pt.z - modelCorner1.z);

            corresp[i] = modelTree.findNearest(pt, Double.POSITIVE_INFINITY,
                x0 * x0 + x1 * x1, y0 * y0 + y1 * y1, z0 * z0 + z1 * z1);
        }
    }

    /**
     * Applies outlier rejection based on ParameterICP settings.
     *
     * @return number of valid point pairs after rejection
     */
    private int applyOutlierRejection() {
        // Build initial list of valid correspondences
        int distOrderCount = 0;
        for (int i = 0; i < corresp.length; i++) {
            if (corresp[i] >= 0) {
                distOrder[distOrderCount++] = i;
            }
        }

        // Sparse sampling
        if (parameters.getRefineSparse()) {
            double sparseAccum = 0.0;
            int writeIdx = 0;
            for (int i = 0; i < distOrderCount; i++) {
                sparseAccum += parameters.getRefineSparsePar();
                if (sparseAccum < 1.0) {
                    distOrder[writeIdx++] = distOrder[i];
                } else {
                    sparseAccum -= 1.0;
                }
            }
            distOrderCount = writeIdx;
        }

        // Sort by distance (ascending)
        sortByDistance(0, distOrderCount - 1);

        // Percentile clipping
        if (parameters.getRefineClip()) {
            distOrderCount = (int) (distOrderCount * parameters.getRefineClipPar());
        }

        // Clamp-based outlier rejection
        if (parameters.getRefineClamp()) {
            double medianDist = parameters.getRefineClampPar() * getDistanceSquared(distOrderCount / 2);
            int writeIdx = 0;
            for (int i = 0; i < distOrderCount; i++) {
                if (getDistanceSquared(i) <= medianDist) {
                    distOrder[writeIdx++] = distOrder[i];
                }
            }
            distOrderCount = writeIdx;
        }

        // Standard deviation-based outlier rejection
        if (parameters.getRefineSd()) {
            double mean = computeMeanDistance(distOrderCount);
            double stdDev = computeStdDevDistance(distOrderCount, mean);
            double threshold = mean + parameters.getRefineSdPar() * stdDev;

            int writeIdx = 0;
            for (int i = 0; i < distOrderCount; i++) {
                if (getDistanceSquared(i) <= threshold * threshold) {
                    distOrder[writeIdx++] = distOrder[i];
                }
            }
            distOrderCount = writeIdx;
        }

        // Unique correspondences
        if (parameters.getRefineUnique()) {
            java.util.Arrays.fill(modelUnique, 0);
            int writeIdx = 0;
            for (int i = 0; i < distOrderCount; i++) {
                int m = corresp[distOrder[i]];
                if (modelUnique[m] == 0) {
                    modelUnique[m] = 1;
                    distOrder[writeIdx++] = distOrder[i];
                }
            }
            distOrderCount = writeIdx;
        }

        return distOrderCount;
    }

    /**
     * Quicksort implementation for distance ordering.
     */
    private void sortByDistance(int left, int right) {
        if (right <= left) return;

        int lt = left, gt = right;
        int pivot = distOrder[left];
        int i = left;

        while (i <= gt) {
            int cmp = Double.compare(getDistanceSquared(distOrder[i]), getDistanceSquared(pivot));
            if (cmp < 0) {
                int temp = distOrder[lt];
                distOrder[lt] = distOrder[i];
                distOrder[i] = temp;
                lt++;
                i++;
            } else if (cmp > 0) {
                int temp = distOrder[i];
                distOrder[i] = distOrder[gt];
                distOrder[gt] = temp;
                gt--;
            } else {
                i++;
            }
        }

        sortByDistance(left, lt - 1);
        sortByDistance(gt + 1, right);
    }

    private double getDistanceSquared(int idx) {
        int j = distOrder[idx];
        if (corresp[j] < 0) return Double.POSITIVE_INFINITY;
        return workPoints[j].distanceSquared(modelPoints[corresp[j]]);
    }

    private double computeMeanDistance(int count) {
        double sum = 0;
        for (int i = 0; i < count; i++) {
            sum += Math.sqrt(getDistanceSquared(i));
        }
        return sum / count;
    }

    private double computeStdDevDistance(int count, double mean) {
        double variance = 0;
        for (int i = 0; i < count; i++) {
            double d = Math.sqrt(getDistanceSquared(i)) - mean;
            variance += d * d;
        }
        return Math.sqrt(variance / count);
    }

    /**
     * Builds and solves the 6x6 normal equations using Cholesky decomposition.
     *
     * <p>For each point pair (p', q) with normal n at q:
     * <ul>
     *   <li>Residual: r = n · (p' - q)</li>
     *   <li>Jacobian row: [(p' × n).x, (p' × n).y, (p' × n).z, n.x, n.y, n.z]</li>
     *   <li>A += row · row^T</li>
     *   <li>b -= row · r</li>
     * </ul>
     *
     * @param validCount number of valid point pairs
     * @return delta vector [dγ, dβ, dα, dtx, dty, dtz] where γ=rot around X, β=rot around Y, α=rot around Z
     */
    private double[] solveNormalEquations(int validCount) {
        // 6x6 matrix A and 6-vector b for normal equations: A * delta = b
        double[][] A = new double[6][6];
        double[] b = new double[6];

        for (int i = 0; i < validCount; i++) {
            int dataIdx = distOrder[i];
            int modelIdx = corresp[dataIdx];

            Point3d pPrime = workPoints[dataIdx];  // transformed data point
            Point3d q = modelPoints[modelIdx];     // corresponding model point
            Vector3d n = modelNormals[modelIdx];   // surface normal at q

            // Residual: r = n · (p' - q)
            double residual = n.x * (pPrime.x - q.x) +
                              n.y * (pPrime.y - q.y) +
                              n.z * (pPrime.z - q.z);

            // Jacobian row: [p' × n, n]
            // Cross product: p' × n
            double j0 = pPrime.y * n.z - pPrime.z * n.y;  // (p' × n).x - rotation around X
            double j1 = pPrime.z * n.x - pPrime.x * n.z;  // (p' × n).y - rotation around Y
            double j2 = pPrime.x * n.y - pPrime.y * n.x;  // (p' × n).z - rotation around Z
            double j3 = n.x;  // translation X
            double j4 = n.y;  // translation Y
            double j5 = n.z;  // translation Z

            double[] row = {j0, j1, j2, j3, j4, j5};

            // Accumulate: A += row * row^T, b -= row * residual
            for (int r = 0; r < 6; r++) {
                for (int c = 0; c < 6; c++) {
                    A[r][c] += row[r] * row[c];
                }
                b[r] -= row[r] * residual;
            }
        }

        // Solve using Cholesky decomposition
        return solveCholesky(A, b);
    }

    /**
     * Solves Ax = b using Cholesky decomposition (A must be symmetric positive definite).
     */
    private double[] solveCholesky(double[][] A, double[] b) {
        int n = 6;
        double[][] L = new double[n][n];

        // Cholesky decomposition: A = L * L^T
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= i; j++) {
                double sum = A[i][j];
                for (int k = 0; k < j; k++) {
                    sum -= L[i][k] * L[j][k];
                }
                if (i == j) {
                    if (sum <= 0) {
                        // Matrix is not positive definite
                        System.out.println("Warning: Matrix not positive definite, adding regularization");
                        sum = 1e-10;
                    }
                    L[i][j] = Math.sqrt(sum);
                } else {
                    if (Math.abs(L[j][j]) < 1e-10) {
                        L[i][j] = 0;
                    } else {
                        L[i][j] = sum / L[j][j];
                    }
                }
            }
        }

        // Forward substitution: L * y = b
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            double sum = b[i];
            for (int j = 0; j < i; j++) {
                sum -= L[i][j] * y[j];
            }
            if (Math.abs(L[i][i]) < 1e-10) {
                y[i] = 0;
            } else {
                y[i] = sum / L[i][i];
            }
        }

        // Back substitution: L^T * x = y
        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double sum = y[i];
            for (int j = i + 1; j < n; j++) {
                sum -= L[j][i] * x[j];
            }
            if (Math.abs(L[i][i]) < 1e-10) {
                x[i] = 0;
            } else {
                x[i] = sum / L[i][i];
            }
        }

        return x;
    }

    /**
     * Applies damping if rotation or translation changes are too large.
     * Translation threshold is computed relative to image dimensions (see setModelHeightmap).
     */
    private double[] applyDamping(double[] delta) {
        // Check rotation magnitude
        double rotationMagnitude = Math.sqrt(delta[0] * delta[0] +
                                             delta[1] * delta[1] +
                                             delta[2] * delta[2]);

        // Check translation magnitude
        double translationMagnitude = Math.sqrt(delta[3] * delta[3] +
                                                delta[4] * delta[4] +
                                                delta[5] * delta[5]);

        // Use computed threshold if available, otherwise use a fallback
        double effectiveTranslationThreshold = (translationDampingThreshold > 0)
            ? translationDampingThreshold
            : 1000.0;  // Fallback: 1000 units (safe default)

        boolean needDamping = false;
        if (rotationMagnitude > ANGLE_DAMPING_THRESHOLD) {
            System.out.println("  Damping applied: rotation " +
                String.format("%.4f", Math.toDegrees(rotationMagnitude)) + " deg > " +
                String.format("%.4f", Math.toDegrees(ANGLE_DAMPING_THRESHOLD)) + " deg threshold");
            needDamping = true;
        }
        if (translationMagnitude > effectiveTranslationThreshold) {
            System.out.println("  Damping applied: translation " +
                String.format("%.4f", translationMagnitude) + " > " +
                String.format("%.4f", effectiveTranslationThreshold) + " threshold (image units)");
            needDamping = true;
        }

        if (needDamping) {
            for (int i = 0; i < 6; i++) {
                delta[i] *= DAMPING_FACTOR;
            }
        }

        return delta;
    }

    /**
     * Computes RMS error using point-to-plane distances.
     */
    private double computeRMS(int validCount) {
        double sumSq = 0;
        for (int i = 0; i < validCount; i++) {
            int dataIdx = distOrder[i];
            int modelIdx = corresp[dataIdx];

            Point3d pPrime = workPoints[dataIdx];
            Point3d q = modelPoints[modelIdx];
            Vector3d n = modelNormals[modelIdx];

            // Point-to-plane distance
            double d = n.x * (pPrime.x - q.x) +
                       n.y * (pPrime.y - q.y) +
                       n.z * (pPrime.z - q.z);
            sumSq += d * d;
        }
        return Math.sqrt(sumSq / validCount);
    }

    /**
     * Builds the 4x4 homogeneous transformation matrix.
     */
    private double[][] buildTransformationMatrix() {
        Matrix3d R = buildRotationMatrix();

        double[][] T = new double[4][4];
        T[0][0] = R.m00;  T[0][1] = R.m01;  T[0][2] = R.m02;  T[0][3] = tx;
        T[1][0] = R.m10;  T[1][1] = R.m11;  T[1][2] = R.m12;  T[1][3] = ty;
        T[2][0] = R.m20;  T[2][1] = R.m21;  T[2][2] = R.m22;  T[2][3] = tz;
        T[3][0] = 0;      T[3][1] = 0;      T[3][2] = 0;      T[3][3] = 1;

        System.out.println("Transformation Matrix formatted for TransformJ: ");
        System.out.println(T[0][0] + "\t" + T[0][1] + "\t" + T[0][2] + "\t" + T[0][3]);
        System.out.println(T[1][0] + "\t" + T[1][1] + "\t" + T[1][2] + "\t" + T[1][3]);
        System.out.println(T[2][0] + "\t" + T[2][1] + "\t" + T[2][2] + "\t" + T[2][3]);
        System.out.println(T[3][0] + "\t" + T[3][1] + "\t" + T[3][2] + "\t" + T[3][3]);

        return T;
    }

    /**
     * Returns the number of iterations performed.
     */
    public int getSteps() {
        return steps;
    }

    /**
     * Returns the final RMS error.
     */
    public double getLastRMS() {
        return lastRMS;
    }

    /**
     * Returns the number of valid points used in the last iteration.
     */
    public int getLastValidPoints() {
        return lastValidPoints;
    }
}
