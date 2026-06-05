/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

/**
 * Edge defined by two vertex indices for Delaunay triangulation.
 *
 * <p>The "I" prefix indicates this is an indexed edge, storing references
 * to vertices by their array indices rather than storing coordinates directly.
 * An index of -1 indicates an uninitialized or deleted edge.
 *
 * @see triangulate
 * @see XYZ
 */
public class IEDGE {

    /** Index of the first vertex, or -1 if uninitialized/deleted. */
    public int p1;

    /** Index of the second vertex, or -1 if uninitialized/deleted. */
    public int p2;

    /**
     * Creates an uninitialized edge with both indices set to -1.
     */
    public IEDGE() {
        p1 = -1;
        p2 = -1;
    }
}
