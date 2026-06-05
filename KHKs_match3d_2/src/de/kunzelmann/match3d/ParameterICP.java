/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

/**
 * Configuration parameters for ICP (Iterative Closest Point) refinement.
 * Controls outlier rejection strategies and convergence thresholds.
 *
 * <p>Use the {@link Builder} for convenient construction:
 * <pre>{@code
 * ParameterICP params = ParameterICP.builder()
 *     .useStandardDeviation(2.5)
 *     .usePercentileClip(0.90)
 *     .minimumValidPoints(800)
 *     .build();
 * }</pre>
 *
 * @author Karl-Heinz Kunzelmann
 * @see ICPAlgorithm2014
 */
public class ParameterICP {

    /**
     * Refinement schemes for outlier rejection in ICP algorithm.
     */
    public enum RefinementScheme {
        /**
         * No refinement - use all point correspondences.
         */
        NONE,

        /**
         * Clamp: Reject points with distance greater than (parameter * median distance).
         * Similar to percentile clipping but uses a statistical measure based on the median.
         */
        CLAMP,

        /**
         * Standard Deviation: Reject points with distance greater than (mean + parameter * stdDev).
         * Proper statistical outlier rejection using Gaussian distribution assumption.
         */
        STANDARD_DEVIATION,

        /**
         * Percentile Clip: Keep only the lowest percentage of distances.
         * E.g., parameter=0.75 keeps the 75% of point pairs with smallest distances.
         */
        PERCENTILE_CLIP,

        /**
         * Sparse: Use only every Nth point to speed up computation.
         * Parameter specifies the sampling rate (0.5 = use every other point).
         */
        SPARSE,

        /**
         * Unique: Allow only one-to-one correspondences.
         * Each model point can only be matched to one data point.
         * Warning: This is computationally expensive.
         */
        UNIQUE
    }

    // Refinement flags
    private final boolean refineClamp;
    private final boolean refineSd;
    private final boolean refineClip;
    private final boolean refineSparse;
    private final boolean refineUnique;

    // Refinement parameters
    private final double refineClampPar;
    private final double refineSdPar;
    private final double refineClipPar;
    private final double refineSparsePar;

    // Convergence criteria
    private final int minimumValidPoints;

    // Algorithm type
    private final ICPAlgorithmType algorithmType;

    // Rotation representation for Point-to-Plane ICP
    private final RotationRepresentation rotationRepresentation;

    /**
     * Creates ICP parameters with the specified settings.
     * Prefer using {@link #builder()} for cleaner construction.
     *
     * @param refineClamp      enable clamp-based outlier rejection
     * @param refineClampPar   multiplier for median distance threshold
     * @param refineSd         enable standard deviation-based outlier rejection
     * @param refineSdPar      number of standard deviations for threshold
     * @param refineClip       enable percentile-based clipping
     * @param refineClipPar    percentile to keep (0.0-1.0)
     * @param refineSparse     enable sparse sampling
     * @param refineSparsePar  sampling rate (0.0-1.0)
     * @param refineUnique     enable unique correspondence constraint
     * @param minimumValidPoints minimum number of valid point pairs required
     */
    public ParameterICP(boolean refineClamp, double refineClampPar,
                        boolean refineSd, double refineSdPar,
                        boolean refineClip, double refineClipPar,
                        boolean refineSparse, double refineSparsePar,
                        boolean refineUnique, int minimumValidPoints) {
        this(refineClamp, refineClampPar, refineSd, refineSdPar,
             refineClip, refineClipPar, refineSparse, refineSparsePar,
             refineUnique, minimumValidPoints, ICPAlgorithmType.POINT_TO_POINT,
             RotationRepresentation.EULER_ANGLES);
    }

    /**
     * Creates ICP parameters with the specified settings including algorithm type.
     *
     * @param refineClamp      enable clamp-based outlier rejection
     * @param refineClampPar   multiplier for median distance threshold
     * @param refineSd         enable standard deviation-based outlier rejection
     * @param refineSdPar      number of standard deviations for threshold
     * @param refineClip       enable percentile-based clipping
     * @param refineClipPar    percentile to keep (0.0-1.0)
     * @param refineSparse     enable sparse sampling
     * @param refineSparsePar  sampling rate (0.0-1.0)
     * @param refineUnique     enable unique correspondence constraint
     * @param minimumValidPoints minimum number of valid point pairs required
     * @param algorithmType    the ICP algorithm variant to use
     */
    public ParameterICP(boolean refineClamp, double refineClampPar,
                        boolean refineSd, double refineSdPar,
                        boolean refineClip, double refineClipPar,
                        boolean refineSparse, double refineSparsePar,
                        boolean refineUnique, int minimumValidPoints,
                        ICPAlgorithmType algorithmType) {
        this(refineClamp, refineClampPar, refineSd, refineSdPar,
             refineClip, refineClipPar, refineSparse, refineSparsePar,
             refineUnique, minimumValidPoints, algorithmType,
             RotationRepresentation.EULER_ANGLES);
    }

    /**
     * Creates ICP parameters with the specified settings including algorithm type
     * and rotation representation.
     *
     * @param refineClamp      enable clamp-based outlier rejection
     * @param refineClampPar   multiplier for median distance threshold
     * @param refineSd         enable standard deviation-based outlier rejection
     * @param refineSdPar      number of standard deviations for threshold
     * @param refineClip       enable percentile-based clipping
     * @param refineClipPar    percentile to keep (0.0-1.0)
     * @param refineSparse     enable sparse sampling
     * @param refineSparsePar  sampling rate (0.0-1.0)
     * @param refineUnique     enable unique correspondence constraint
     * @param minimumValidPoints minimum number of valid point pairs required
     * @param algorithmType    the ICP algorithm variant to use
     * @param rotationRepresentation the rotation representation for Point-to-Plane ICP
     */
    public ParameterICP(boolean refineClamp, double refineClampPar,
                        boolean refineSd, double refineSdPar,
                        boolean refineClip, double refineClipPar,
                        boolean refineSparse, double refineSparsePar,
                        boolean refineUnique, int minimumValidPoints,
                        ICPAlgorithmType algorithmType,
                        RotationRepresentation rotationRepresentation) {
        this.refineClamp = refineClamp;
        this.refineClampPar = refineClampPar;
        this.refineSd = refineSd;
        this.refineSdPar = refineSdPar;
        this.refineClip = refineClip;
        this.refineClipPar = refineClipPar;
        this.refineSparse = refineSparse;
        this.refineSparsePar = refineSparsePar;
        this.refineUnique = refineUnique;
        this.minimumValidPoints = minimumValidPoints;
        this.algorithmType = algorithmType;
        this.rotationRepresentation = rotationRepresentation;
    }

    /**
     * Private constructor for builder.
     */
    private ParameterICP(Builder builder) {
        this.refineClamp = builder.refineClamp;
        this.refineClampPar = builder.refineClampPar;
        this.refineSd = builder.refineSd;
        this.refineSdPar = builder.refineSdPar;
        this.refineClip = builder.refineClip;
        this.refineClipPar = builder.refineClipPar;
        this.refineSparse = builder.refineSparse;
        this.refineSparsePar = builder.refineSparsePar;
        this.refineUnique = builder.refineUnique;
        this.minimumValidPoints = builder.minimumValidPoints;
        this.algorithmType = builder.algorithmType;
        this.rotationRepresentation = builder.rotationRepresentation;
    }

    /**
     * Creates a new builder for ParameterICP.
     *
     * @return a new Builder instance with default values
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates default parameters using standard deviation-based refinement.
     *
     * @return default ICP parameters
     */
    public static ParameterICP defaults() {
        return builder()
               .useStandardDeviation(2.5)
               .minimumValidPoints(800)
               .build();
    }

    // ========== Getters ==========

    /** @return true if clamp-based outlier rejection is enabled */
    public boolean getRefineClamp() {
        return refineClamp;
    }

    /** @return true if standard deviation-based outlier rejection is enabled */
    public boolean getRefineSd() {
        return refineSd;
    }

    /** @return true if percentile-based clipping is enabled */
    public boolean getRefineClip() {
        return refineClip;
    }

    /** @return true if sparse sampling is enabled */
    public boolean getRefineSparse() {
        return refineSparse;
    }

    /** @return true if unique correspondence constraint is enabled */
    public boolean getRefineUnique() {
        return refineUnique;
    }

    /** @return the clamp threshold multiplier */
    public double getRefineClampPar() {
        return refineClampPar;
    }

    /** @return the number of standard deviations for threshold */
    public double getRefineSdPar() {
        return refineSdPar;
    }

    /** @return the percentile to keep (0.0-1.0) */
    public double getRefineClipPar() {
        return refineClipPar;
    }

    /** @return the sparse sampling rate */
    public double getRefineSparsePar() {
        return refineSparsePar;
    }

    /** @return the minimum number of valid point pairs required */
    public int getMinValidPoints() {
        return minimumValidPoints;
    }

    /** @return the ICP algorithm type to use */
    public ICPAlgorithmType getAlgorithmType() {
        return algorithmType;
    }

    /** @return the rotation representation for Point-to-Plane ICP */
    public RotationRepresentation getRotationRepresentation() {
        return rotationRepresentation;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("ParameterICP {\n");
        sb.append("  algorithm = ").append(algorithmType.getDisplayName()).append("\n");
        if (algorithmType == ICPAlgorithmType.POINT_TO_PLANE) {
            sb.append("  rotation = ").append(rotationRepresentation.getDisplayName()).append("\n");
        }
        if (refineClamp) {
            sb.append("  CLAMP: threshold = ").append(refineClampPar).append(" * median\n");
        }
        if (refineSd) {
            sb.append("  STD_DEV: threshold = mean + ").append(refineSdPar).append(" * stdDev\n");
        }
        if (refineClip) {
            sb.append("  PERCENTILE: keep ").append(refineClipPar * 100).append("% lowest distances\n");
        }
        if (refineSparse) {
            sb.append("  SPARSE: sampling rate = ").append(refineSparsePar).append("\n");
        }
        if (refineUnique) {
            sb.append("  UNIQUE: one-to-one correspondences only\n");
        }
        sb.append("  minimumValidPoints = ").append(minimumValidPoints).append("\n");
        sb.append("}");
        return sb.toString();
    }

    /**
     * Builder for constructing ParameterICP instances with a fluent API.
     *
     * <p>Example usage:
     * <pre>{@code
     * ParameterICP params = ParameterICP.builder()
     *     .useStandardDeviation(2.5)
     *     .minimumValidPoints(1000)
     *     .build();
     * }</pre>
     */
    public static class Builder {
        private boolean refineClamp = false;
        private double refineClampPar = 3.0;
        private boolean refineSd = false;
        private double refineSdPar = 2.5;
        private boolean refineClip = false;
        private double refineClipPar = 0.90;
        private boolean refineSparse = false;
        private double refineSparsePar = 0.5;
        private boolean refineUnique = false;
        private int minimumValidPoints = 800;
        private ICPAlgorithmType algorithmType = ICPAlgorithmType.POINT_TO_POINT;
        private RotationRepresentation rotationRepresentation = RotationRepresentation.EULER_ANGLES;

        /**
         * Enable clamp-based outlier rejection.
         * Rejects points with distance greater than (parameter * median distance).
         *
         * @param medianMultiplier multiplier for median distance (e.g., 3.0)
         * @return this builder
         */
        public Builder useClamp(double medianMultiplier) {
            this.refineClamp = true;
            this.refineClampPar = medianMultiplier;
            return this;
        }

        /**
         * Enable standard deviation-based outlier rejection.
         * Rejects points with distance greater than (mean + parameter * stdDev).
         *
         * @param stdDevMultiplier number of standard deviations (e.g., 2.5)
         * @return this builder
         */
        public Builder useStandardDeviation(double stdDevMultiplier) {
            this.refineSd = true;
            this.refineSdPar = stdDevMultiplier;
            return this;
        }

        /**
         * Enable percentile-based clipping.
         * Keeps only the specified percentage of point pairs with lowest distances.
         *
         * @param percentile fraction to keep (0.0-1.0, e.g., 0.90 for 90%)
         * @return this builder
         */
        public Builder usePercentileClip(double percentile) {
            if (percentile <= 0.0 || percentile > 1.0) {
                throw new IllegalArgumentException("Percentile must be in range (0.0, 1.0]");
            }
            this.refineClip = true;
            this.refineClipPar = percentile;
            return this;
        }

        /**
         * Enable sparse sampling to speed up computation.
         *
         * @param samplingRate fraction of points to use (0.0-1.0)
         * @return this builder
         */
        public Builder useSparse(double samplingRate) {
            if (samplingRate <= 0.0 || samplingRate > 1.0) {
                throw new IllegalArgumentException("Sampling rate must be in range (0.0, 1.0]");
            }
            this.refineSparse = true;
            this.refineSparsePar = samplingRate;
            return this;
        }

        /**
         * Enable unique correspondence constraint.
         * Warning: This is computationally expensive for large point clouds.
         *
         * @return this builder
         */
        public Builder useUnique() {
            this.refineUnique = true;
            return this;
        }

        /**
         * Set the minimum number of valid point pairs required for convergence.
         *
         * @param minPoints minimum number of valid points
         * @return this builder
         */
        public Builder minimumValidPoints(int minPoints) {
            if (minPoints < 1) {
                throw new IllegalArgumentException("Minimum valid points must be at least 1");
            }
            this.minimumValidPoints = minPoints;
            return this;
        }

        /**
         * Set the ICP algorithm type to use.
         *
         * @param type the algorithm type (Point-to-Point or Point-to-Plane)
         * @return this builder
         */
        public Builder algorithmType(ICPAlgorithmType type) {
            if (type == null) {
                throw new IllegalArgumentException("Algorithm type must not be null");
            }
            this.algorithmType = type;
            return this;
        }

        /**
         * Set the rotation representation for Point-to-Plane ICP.
         *
         * <p>This setting only affects the Point-to-Plane algorithm:
         * <ul>
         *   <li>{@link RotationRepresentation#EULER_ANGLES}: Uses small-angle
         *       approximation with direct angle addition. Fast but approximate.</li>
         *   <li>{@link RotationRepresentation#QUATERNION}: Uses exact quaternion
         *       composition. More accurate for larger rotations.</li>
         * </ul>
         *
         * @param representation the rotation representation to use
         * @return this builder
         */
        public Builder rotationRepresentation(RotationRepresentation representation) {
            if (representation == null) {
                throw new IllegalArgumentException("Rotation representation must not be null");
            }
            this.rotationRepresentation = representation;
            return this;
        }

        /**
         * Build the ParameterICP instance.
         *
         * @return a new ParameterICP with the configured settings
         */
        public ParameterICP build() {
            return new ParameterICP(this);
        }
    }

    // ========== Legacy Setters (for backwards compatibility) ==========
    // Note: These create new instances since fields are now final.
    // Consider removing these in future versions.

    /** @deprecated Use {@link Builder} instead */
    @Deprecated
    public ParameterICP withRefineClamp(boolean enabled) {
        return new ParameterICP(enabled, refineClampPar, refineSd, refineSdPar,
                                refineClip, refineClipPar, refineSparse, refineSparsePar, refineUnique, minimumValidPoints);
    }

    /** @deprecated Use {@link Builder} instead */
    @Deprecated
    public ParameterICP withRefineSd(boolean enabled) {
        return new ParameterICP(refineClamp, refineClampPar, enabled, refineSdPar,
                                refineClip, refineClipPar, refineSparse, refineSparsePar, refineUnique, minimumValidPoints);
    }

    /** @deprecated Use {@link Builder} instead */
    @Deprecated
    public ParameterICP withRefineClip(boolean enabled) {
        return new ParameterICP(refineClamp, refineClampPar, refineSd, refineSdPar,
                                enabled, refineClipPar, refineSparse, refineSparsePar, refineUnique, minimumValidPoints);
    }

    /** @deprecated Use {@link Builder} instead */
    @Deprecated
    public ParameterICP withRefineSparse(boolean enabled) {
        return new ParameterICP(refineClamp, refineClampPar, refineSd, refineSdPar,
                                refineClip, refineClipPar, enabled, refineSparsePar, refineUnique, minimumValidPoints);
    }

    /** @deprecated Use {@link Builder} instead */
    @Deprecated
    public ParameterICP withRefineUnique(boolean enabled) {
        return new ParameterICP(refineClamp, refineClampPar, refineSd, refineSdPar,
                                refineClip, refineClipPar, refineSparse, refineSparsePar, enabled, minimumValidPoints);
    }
}
