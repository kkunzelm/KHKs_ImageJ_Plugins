/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

/**
 * Enum representing the available ICP algorithm variants.
 *
 * <p>Two methods are supported:
 * <ul>
 *   <li><b>Point-to-Point (Besl &amp; McKay 1992):</b> Minimizes the sum of squared
 *       Euclidean distances between corresponding points. Uses SVD for rotation
 *       estimation. Robust and well-established, but may converge slowly on
 *       smooth surfaces.</li>
 *   <li><b>Point-to-Plane (Neugebauer 1991):</b> Minimizes the sum of squared
 *       distances along surface normals. Uses linearized rotation (small angle
 *       approximation) and solves a 6x6 linear system. Converges faster on
 *       smooth surfaces where tangential sliding is common.</li>
 * </ul>
 *
 * @author Karl-Heinz Kunzelmann
 * @see ICPAlgorithm2014
 * @see ICPPointToPlane
 */
public enum ICPAlgorithmType {

    /**
     * Point-to-Point ICP (Besl &amp; McKay 1992).
     * Minimizes Euclidean distance between corresponding points.
     */
    POINT_TO_POINT("Point-to-Point (Besl & McKay)"),

    /**
     * Point-to-Plane ICP (Neugebauer 1991).
     * Minimizes distance along surface normals for faster convergence.
     */
    POINT_TO_PLANE("Point-to-Plane (Neugebauer)");

    private final String displayName;

    ICPAlgorithmType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the human-readable display name for use in UI elements.
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns all display names as an array for use in dialog choices.
     *
     * @return array of display names
     */
    public static String[] getDisplayNames() {
        ICPAlgorithmType[] values = values();
        String[] names = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            names[i] = values[i].displayName;
        }
        return names;
    }

    /**
     * Returns the enum value for the given display name.
     *
     * @param displayName the display name to look up
     * @return the corresponding enum value
     * @throws IllegalArgumentException if no matching value is found
     */
    public static ICPAlgorithmType fromDisplayName(String displayName) {
        for (ICPAlgorithmType type : values()) {
            if (type.displayName.equals(displayName)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown ICP algorithm type: " + displayName);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
