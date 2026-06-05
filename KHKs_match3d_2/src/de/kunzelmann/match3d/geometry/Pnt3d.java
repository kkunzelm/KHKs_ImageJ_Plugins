/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d.geometry;

/**
 * Simple 3D point class with basic geometric operations.
 * Based on javax.vecmath Tuple3d and Point3d.
 *
 * @author kkunzelm
 */
public class Pnt3d {
    public double x, y, z;

    public Pnt3d(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        // System.out.println("Point3d: " + x + " / " + y + " / " + z);
    }

    /* Returns the square of the distance between this point and point p1.
    * @param p1 the other point
    * @return the square of the distance
    */
    public final double distanceSquared(Pnt3d p1) {
        double dx, dy, dz;

        dx = this.x - p1.x;
        dy = this.y - p1.y;
        dz = this.z - p1.z;
        return (dx * dx + dy * dy + dz * dz);
    }

    /**
    * Sets the value of this tuple to the sum of tuples t1 and t2.
    * @param t1 the first tuple
    * @param t2 the second tuple
    */
    public final void add(Pnt3d t1, Pnt3d t2) {
        this.x = t1.x + t2.x;
        this.y = t1.y + t2.y;
        this.z = t1.z + t2.z;
    }


    /**
     * Sets the value of this tuple to the sum of itself and t1.
     * @param t1 the other tuple
     */
    public final void add(Pnt3d t1) {
        this.x += t1.x;
        this.y += t1.y;
        this.z += t1.z;
    }

    /**
     * Sets the value of this tuple to the difference of tuples
     * t1 and t2 (this = t1 - t2).
     * @param t1 the first tuple
     * @param t2 the second tuple
     */
    public final void sub(Pnt3d t1, Pnt3d t2) {
        this.x = t1.x - t2.x;
        this.y = t1.y - t2.y;
        this.z = t1.z - t2.z;
    }

    /**
     * Sets the value of this tuple to the difference
     * of itself and t1 (this = this - t1).
     * @param t1 the other tuple
     */
    public final void sub(Pnt3d t1) {
        this.x -= t1.x;
        this.y -= t1.y;
        this.z -= t1.z;
    }

    /**
    * Sets the value of this tuple to the specified xyz coordinates.
    * @param x the x coordinate
    * @param y the y coordinate
    * @param z the z coordinate
    */
    public final void set(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /**
     * Sets the value of this tuple to the scalar multiplication
     * of itself.
     * @param s the scalar value
     */
    public final void scale(double s) {
        this.x *= s;
        this.y *= s;
        this.z *= s;
    }

    /**
     * Sets the value of this tuple to the value of the xyz coordinates
     * located in the array of length 3.
     * @param t the array of length 3 containing xyz in order
     */
    public final void set(double[] t) {
        this.x = t[0];
        this.y = t[1];
        this.z = t[2];
    }


}


