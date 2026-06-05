/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.marchingcubes;

/**
 * Represents an edge defined by two vertex indices in the marching cubes algorithm.
 *
 * <p>Used to track which edges of a grid cell are intersected by the isosurface.
 * Each edge connects two vertices identified by their indices (0-7).
 *
 * @see GridCell
 * @see MarchingCubes
 */
public class IndexedEdge {

    /** Index of the first vertex (0-7), or -1 if uninitialized. */
    public int p1;

    /** Index of the second vertex (0-7), or -1 if uninitialized. */
    public int p2;

    /**
     * Creates a new uninitialized edge with both indices set to -1.
     */
    public IndexedEdge() {
        p1 = -1;
        p2 = -1;
    }

    /**
     * Creates a new edge connecting two vertices.
     *
     * @param p1 index of the first vertex
     * @param p2 index of the second vertex
     */
    public IndexedEdge(int p1, int p2) {
        this.p1 = p1;
        this.p2 = p2;
    }
}
