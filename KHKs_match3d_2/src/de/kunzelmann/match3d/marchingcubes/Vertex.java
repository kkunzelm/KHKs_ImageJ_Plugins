/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.marchingcubes;

/**
 * Represents a 3D vertex (point) with double-precision coordinates.
 *
 * <p>Used by the marching cubes algorithm to represent interpolated
 * points where the isosurface intersects grid cell edges.
 */
public class Vertex {

    /** X coordinate. */
    public double x;

    /** Y coordinate. */
    public double y;

    /** Z coordinate. */
    public double z;

    /**
     * Creates a vertex at the origin (0, 0, 0).
     */
    public Vertex() {
    }

    /**
     * Creates a vertex at the specified coordinates.
     *
     * @param x the x coordinate
     * @param y the y coordinate
     * @param z the z coordinate
     */
    public Vertex(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /**
     * Computes the cross product of this vertex (as a vector) with another.
     *
     * @param other the other vector
     * @return a new vertex representing the cross product
     */
    public Vertex crossProduct(Vertex other) {
        return new Vertex(
            this.y * other.z - this.z * other.y,
            this.z * other.x - this.x * other.z,
            this.x * other.y - this.y * other.x
        );
    }

    @Override
    public String toString() {
        return String.format("Vertex(%.4f, %.4f, %.4f)", x, y, z);
    }
}
