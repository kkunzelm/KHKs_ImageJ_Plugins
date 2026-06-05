/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.marchingcubes;

/**
 * Represents a triangle defined by three vertex indices.
 *
 * <p>Used in the marching cubes algorithm to reference triangle vertices
 * by their indices rather than storing the actual coordinates. This is
 * useful for lookup tables and mesh connectivity.
 *
 * @see Triangle
 * @see MarchingCubes
 */
public class IndexedTriangle {

    /** Index of the first vertex. */
    public int p1;

    /** Index of the second vertex. */
    public int p2;

    /** Index of the third vertex. */
    public int p3;

    /**
     * Creates a new indexed triangle with uninitialized indices.
     */
    public IndexedTriangle() {
    }

    /**
     * Creates a new indexed triangle with the specified vertex indices.
     *
     * @param p1 index of the first vertex
     * @param p2 index of the second vertex
     * @param p3 index of the third vertex
     */
    public IndexedTriangle(int p1, int p2, int p3) {
        this.p1 = p1;
        this.p2 = p2;
        this.p3 = p3;
    }
}
