/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.quantigap;

import ij.*;
import ij.plugin.filter.PlugInFilter;
import ij.process.*;
import ij.gui.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.awt.Color.*;
import java.awt.geom.*;
import java.awt.Graphics;
import java.awt.Graphics2D.*;
import java.util.Vector;

/**
 * KHKs_QuantiGap - Quantitative Margin Analysis Plugin for ImageJ
 *
 * TODO: Handle scaled images - ensure coordinates are correct
 *       When zoom mode is active, convert x and y coordinates:
 *       int myx = offScreenX(e.getX());
 *       int myy = offScreenY(e.getY());
 *
 * This plugin was developed for quantitative margin analysis used in dentistry.
 *
 * The ImageJ demo "mouseListener.java" provided the initial implementation ideas.
 * MouseListener and MouseMotionListener listen for mouse events from the current image.
 * MultiColor_Graphic_Overlay.java was another valuable source.
 */
public class KHKs_QuantiGap implements PlugInFilter, MouseListener, MouseMotionListener, KeyListener {

    ImagePlus img;
    ImageCanvas ic;
    static Vector<Integer> images = new Vector<>();
    Vector<Roi> list = new Vector<>();

    // Number of points in polyline
    int np = 0;

    // Three arrays to store line data:
    //   x = x-coordinate
    //   y = y-coordinate
    //   criterionLabel as number
    // Example criteria:
    //   0 = perfect margin (potential color: green)
    //   1 = marginal gap (potential color: red)
    //   2 = artifact/not evaluable (potential color: yellow)
    int[] xCoord = new int[1000];
    int[] yCoord = new int[1000];
    int[] criterionLabel = new int[1000];
    GeneralPath[] gp = new GeneralPath[1000];

    int x1, y1;              // Starting point of line segment
    int lastx1, lasty1;      // End of last general path segment
    int lastx2, lasty2;      // Last end point of line segment before mouse was moved
    int x2, y2;              // End point of line segment
    Color c = new Color(255, 255, 255);
    Graphics2D g;

    boolean firstPoint = true;
    boolean firstPath = true;
    boolean newPath = true;

    int gpIndex = 0;         // Index for GeneralPath array

    public int setup(String arg, ImagePlus img) {
        this.img = img;
        IJ.register(KHKs_QuantiGap.class);
        return DOES_ALL + NO_CHANGES;
    }

    public void run(ImageProcessor ip) {
        Integer id = Integer.valueOf(img.getID());
        if (images.contains(id)) {
            IJ.log("Already listening to this image");
            return;
        } else {
            ImageWindow win = img.getWindow();
            ic = win.getCanvas();
            ic.addKeyListener(this);
            ic.addMouseListener(this);
            ic.addMouseMotionListener(this);

            images.addElement(id);
        }
    }

    /**
     * Adds a shape element with specified color and line width to the vector list.
     */
    void addElement(Vector<Roi> list, Shape shape, Color color, int lineWidth) {
        Roi roi = new ShapeRoi(shape);
        roi.setStrokeColor(color);
        roi.setStrokeWidth(lineWidth);
        list.addElement(roi);
    }

    public void mouseClicked(MouseEvent e) {
        // Note: mouseClicked is only triggered if mousePressed and mouseReleased
        // occur at the same position. Movement during clicking prevents evaluation.
        if (e.getClickCount() == 2) {
            lastx1 = x1;
            lasty1 = y1;
            firstPoint = true;
            addElement(list, gp[gpIndex], c, 2);
            ic.setDisplayList(list);
            gpIndex = gpIndex + 1;
        }
    }

    public void mousePressed(MouseEvent e) {
        x1 = e.getX();
        y1 = e.getY();
        xCoord[np] = x1;
        yCoord[np] = y1;
        np++;
        int offscreenX = ic.offScreenX(x1);
        int offscreenY = ic.offScreenY(y2);
        IJ.log("Mouse pressed: " + offscreenX + "," + offscreenY);

        accumulatePolyLine(x1, y1);
    }

    public void mouseReleased(MouseEvent e) {
    }

    public void mouseMoved(MouseEvent e) {
        lastx2 = x2;
        lasty2 = y2;

        x2 = e.getX();
        y2 = e.getY();

        drawLine();
    }

    public void mouseDragged(MouseEvent e) {
    }

    public void mouseExited(MouseEvent e) {
    }

    public void mouseEntered(MouseEvent e) {
    }

    /**
     * Accumulates points to build a polyline path.
     */
    private void accumulatePolyLine(int x, int y) {
        if (firstPoint && firstPath) {
            // Array initialization reference:
            // child[] children = new child[5];
            // classname[] arrayname = new classname[numberOfObjects];
            // child[0] = new child(23);  // parameterized constructor call

            gp[gpIndex] = new GeneralPath();
            gp[gpIndex].moveTo(x, y);

            firstPoint = false;
            firstPath = false;
        } else if (firstPoint) {
            gp[gpIndex] = new GeneralPath();
            gp[gpIndex].moveTo(lastx1, lasty1);
            firstPoint = false;
        } else {
            gp[gpIndex].lineTo(x, y);
        }
        ic.repaint();
    }

    /**
     * Draws a rubber-band line from the last point to the current cursor position.
     */
    public void drawLine() {
        g = (Graphics2D) ic.getGraphics();
        g.setXORMode(c);

        Line2D line1 = new Line2D.Double(10, 10, 30, 30);
        Line2D line2 = new Line2D.Double(30, 30, 80, 30);
        Line2D line3 = new Line2D.Double(80, 30, 80, 100);

        Line2D eraseLine = new Line2D.Double(x1, y1, lastx2, lasty2);
        Line2D line = new Line2D.Double(x1, y1, x2, y2);
        g.setColor(Color.blue);
        g.setStroke(new BasicStroke(4));
        g.draw(eraseLine);
        g.draw(line);
        g.draw(line1);
        g.draw(line2);
        g.draw(line3);
    }

    public void keyTyped(KeyEvent evt) {
        // Handle character input for color selection.
        // If the typed key represents a color, change the line color and redraw.

        char ch = evt.getKeyChar();

        if (ch == 'B' || ch == 'b') {
            c = Color.BLUE;
            System.out.println("B pressed " + c);
        } else if (ch == 'G' || ch == 'g') {
            c = Color.GREEN;
            System.out.println("G pressed " + c);
        } else if (ch == 'R' || ch == 'r') {
            c = Color.RED;
            System.out.println("R pressed " + c);
        } else if (ch == 'Y' || ch == 'y') {
            c = Color.YELLOW;
            System.out.println("Y pressed " + c);
        } else if (ch == 'Q' || ch == 'q') {
            System.out.println("Q (quit) pressed");
        }
    }

    public void keyPressed(KeyEvent evt) {
        // Empty method, required by the KeyListener interface
    }

    public void keyReleased(KeyEvent evt) {
        // Empty method, required by the KeyListener interface
    }
}

/*
 * Vector usage notes (reference):
 *
 * To Create a Vector:
 * Import java.util.Vector or java.util.*
 * Vectors are backed by arrays. When the array fills, a new larger array is allocated.
 *
 * Create with default initial size: Vector v = new Vector();
 * Create with initial size: Vector v = new Vector(300);
 *
 * Common Methods:
 *   v.add(o)        - adds Object o to Vector v
 *   v.add(i, o)     - inserts Object o at index i
 *   v.clear()       - removes all elements
 *   v.contains(o)   - returns true if Vector contains Object o
 *   v.get(i)        - returns object at index i
 *   v.remove(i)     - removes element at position i
 *   v.set(i, o)     - sets element at index i to o
 *   v.size()        - returns number of elements
 *   v.toArray(Object[]) - returns vector values in array
 *
 * New vs Old API:
 *   addElement(Object) -> add(Object)
 *   elementAt(int)     -> get(int)
 *   removeAllElements() -> clear()
 *
 * Ensuring new API usage:
 *   Vector v1 = new Vector();  // allows old or new methods
 *   List v2 = new Vector();    // allows only new (List) methods
 */
