/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

import javax.vecmath.*;

/**
 * Iterative Closest Point (ICP) algorithm for 3D point cloud registration.
 *
 * Uses KD-tree for efficient nearest neighbor search (requires KDNode.java).
 * Implements SVD-based rotation estimation (Kanatani/Horn method).
 *
 * References:
 * - Besl & McKay (1992), "A Method for Registration of 3-D Shapes"
 * - Kanatani (1994), "Analysis of 3-D Rotation Fitting"
 */
public class ICPAlgorithm2014 {

    boolean debug = true;

    protected Matrix3d rotation;
    protected Vector3d translation;

    protected Point3d modelPoints[];
    protected Point3d dataPoints[];

    protected KDNode modelTree;

    protected Point3d modelCorner0;
    protected Point3d modelCorner1;

    protected Point3d workPoints[];
    protected int corresp[];
    protected int dist_order[];
    protected int model_unique[];


    public static final double ERROR_BOUND = 0.0001;
    public static final double ERROR_DIFF = 0.00001; // 0.1% change

    protected boolean firstRun;
    protected int minimum_valid_points;     // Minimum number of valid point pairs required
    protected boolean refine;
    protected boolean refine_unique;        // Use only unique nearest neighbor pairs

    protected boolean refine_clip;          // Clip pairs by percentile (e.g., keep only 75% lowest distances)
    protected double refine_clip_par;
    protected boolean refine_clamp;         // Reject outliers by statistical threshold (e.g., > 3x median distance)
    protected double refine_clamp_par;
    protected boolean refine_sd;            // Reject points beyond sd_par * stdDev from mean
    protected double refine_sd_par;
    protected boolean refine_sparse;        // Use only every nth point (data reduction)
    protected double refine_sparse_par;


    protected int steps;

    //      call this class like this:

    //      ICPAlgorithm2012 instanceOfICP;
    //      instanceOfICP = new ICPAlgorithm2012(modelPoints, dataPoints, rotationMatrix, translationVector);
    //      instanceOfICP.runICP();

    // Constructor
    public ICPAlgorithm2014() {
        firstRun = true;
    }


    // public void init(Point3d m[], Point3d d[], KDNode mT, KDNode dT, Point3d mC0, Point3d mC1) {
    public void init(Point3d m[],
                     Point3d d[],
                     KDNode mT,
                     Point3d mC0, Point3d mC1,
                     Matrix3d rotationAfterPrealignment, Vector3d translationAfterPrealignment,
                     ParameterICP refineParameters) {

        // assign the important values
        // 3D data
        modelPoints = m;
        dataPoints = d;

        modelTree = mT;
        modelCorner0 = mC0;
        modelCorner1 = mC1;

        // results from landmark based prealignment
        rotation = rotationAfterPrealignment;
        translation = translationAfterPrealignment;

        // ICP refinement parameters (configurable via ParameterICP)
        refine = true;
        refine_unique = refineParameters.getRefineUnique();             // nearest points are used
        refine_clip = refineParameters.getRefineClip();                 //true;
        refine_clip_par = refineParameters.getRefineClipPar();   //  = 0.75;             // the value is arbitrary here... 0.75 was used for one special example only
        refine_clamp = refineParameters.getRefineClamp();               // statistically determined outlier test
        refine_clamp_par = refineParameters.getRefineClampPar(); // multiples of standard deviations which are clipped/clamped
        refine_sd = refineParameters.getRefineSd();
        refine_sd_par = refineParameters.getRefineSdPar();
        refine_sparse = refineParameters.getRefineSparse();
        refine_sparse_par = refineParameters.getRefineSparsePar();            // data reduction, here 50 %
        minimum_valid_points = refineParameters.getMinValidPoints();


        // some preparations
        dist_order = new int[d.length];
        if (refine_unique) {
            model_unique = new int[m.length];
        } else {
            model_unique = null;
        }

    }


    /**
     * Main ICP iteration loop. Returns 4x4 transformation matrix.
     */
    public double[][] runICP() {
        Point3d point;

        double x0, x1, y0, y1, z0, z1;

        boolean run_verbose = false;

        int dist_order_count;
        int dist_order_write;

        // start calculating

        if (run_verbose) {
            System.out.println("Calculating...");
        }

        Matrix3d rotMatrix;// = new Matrix3d();
        Vector3d transVector;

        rotMatrix = rotation;
        transVector = translation;

        if (run_verbose) {
            System.out.println("Rotation Matrix:" + rotMatrix);
        }
        if (run_verbose) {
            System.out.println(rotMatrix.toString());
        }
        if (run_verbose) {
            System.out.println("Translation Vector:" + transVector);
        }

        workPoints = new Point3d[dataPoints.length];
        corresp = new int[workPoints.length];
        Point3d dataCenter = new Point3d();
        Point3d modelCenter = new Point3d();

        GMatrix rMatrix = new GMatrix(3, 3);            // GMatrix = general matrix
        GMatrix addMatrix = new GMatrix(3, 3);

        // rotation matrix, as two-dim. array
        double r_array[][] = {{0.0, 0.0, 0.0},
            {0.0, 0.0, 0.0},
            {0.0, 0.0, 0.0}
        };

        double error;
        double last_error = Double.POSITIVE_INFINITY;
        double last_stdDev = Double.POSITIVE_INFINITY;

        /* as far as I understand the algorithm, the procedure is
         * to find the corresponding point-pairs via modelPoints and workPoints (workPoints is a copy of dataPoints)
         * based on the workPoints to which the rotation and translation is applied the
         * next set of corresponding point-pairs is determined in the next iteration
         * the rotation and translation, however, is always determined in total using the modelPoints and dataPoints.
         */


        // ******************************************
        // - apply transform to data points, creating new set
        //*******************************************
        for (int i = 0; i < dataPoints.length; i++) {
            workPoints[i] = new Point3d(dataPoints[i]);
            rotMatrix.transform(workPoints[i]);  // Apply rotation first
            workPoints[i].add(transVector);       // Then translation
        }

        if (run_verbose) {
            System.out.println("Finished initial transform");
        }

        boolean finished = false;

        //steps=0;

        // *******************************************************************************************************************************

        while (!finished) {

            steps++;

            // - find corresponding pairs into int list
            for (int i = 0; i < workPoints.length; i++) {
                point = workPoints[i];

                // Compute distances outside model bounding box (0 if inside)
                x0 = modelCorner0.x - point.x;
                if (x0 < 0.0) {
                    x0 = 0.0;
                }
                x1 = point.x - modelCorner1.x;
                if (x1 < 0.0) {
                    x1 = 0.0;
                }
                y0 = modelCorner0.y - point.y;
                if (y0 < 0.0) {
                    y0 = 0.0;
                }
                y1 = point.y - modelCorner1.y;
                if (y1 < 0.0) {
                    y1 = 0.0;
                }
                z0 = modelCorner0.z - point.z;
                if (z0 < 0.0) {
                    z0 = 0.0;
                }
                z1 = point.z - modelCorner1.z;
                if (z1 < 0.0) {
                    z1 = 0.0;
                }

                corresp[i] = modelTree.findNearest(point,
                                                   Double.POSITIVE_INFINITY,
                                                   (x0 * x0) + (x1 * x1),
                                                   (y0 * y0) + (y1 * y1),
                                                   (z0 * z0) + (z1 * z1));

            }

            if (run_verbose) {
                System.out.println("Computed nearest points");
            }

            // dist_order lists the indices of the workPoints (dataPoints)
            // in increasing distance to their corresponding points.
            // dist_order_count describes how many "used" data/work points
            // are actually in the list. All beyond this count have no
            // corresponding model point.
            // dist_order_write is a writing index

            if ((dist_order == null) || (dist_order.length < workPoints.length)) {
                dist_order = new int[workPoints.length];
                System.out.println("Warning: Redoing dist_order");
            }

            // init ("unsorted");
            dist_order_write = 0;
            for (int i = 0; i < dist_order.length; i++) {
                if (corresp[i] >= 0) {
                    dist_order[dist_order_write++] = i;
                }
            }
            dist_order_count = dist_order_write;


            if (refine) {

                // REFINE HERE
                // Here, the set of corresponding points can be further trimmed
                // down to improve convergence criteria, such as rejecting
                // pairs with too high a distance (multiple of average distance,
                // or a certain percentage of points

                if (refine_sparse) {

                    // kill a certain percentage of points.
                    // This works WITHOUT sorting!
                    double sparse_accum = 0.0;
                    dist_order_write = 0;
                    for (int i = 0; i < dist_order_count; i++) {
                        sparse_accum += refine_sparse_par;
                        if (sparse_accum < 1.0) {
                            // write back work point index into list
                            dist_order[dist_order_write++] = dist_order[i];
                        } else {
                            sparse_accum -= 1.0;
                        }
                    }

                    dist_order_count = dist_order_write; // update

                }

                // Sort by distance (ascending)
                sortKH(0, dist_order_count - 1);

                //sort(0, 5);

                // Code for printing all distances, used with no starting
                // transformation
                //for (int i=0; i<dist_order.length; i++) {
                //  System.out.println(sort_dist(i));
                //}
                //System.exit(0);

                if (refine_clip) {
                    // kill percentage of points with highest distance
                    // The two faces have about 75% overlap
                    // (approximated value from non-transformed distance values)
                    dist_order_count = (int)((double)dist_order_count * refine_clip_par);
                    // no need to flush, since we won't be touching them
                    // ever again!
                    //for (int i=(int)(dist_order_count); i<dist_order.length; i++) {
                    //    corresp[dist_order[i]] = -1; // no corresp point for you!
                    //}
                }

                if (refine_clamp) {

                    // kill all points farther away than a multiple (= refine_clamp_par) of
                    // the last reported mean distance and a multiple (= refine_clamp_par) of
                    // the current median distance

                    double med_distance = refine_clamp_par * sort_dist(dist_order_count / 2);
                    double last_distance = refine_clamp_par * last_error;
                    dist_order_write = 0;
                    for (int i = 0; i < dist_order_count; i++) {
                        double di = sort_dist(i);
                        if ((di <= last_distance) && (di <= med_distance)) {
                            // write back work point index into list
                            dist_order[dist_order_write++] = dist_order[i];
                        }
                    }
                    System.out.println("refine_clamp");
                    System.out.println("last_stdDev: " + last_stdDev + "\n"
                                       + "lastError: " + last_error + "\n"
                                       + "workPoints.length: " + workPoints.length + "\n"
                                       + "dist_order_count: " + dist_order_count + "\n"
                                       + "dist_order_write: " + dist_order_write);
                    dist_order_count = dist_order_write; // update

                }


                if (refine_sd) {        // sd = standardDeviation
                    // Kill all points farther away than mean + (k * stdDev)
                    // This is proper statistical outlier rejection: keep points within k standard deviations of the mean
                    double threshold = last_error + refine_sd_par * last_stdDev;
                    dist_order_write = 0;
                    for (int i = 0; i < dist_order_count; i++) {
                        double di = sort_dist(i);
                        if (di <= threshold) {
                            // write back work point index into list
                            dist_order[dist_order_write++] = dist_order[i];
                        }
                    }
                    System.out.println("refine_sd");
                    System.out.println("threshold (mean + k*stdDev): " + threshold + "\n"
                                       + "last_stdDev: " + last_stdDev + "\n"
                                       + "lastError (mean): " + last_error + "\n"
                                       + "workPoints.length: " + workPoints.length + "\n"
                                       + "dist_order_count: " + dist_order_count + "\n"
                                       + "dist_order_write: " + dist_order_write);
                    System.out.println("");
                    dist_order_count = dist_order_write; // update

                }

                if (refine_unique) {
                    // allow only the closest work point per model point
                    // EXTREMELY SLOW!
                    for (int i = 0; i < model_unique.length; i++) {
                        model_unique[i] = 0;
                    }

                    dist_order_write = 0;
                    for (int i = 0; i < dist_order_count; i++) {
                        int m = corresp[dist_order[i]]; // model point in question
                        if (model_unique[m] == 0) {
                            model_unique[m] = 1;
                            dist_order[dist_order_write++] = dist_order[i];
                        }
                        //if (m != -1) {
                        //    for (int j=i+1; j<dist_order_count; j++) {
                        //  if (corresp[dist_order[j]] == m) {
                        //      corresp[dist_order[j]] = -1;
                        //  }
                        //    }
                        //}
                    }

                    dist_order_count = dist_order_write;
                }

            } // point refining on/off
            else {
                // No refinement - use all corresponding points
            }

            // Compute centroids and correlation matrix K (Kanatani/Horn method)
            //
            // K = SUM(p_i * p'_i^T) where p_i and p'_i are corresponding points
            // centered at their respective centroids.
            // K is a 3x3 correlation matrix used for SVD-based rotation estimation.



            // - estimate rotation and translation
            dataCenter.set(0.0, 0.0, 0.0);
            modelCenter.set(0.0, 0.0, 0.0);

            rMatrix.setZero();          // GMatrix
            addMatrix.setZero();        // GMatrix

            // Sum all points to compute centroid (divide by count using scale())
            for (int i = 0; i < dist_order_count; i++) {
                int j = dist_order[i]; // = i if unsorted
                //if (corresp[i] >= 0) {
                dataCenter.add(dataPoints[j]);
                modelCenter.add(modelPoints[corresp[j]]);
                //c++;
                //}
            }

            if (dist_order_count > 0) {
                dataCenter.scale(1.0 / ((double) dist_order_count));   // Centroid = mean of all points
                modelCenter.scale(1.0 / ((double) dist_order_count));
            }

            if (run_verbose) {
                System.out.println("Centers:");
            }
            if (run_verbose) {
                System.out.println("  " + modelCenter);
            }
            if (run_verbose) {
                System.out.println("  " + dataCenter);
            }


            GVector dataCenterVector = new GVector(dataCenter);
            GVector modelCenterVector = new GVector(modelCenter);
            GVector dPoint = new GVector(3);
            GVector mPoint = new GVector(3);

            // Build correlation matrix K = SUM((m - m_center) * (d - d_center)^T)
            for (int i = 0; i < dist_order_count; i++) {
                int j = dist_order[i];
                dPoint.set(dataPoints[j]);
                mPoint.set(modelPoints[corresp[j]]);  // Use current correspondence pairs

                dPoint.sub(dataCenterVector);  // Center the points
                mPoint.sub(modelCenterVector);
                addMatrix.mul(mPoint, dPoint);  // Outer product: m * d^T
                rMatrix.add(addMatrix);         // Accumulate into K
            }


            if (run_verbose) {
                System.out.println("Finished to calculate the correlation matrix K: Accumulated centers and rotation Matrix");
            }

            System.out.println("Minimum valid points: " + minimum_valid_points);
            if (dist_order_count >= minimum_valid_points) {
                if (run_verbose) {
                    System.out.println("Minimizing...");
                    System.out.println("Kanatani's Correlation Matrix K: ");
                    System.out.println(rMatrix.toString());
                }

                // SVD decomposition using JAMA (javax.vecmath SVD is buggy)

                rMatrix.getRow(0, r_array[0]);              // getRow(int row, double[] array) Places the values of the specified row into the array parameter.
                rMatrix.getRow(1, r_array[1]);
                rMatrix.getRow(2, r_array[2]);

                Jama.Matrix rJamaMatrix = new Jama.Matrix(r_array, 3, 3);

                Jama.Matrix uJama;
                Jama.Matrix wJama;
                Jama.Matrix vJama;
                if (run_verbose) {
                    System.out.println("  computing SUV");
                }
                Jama.SingularValueDecomposition svdJama
                    = new Jama.SingularValueDecomposition(rJamaMatrix);
                uJama = svdJama.getU();
                wJama = svdJama.getS(); // diagonal matrix
                vJama = svdJama.getV();

                GMatrix U = new GMatrix(3, 3);
                GMatrix W = new GMatrix(3, 3);
                GMatrix V = new GMatrix(3, 3);

                for (int i = 0; i < 3; i++) {
                    for (int j = 0; j < 3; j++) {
                        U.setElement(i, j, uJama.get(i, j));
                        W.setElement(i, j, wJama.get(i, j));
                        V.setElement(i, j, vJama.get(i, j));
                    }
                }

                if (run_verbose) {
                    System.out.println("Matrices U, W, V:");
                    System.out.println(U.toString());
                    System.out.println(W.toString());
                    System.out.println(V.toString());

                    System.out.println("Reconstructed rMatrix:");

                    //W.mulTransposeRight(W, V);
                    //W.mul(W, V);
                    //rMatrix.mul(U, W);
                    //rMatrix.mulTransposeLeft(U, W);
                    System.out.println(rMatrix.toString());
                }

                if (run_verbose) {
                    System.out.println("  extracting rot and trans");
                }
                // Rotation matrix R = U * V^T
                rMatrix.mulTransposeRight(U, V);
                rMatrix.get(rotMatrix);

                // Test rotMatrix, since GMatrix has no determinant...
                if (rotMatrix.determinant() < 0.0) {
                    /*if (run_verbose) */System.out.println("Negative determinant!");
                    U.setElement(0, 2, -U.getElement(0, 2));
                    U.setElement(1, 2, -U.getElement(1, 2));
                    U.setElement(2, 2, -U.getElement(2, 2));
                    //rMatrix.mul(U, V);
                    rMatrix.mulTransposeRight(U, V);
                    rMatrix.get(rotMatrix);
                }

                // Compute translation: t = model_center - R * data_center
                rotMatrix.transform(dataCenter);
                transVector.sub(modelCenter, dataCenter);

                // Apply motion (preliminary)

                // Apply current transformation to create new work points for next iteration
                for (int i = 0; i < dataPoints.length; i++) {
                    rotMatrix.transform(dataPoints[i], workPoints[i]);
                    workPoints[i].add(transVector);
                }
                if (run_verbose) {
                    System.out.println("Applied new and better transform");
                }
                /* for (int i=0; i<dataPoints.length;i++){
                    System.out.println("DataPoints/WorkPoints: "+dataPoints[i]+" "+workPoints[i]);
                }
                 */

                // Compute mean squared error (MSE)
                error = 0.0;
                for (int i = 0; i < dist_order_count; i++) {
                    int j = dist_order[i];
                    error += workPoints[j].distanceSquared(modelPoints[corresp[j]]);
                }
                if (dist_order_count > 0) {
                    error /= (double) dist_order_count;
                }

                // variance
                double variance = 0;

                for (int i = 0; i < dist_order_count; i++) {
                    int j = dist_order[i]; // = i if unsorted
                    variance += (error - (workPoints[j].distanceSquared(modelPoints[corresp[j]]))) *
                                (error - (workPoints[j].distanceSquared(modelPoints[corresp[j]]))) ;
                }
                variance = variance / dist_order_count;
                double stdDev = Math.sqrt(variance);

                // Now the current error is known

                if (run_verbose) {
                    System.out.println("Result of the current iteration:");
                    System.out.println("Rotation Matrix of step:" + steps);
                    System.out.println(rotMatrix.toString());
                    System.out.println("Translation Vector:" + transVector);
                }

                // Check convergence criteria

                //error *= visualScale;


                System.out.println("");
                System.out.println("Error: " + error + " with " + dist_order_count + " points");
                System.out.println("stdDef: " + stdDev);
                System.out.println("");

                if (error < ERROR_BOUND) {
                    finished = true;
                }
                if (Math.abs(error - last_error) / error < ERROR_DIFF) { // Relative improvement < 0.1%
                    finished = true;
                }
                last_error = error;
                last_stdDev = stdDev;

            } else { // if (c > 3)
                // not enough corresponding points
                finished = true;
            }
        } // while(!finished)

        // ICP converged or aborted

        System.out.println("");
        System.out.println("*******************************");
        System.out.println("*******************************");
        System.out.println();
        System.out.println("Finished after " + steps + " steps.");
        System.out.println();
        System.out.println("*******************************");
        System.out.println("*******************************");

        double[][] transformationMatrix = new double[4][4];

        transformationMatrix[0][0] = rotMatrix.getElement(0, 0);
        transformationMatrix[1][0] = rotMatrix.getElement(1, 0);
        transformationMatrix[2][0] = rotMatrix.getElement(2, 0);
        transformationMatrix[3][0] = 0.0;

        transformationMatrix[0][1] = rotMatrix.getElement(0, 1);
        transformationMatrix[1][1] = rotMatrix.getElement(1, 1);
        transformationMatrix[2][1] = rotMatrix.getElement(2, 1);
        transformationMatrix[3][1] = 0.0;

        transformationMatrix[0][2] = rotMatrix.getElement(0, 2);
        transformationMatrix[1][2] = rotMatrix.getElement(1, 2);
        transformationMatrix[2][2] = rotMatrix.getElement(2, 2);
        transformationMatrix[3][2] = 0.0;

        transformationMatrix[0][3] = transVector.x;
        transformationMatrix[1][3] = transVector.y;
        transformationMatrix[2][3] = transVector.z;
        transformationMatrix[3][3] = 1.0;

        //if (run_verbose){
        if (true) {
            System.out.println("Transformation Matrix formated for TransformJ: ");
            System.out.println(transformationMatrix[0][0] + "\t" + transformationMatrix[0][1] + "\t" + transformationMatrix[0][2] + "\t" + transformationMatrix[0][3]);
            System.out.println(transformationMatrix[1][0] + "\t" + transformationMatrix[1][1] + "\t" + transformationMatrix[1][2] + "\t" + transformationMatrix[1][3]);
            System.out.println(transformationMatrix[2][0] + "\t" + transformationMatrix[2][1] + "\t" + transformationMatrix[2][2] + "\t" + transformationMatrix[2][3]);
            System.out.println(transformationMatrix[3][0] + "\t" + transformationMatrix[3][1] + "\t" + transformationMatrix[3][2] + "\t" + transformationMatrix[3][3]);
        }


        return transformationMatrix;



    } // runICP()




    private double sort_dist(int i) {
        int j = dist_order[i];
        if (corresp[j] < 0) {
            return Double.POSITIVE_INFINITY;
        }
        return workPoints[j].distanceSquared(modelPoints[corresp[j]]);
    }



    // Sort an int-array according to workPoint - modelPoint distance
    // this was the original quicksort algorithm

    // this is my interpretation of a quicksort algorithm from
    // just as in KDNode.java I had to replace the original QS algorith
    // with my interpretation of QS as I always got stack overflow errors
    // with the original version

    // from: http://algs4.cs.princeton.edu/23quicksort/Quick3way.java.html
    // quicksort the arraypoints] using 3-way partitioning

    private void sortKH(int left, int right) {

        // System.out.println("     (sorting from "+left+" to "+right+")");
        if (right <= left) {
            return;
        }
        int lt = left, gt = right;
        int temp1 = dist_order[left];
        int i = left;
        int cmp;
        while (i <= gt) {

            cmp = compareTo_KH(dist_order[i], temp1);


            if (cmp < 0) {
                exch(dist_order, lt++, i++);
            } else if (cmp > 0) {
                exch(dist_order, i, gt--);
            } else {
                i++;
            }
        }

        //dist_order[left..lt-1] < temp = dist_order[lt..gt] < dist_order[gt+1..right].
        sortKH(left, lt - 1);
        sortKH(gt + 1, right);

        assert isSorted(dist_order, left, right);

    }



    /***********************************************************************
     *  Helper sorting functions
     ***********************************************************************/

    /**
     * Returns the squared distance from a work point to its corresponding model point.
     * @param workPointIndex index into workPoints/corresp arrays
     * @return squared distance, or POSITIVE_INFINITY if no correspondence
     */
    private double getDistanceForWorkPoint(int workPointIndex) {
        if (corresp[workPointIndex] < 0) {
            return Double.POSITIVE_INFINITY;
        }
        return workPoints[workPointIndex].distanceSquared(modelPoints[corresp[workPointIndex]]);
    }

    /**
     * Compares two work point indices by their distance to corresponding model points.
     * Used for sorting dist_order array by ascending distance.
     * @param v first work point index
     * @param w second work point index
     * @return negative if v's distance < w's distance, 0 if equal, positive otherwise
     */
    private int compareTo_KH(int v, int w) {
        double distV = getDistanceForWorkPoint(v);
        double distW = getDistanceForWorkPoint(w);
        return Double.compare(distV, distW);
    }


    // exchange dist_order[i] and dist_order[j]
    private void exch(int[] dist_order, int i, int j) {
        int swap = dist_order[i];
        dist_order[i] = dist_order[j];
        dist_order[j] = swap;
    }


    /***********************************************************************
     *  Check if array is sorted by distance - useful for debugging
     ***********************************************************************/

    /**
     * Verifies that dist_order[left..right] is sorted by ascending distance.
     * @return true if sorted correctly by distance
     */
    private boolean isSorted(int[] dist_order, int left, int right) {
        for (int i = left + 1; i <= right; i++) {
            double distPrev = getDistanceForWorkPoint(dist_order[i - 1]);
            double distCurr = getDistanceForWorkPoint(dist_order[i]);
            if (distCurr < distPrev) {
                return false;
            }
        }
        return true;
    }

    /**
     * Computes standard deviation of squared Euclidean distances (currently unused).
     */
    private double getStdDevSquaredEuklid(int dist_order_count, Point3d[] workPoints, Point3d[] modelPoints, int[] corresp, Matrix3d rotMatrix, Vector3d transVector) {

        for (int i = 0; i < dataPoints.length; i++) {
            workPoints[i] = new Point3d(dataPoints[i]);
            rotMatrix.transform(workPoints[i]);
            workPoints[i].add(transVector);
        }

        double error = 0.0;
        for (int i = 0; i < dist_order_count; i++) {
            int j = dist_order[i]; // = i if unsorted
            //if (corresp[j] >= 0) {
            error += workPoints[j].distanceSquared(modelPoints[corresp[j]]);
            //c++;
            //}
        }
        if (dist_order_count > 0) {
            error /= (double) dist_order_count;
        }

        // variance
        double variance = 0;

        for (int i = 0; i < dist_order_count; i++) {
            int j = dist_order[i]; // = i if unsorted
            variance += (error - (workPoints[j].distanceSquared(modelPoints[corresp[j]]))) *
                        (error - (workPoints[j].distanceSquared(modelPoints[corresp[j]]))) ;
        }
        variance = variance / dist_order_count;

        double stdDev = Math.sqrt(variance);
        return stdDev;
    }

    /**
     * Computes mean squared Euclidean distance (currently unused).
     */
    private double getMeanSquaredEuklid(int dist_order_count, Point3d[] workPoints, Point3d[] modelPoints, int[] corresp, Matrix3d rotMatrix, Vector3d transVector) {

        for (int i = 0; i < dataPoints.length; i++) {
            workPoints[i] = new Point3d(dataPoints[i]);
            rotMatrix.transform(workPoints[i]);
            workPoints[i].add(transVector);
        }


        double error = 0.0;
        for (int i = 0; i < dist_order_count; i++) {
            int j = dist_order[i]; // = i if unsorted
            //if (corresp[j] >= 0) {
            error += workPoints[j].distanceSquared(modelPoints[corresp[j]]);
            //c++;
            //}
        }
        if (dist_order_count > 0) {
            error /= (double) dist_order_count;
        }

        // System.out.println("inside getMeanSquaredEuklid: error =  " + error);
        return error;
    }

}
