/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.geometry;

/*
 * 3D vector class for geometric calculations.
 * Part of raytracing utilities, used for target-to-source transformation.
 *
 * Copyright 2008, 2009, 2010 Peter Hofmann
 * http://www.uninformativ.de
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

import java.util.Random;

/**
 * A mutable 3D vector with standard geometric operations.
 *
 * <p>Provides both mutating operations ({@link #add}, {@link #scale}) and
 * non-mutating operations ({@link #plus}, {@link #times}) for flexibility.
 *
 * @author Peter Hofmann (original)
 */
public class Vec3 {

    /** X component of the vector */
    public double x;

    /** Y component of the vector */
    public double y;

    /** Z component of the vector */
    public double z;

    /**
     * Creates a vector with the specified components.
     *
     * @param x the x component
     * @param y the y component
     * @param z the z component
     */
    public Vec3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /**
     * Creates a copy of another vector.
     *
     * @param other the vector to copy
     */
    public Vec3(Vec3 other) {
        this(other.x, other.y, other.z);
    }

    /**
     * Creates a zero vector (0, 0, 0).
     */
    public Vec3() {
        this(0, 0, 0);
    }

    /**
     * Gets a component by axis index (for iteration over axes).
     *
     * @param axis 0 for x, 1 for y, 2 for z
     * @return the component value, or 0.0 for invalid axis
     */
    public double getAxis(int axis) {
        switch (axis) {
        case 0:
            return x;
        case 1:
            return y;
        case 2:
            return z;
        default:
            return 0.0;
        }
    }

    /**
     * Sets a component by axis index (for iteration over axes).
     *
     * @param axis  0 for x, 1 for y, 2 for z
     * @param value the value to set
     */
    public void setAxis(int axis, double value) {
        switch (axis) {
        case 0:
            x = value;
            break;
        case 1:
            y = value;
            break;
        case 2:
            z = value;
            break;
        }
    }

    /**
     * Adds another vector to this vector (mutating).
     *
     * @param other the vector to add
     */
    public void add(Vec3 other) {
        x += other.x;
        y += other.y;
        z += other.z;
    }

    /**
     * Subtracts another vector from this vector (mutating).
     *
     * @param other the vector to subtract
     */
    public void subtract(Vec3 other) {
        x -= other.x;
        y -= other.y;
        z -= other.z;
    }

    /**
     * Returns a new vector that is the sum of this and another vector.
     *
     * @param other the vector to add
     * @return a new vector representing this + other
     */
    public Vec3 plus(Vec3 other) {
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    /**
     * Returns a new vector that is the difference of this and another vector.
     *
     * @param other the vector to subtract
     * @return a new vector representing this - other
     */
    public Vec3 minus(Vec3 other) {
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    /**
     * Scales this vector by a scalar (mutating).
     *
     * @param scalar the scaling factor
     */
    public void scale(double scalar) {
        x *= scalar;
        y *= scalar;
        z *= scalar;
    }

    /**
     * Returns a new vector that is this vector scaled by a scalar.
     *
     * @param scalar the scaling factor
     * @return a new scaled vector
     */
    public Vec3 times(double scalar) {
        Vec3 result = new Vec3(this);
        result.scale(scalar);
        return result;
    }

    /**
     * Computes the dot product of this vector and another.
     *
     * @param other the other vector
     * @return the dot product (scalar)
     */
    public double dot(Vec3 other) {
        return x * other.x + y * other.y + z * other.z;
    }

    /**
     * Computes the cross product of this vector and another.
     *
     * @param other the other vector
     * @return a new vector representing this × other
     */
    public Vec3 cross(Vec3 other) {
        return new Vec3(
                   y * other.z - z * other.y,
                   z * other.x - x * other.z,
                   x * other.y - y * other.x
               );
    }

    /**
     * Returns the Euclidean length (magnitude) of this vector.
     *
     * @return the length
     */
    public double length() {
        return Math.sqrt(dot(this));
    }

    /**
     * Returns the squared length of this vector (faster than {@link #length()}).
     *
     * @return the squared length
     */
    public double lengthSquared() {
        return dot(this);
    }

    /**
     * Normalizes this vector to unit length (mutating).
     */
    public void normalize() {
        scale(1.0 / length());
    }

    /**
     * Returns a new unit vector in the same direction as this vector.
     *
     * @return a new normalized vector
     */
    public Vec3 normalized() {
        return times(1.0 / length());
    }

    /**
     * Returns a new vector with random Gaussian noise added.
     * Useful for anti-aliasing or stochastic sampling.
     *
     * @param epsilon the noise magnitude
     * @param random  the random number generator
     * @return a new jittered vector
     */
    public Vec3 jittered(double epsilon, Random random) {
        // nextGaussian() produces better distribution but is slower than uniform random
        return new Vec3(
                   this.x + (random.nextGaussian() * 0.5) * epsilon,
                   this.y + (random.nextGaussian() * 0.5) * epsilon,
                   this.z + (random.nextGaussian() * 0.5) * epsilon
               );
    }

    @Override
    public String toString() {
        return "Vec3(" + x + ", " + y + ", " + z + ")";
    }
}
