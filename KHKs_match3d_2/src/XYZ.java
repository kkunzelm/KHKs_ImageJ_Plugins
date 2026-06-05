/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

/**
 * Simple 3D point/vertex structure for Delaunay triangulation.
 *
 * <p>This class is used by the triangulate algorithm for storing vertex
 * coordinates. For the Marching Cubes algorithm, see the Vertex class
 * in the de.kunzelmann.match3d.marchingcubes package.
 *
 * @see triangulate
 */
public class XYZ {

    /** X coordinate. */
    public double x;

    /** Y coordinate. */
    public double y;

    /** Z coordinate. */
    public double z;

    /**
     * Creates an uninitialized point.
     */
    public XYZ() {
    }

    /**
     * Creates a point with the specified coordinates.
     *
     * @param x the x coordinate
     * @param y the y coordinate
     * @param z the z coordinate
     */
    public XYZ(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }
}
