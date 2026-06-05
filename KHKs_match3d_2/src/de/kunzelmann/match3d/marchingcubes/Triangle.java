/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.marchingcubes;

/**
 * Represents a triangle facet with three vertices in 3D space.
 *
 * <p>This is the output primitive of the marching cubes algorithm,
 * representing a piece of the isosurface.
 *
 * @see Vertex
 * @see MarchingCubes
 */
public class Triangle {

    /** First vertex of the triangle. */
    public Vertex p1;

    /** Second vertex of the triangle. */
    public Vertex p2;

    /** Third vertex of the triangle. */
    public Vertex p3;

    /**
     * Creates a triangle with the specified vertices.
     *
     * @param p1 the first vertex
     * @param p2 the second vertex
     * @param p3 the third vertex
     */
    public Triangle(Vertex p1, Vertex p2, Vertex p3) {
        this.p1 = p1;
        this.p2 = p2;
        this.p3 = p3;
    }

    /**
     * Computes the normal vector of this triangle using the cross product.
     *
     * <p>The normal is computed as (p2 - p1) x (p3 - p1), following the
     * right-hand rule for vertex ordering.
     *
     * @return the normal vector (not normalized)
     */
    public Vertex computeNormal() {
        Vertex edge1 = new Vertex(p2.x - p1.x, p2.y - p1.y, p2.z - p1.z);
        Vertex edge2 = new Vertex(p3.x - p1.x, p3.y - p1.y, p3.z - p1.z);
        return edge1.crossProduct(edge2);
    }

    /**
     * Checks if this triangle has all vertices at the origin (degenerate).
     *
     * @return true if all vertex coordinates are zero
     */
    public boolean isDegenerate() {
        return p1.x == 0 && p1.y == 0 && p1.z == 0 &&
               p2.x == 0 && p2.y == 0 && p2.z == 0 &&
               p3.x == 0 && p3.y == 0 && p3.z == 0;
    }
}
