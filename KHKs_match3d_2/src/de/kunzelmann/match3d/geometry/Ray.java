/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.geometry;

/**
 * A ray in 3D space, defined by an origin point and a direction vector.
 * Used for ray-triangle intersection tests in surface reconstruction.
 *
 * <p>The ray is parameterized as: P(t) = origin + t * direction
 *
 * @author Peter Hofmann (original), modified for Match3D
 * @see Triangle3D#intersectionTest(Ray)
 */
public class Ray {

    /** Small epsilon for correcting ray origin to avoid self-intersection artifacts */
    public static final double CORRECTION_EPSILON = 1e-7;

    /** Origin point of the ray */
    public Vec3 origin;

    /** Normalized direction vector of the ray */
    public Vec3 direction;

    /**
     * Creates a new ray from the given origin and direction.
     * The direction is automatically normalized and the origin is shifted
     * slightly along the direction to avoid numerical self-intersection issues.
     *
     * @param origin    starting point of the ray
     * @param direction direction vector (will be normalized)
     */
    public Ray(Vec3 origin, Vec3 direction) {
        this.origin = new Vec3(origin);
        this.direction = direction;
        this.direction.normalize();

        // Shift origin slightly along direction to avoid rounding errors
        // that could cause self-intersection with the surface we're casting from
        this.origin.x += (this.direction.x * CORRECTION_EPSILON);
        this.origin.y += (this.direction.y * CORRECTION_EPSILON);
        this.origin.z += (this.direction.z * CORRECTION_EPSILON);
    }

    /**
     * Evaluates the ray at parameter t, returning the point P(t) = origin + t * direction.
     *
     * @param t the parameter value (distance along the ray direction)
     * @return the point at distance t from the origin along the ray direction
     */
    public Vec3 evaluate(double t) {
        Vec3 point = new Vec3(origin);
        point.x += (direction.x * t);
        point.y += (direction.y * t);
        point.z += (direction.z * t);
        return point;
    }

    @Override
    public String toString() {
        return "Ray(origin=" + origin + ", direction=" + direction + ")";
    }
}
