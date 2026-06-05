/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

/**
 * Triangle defined by three vertex indices for Delaunay triangulation.
 *
 * <p>The "I" prefix indicates this is an indexed triangle, storing references
 * to vertices by their array indices rather than storing coordinates directly.
 *
 * @see triangulate
 * @see XYZ
 */
public class ITRIANGLE {

    /** Index of the first vertex. */
    public int p1;

    /** Index of the second vertex. */
    public int p2;

    /** Index of the third vertex. */
    public int p3;

    /**
     * Creates an uninitialized indexed triangle.
     */
    public ITRIANGLE() {
    }
}
