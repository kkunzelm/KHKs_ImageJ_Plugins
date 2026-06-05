/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.marchingcubes;

/**
 * Represents a grid cell (voxel) in the marching cubes algorithm.
 *
 * <p>A grid cell is defined by 8 vertices forming a cube. Each vertex has:
 * <ul>
 *   <li>Position coordinates (x, y, z)</li>
 *   <li>A scalar value (val) used to determine the isosurface</li>
 * </ul>
 *
 * <p>Vertex numbering convention:
 * <pre>
 *        4---------5
 *       /|        /|
 *      / |       / |
 *     7---------6  |
 *     |  0------|--1
 *     | /       | /
 *     |/        |/
 *     3---------2
 * </pre>
 *
 * @see MarchingCubes
 */
public class GridCell {

    /** Number of vertices in a cube. */
    public static final int NUM_VERTICES = 8;

    /** X coordinates of the 8 vertices. */
    public final int[] x;

    /** Y coordinates of the 8 vertices. */
    public final int[] y;

    /** Z coordinates of the 8 vertices. */
    public final int[] z;

    /** Scalar values at each vertex for isosurface determination. */
    public final int[] val;

    /**
     * Creates a new grid cell with initialized vertex arrays.
     */
    public GridCell() {
        x = new int[NUM_VERTICES];
        y = new int[NUM_VERTICES];
        z = new int[NUM_VERTICES];
        val = new int[NUM_VERTICES];
    }
}
