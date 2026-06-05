/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

/**
 * Enum representing the rotation representation used in Point-to-Plane ICP.
 *
 * <p>Two methods are supported:
 * <ul>
 *   <li><b>Euler Angles (Approximation):</b> Uses ZYX Euler angles with direct
 *       angle addition for incremental updates. This is a small-angle approximation
 *       that works well with damping but may be less accurate for larger rotations.</li>
 *   <li><b>Quaternion (Exact Composition):</b> Uses unit quaternions for rotation
 *       representation. Incremental updates are computed via proper quaternion
 *       multiplication, which is mathematically exact and avoids gimbal lock issues.
 *       Recommended for larger misalignments or when higher accuracy is needed.</li>
 * </ul>
 *
 * @author Karl-Heinz Kunzelmann
 * @see ICPPointToPlane
 */
public enum RotationRepresentation {

    /**
     * Euler angle representation with direct angle addition.
     * Uses ZYX convention (yaw-pitch-roll).
     * Simple and fast, but uses small-angle approximation for updates.
     */
    EULER_ANGLES("Euler Angles (Approximation)"),

    /**
     * Quaternion representation with exact rotation composition.
     * Avoids gimbal lock and provides mathematically exact updates.
     * Recommended for larger rotations or higher accuracy requirements.
     */
    QUATERNION("Quaternion (Exact Composition)");

    private final String displayName;

    RotationRepresentation(String displayName) {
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
        RotationRepresentation[] values = values();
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
    public static RotationRepresentation fromDisplayName(String displayName) {
        for (RotationRepresentation type : values()) {
            if (type.displayName.equals(displayName)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown rotation representation: " + displayName);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
