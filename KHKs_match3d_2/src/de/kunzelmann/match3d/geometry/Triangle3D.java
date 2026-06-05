/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.geometry;

import static java.lang.Math.*;

/**
 * A triangle in 3D space with ray intersection testing capabilities.
 * Uses barycentric coordinates for efficient point-in-triangle tests.
 *
 * <p>The triangle is defined by three vertices and supports:
 * <ul>
 *   <li>Ray-triangle intersection testing</li>
 *   <li>Bounding box calculation</li>
 *   <li>Normal vector computation</li>
 * </ul>
 *
 * @author Peter Hofmann (original raytracing code)
 * @see Ray
 * @see <a href="http://www.blackpawn.com/texts/pointinpoly/default.html">Point in Triangle</a>
 */
public class Triangle3D {

    /** Epsilon for parallel ray detection */
    private static final double PARALLEL_EPSILON = 1e-15;

    /** Ray parameter at intersection point (distance along ray) */
    private double intersectionDistance;

    // Pre-computed plane and barycentric coordinate parameters
    private Vec3 normal;
    private Vec3 uBeta, uGamma;
    private double planeD, kBeta, kGamma;

    // Triangle vertices
    private Vec3 vertex0, vertex1, vertex2;

    /**
     * Initializes the triangle with the given vertices.
     * Pre-computes plane equation and barycentric coordinate parameters
     * for efficient intersection testing.
     *
     * @param vertices array of exactly 3 vertices defining the triangle
     */
    public void makeTriangle3D(Vec3[] vertices) {
        vertex0 = vertices[0];
        vertex1 = vertices[1];
        vertex2 = vertices[2];

        // Compute edge vectors from vertex0
        Vec3 edge1 = vertices[1].minus(vertices[0]);
        Vec3 edge2 = vertices[2].minus(vertices[0]);

        // Compute plane equation: normal · point = d
        normal = edge1.cross(edge2);
        normal.normalize();
        planeD = normal.dot(vertices[0]);

        // Pre-compute barycentric coordinate factors for faster intersection testing
        // Based on: Real-Time Collision Detection by Christer Ericson
        double e1e1 = edge1.dot(edge1);
        double e1e2 = edge1.dot(edge2);
        double e2e2 = edge2.dot(edge2);
        double invDenom = 1.0 / (e2e2 * e1e1 - e1e2 * e1e2);

        double e1e1D = e1e1 * invDenom;
        double e1e2D = e1e2 * invDenom;
        double e2e2D = e2e2 * invDenom;

        uBeta = edge1.times(e2e2D).minus(edge2.times(e1e2D));
        uGamma = edge2.times(e1e1D).minus(edge1.times(e1e2D));
        kBeta = -vertices[0].dot(uBeta);
        kGamma = -vertices[0].dot(uGamma);
    }

    /**
     * Returns the ray parameter (distance) at the last intersection point.
     *
     * @return the intersection distance, or undefined if no intersection
     */
    public double getAlpha() {
        return intersectionDistance;
    }

    /**
     * Returns the triangle's unit normal vector.
     *
     * @return the normal vector
     */
    public Vec3 getNormal() {
        return normal;
    }

    /** @return the first vertex of the triangle */
    public Vec3 getVertex0() {
        return vertex0;
    }

    /** @return the second vertex of the triangle */
    public Vec3 getVertex1() {
        return vertex1;
    }

    /** @return the third vertex of the triangle */
    public Vec3 getVertex2() {
        return vertex2;
    }

    /**
     * Returns the center of the triangle's bounding box.
     * Note: This is NOT the geometric centroid of the triangle.
     *
     * @return the bounding box center
     */
    public Vec3 getBoundingBoxCenter() {
        double[] bb = getBoundingBox();
        return new Vec3(
                   bb[0] + (bb[1] - bb[0]) / 2,
                   bb[2] + (bb[3] - bb[2]) / 2,
                   bb[4] + (bb[5] - bb[4]) / 2
               );
    }

    /**
     * Computes the axis-aligned bounding box of the triangle.
     *
     * @return array of 6 doubles: [minX, maxX, minY, maxY, minZ, maxZ]
     */
    public double[] getBoundingBox() {
        double minX = min(vertex0.x, min(vertex1.x, vertex2.x));
        double maxX = max(vertex0.x, max(vertex1.x, vertex2.x));
        double minY = min(vertex0.y, min(vertex1.y, vertex2.y));
        double maxY = max(vertex0.y, max(vertex1.y, vertex2.y));
        double minZ = min(vertex0.z, min(vertex1.z, vertex2.z));
        double maxZ = max(vertex0.z, max(vertex1.z, vertex2.z));

        return new double[] {minX, maxX, minY, maxY, minZ, maxZ};
    }

    /**
     * Tests for intersection between the given ray and this triangle.
     *
     * <p>Uses the pre-computed plane equation and barycentric coordinates
     * for efficient testing. The intersection distance can be retrieved
     * via {@link #getAlpha()} after a successful test.
     *
     * @param ray the ray to test
     * @return the intersection point, or null if no intersection
     */
    public Vec3 intersectionTest(Ray ray) {
        // Check if ray is parallel to the triangle plane
        double rayDotNormal = ray.direction.dot(normal);
        if (abs(rayDotNormal) < PARALLEL_EPSILON) {
            return null;  // Ray is parallel to plane
        }

        // Calculate intersection distance along ray
        // intersectionDistance > 0: intersection in front of ray origin
        // intersectionDistance < 0: intersection behind ray origin
        intersectionDistance = (planeD - ray.origin.dot(normal)) / rayDotNormal;

        // Find intersection point on the plane
        Vec3 intersectionPoint = ray.evaluate(intersectionDistance);

        // Check if point is inside triangle using barycentric coordinates
        // Point is inside if alpha, beta, gamma are all >= 0 and sum to 1
        double beta = uBeta.dot(intersectionPoint) + kBeta;
        if (beta < 0.0) {
            return null;
        }

        double gamma = uGamma.dot(intersectionPoint) + kGamma;
        if (gamma < 0.0) {
            return null;
        }

        double alpha = 1 - beta - gamma;
        if (alpha < 0.0) {
            return null;
        }

        // Intersection found - barycentric coordinates (alpha, beta, gamma)
        // could be used for texture mapping or interpolation
        return intersectionPoint;
    }
}
