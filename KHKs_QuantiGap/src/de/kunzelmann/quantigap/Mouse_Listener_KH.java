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
 * Mouse_Listener_KH - Mouse Event Listener Plugin for ImageJ
 *
 * This plugin was developed for quantitative margin analysis used in dentistry.
 *
 * The ImageJ demo "mouseListener.java" provided the initial implementation ideas.
 * MouseListener and MouseMotionListener listen for mouse events from the current image.
 */
public class Mouse_Listener_KH implements PlugInFilter, MouseListener, MouseMotionListener {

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
    //   0 = perfect margin
    //   1 = marginal gap
    //   2 = other
    int[] xCoord = new int[1000];
    int[] yCoord = new int[1000];
    int[] criterionLabel = new int[1000];

    int x1, y1;              // Starting point of line segment
    int lastx2, lasty2;      // Last end point of line segment before mouse was moved
    int x2, y2;              // End point of line segment
    Color c = new Color(255, 255, 255);
    Graphics g;

    public int setup(String arg, ImagePlus img) {
        this.img = img;
        IJ.register(Mouse_Listener_KH.class);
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
            ic.addMouseListener(this);
            ic.addMouseMotionListener(this);

            // The following lines add a custom tool to the toolbar.
            // When uncommented, the line will persist as a polyline instead of being deleted.
            int tool = Toolbar.getInstance().addTool("Test Tool");
            Toolbar.getInstance().setTool(tool);

            images.addElement(id);

            // Display two red lines as demonstration
            GeneralPath path = new GeneralPath();
            path.moveTo(10.5f, 10.5f);
            path.lineTo(100.5f, 100.5f);
            path.moveTo(10.5f, 70.5f);
            path.lineTo(80.5f, 110.5f);
            addElement(list, path, Color.red, 2);

            // Display a green circle
            addElement(list, new Ellipse2D.Float(25.5f, 120.5f, 50f, 50f), Color.green, 4);
            ic.setDisplayList(list);

            // Wait 2 seconds then display a blue box
            IJ.wait(2000);
            addElement(list, new Rectangle2D.Float(120.5f, 20.5f, 50f, 50f), Color.blue, 8);
            ic.repaint();

            // Wait 2 seconds then remove the green circle
            IJ.wait(2000);
            list.remove(1);
            ic.repaint();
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
    }

    public void mousePressed(MouseEvent e) {
        x1 = e.getX();
        y1 = e.getY();
        xCoord[np] = x1;
        yCoord[np] = y1;
        np++;
        int offscreenX = ic.offScreenX(x1);
        int offscreenY = ic.offScreenY(y2);
        IJ.log("Mouse pressed: " + offscreenX + "," + offscreenY + modifiers(e.getModifiersEx()));

        if (e.getClickCount() == 2) {
            c = new Color(0, 0, 255);
        } else {
            c = new Color(0, 255, 0);
        }
    }

    public void mouseReleased(MouseEvent e) {
        if (e.getClickCount() == 2) {
            // Could call drawPolyLine() here
        }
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

    /**
     * Returns a string representation of the modifier keys pressed.
     */
    public static String modifiers(int flags) {
        String s = " [ ";
        if (flags == 0) return "";
        if ((flags & InputEvent.SHIFT_DOWN_MASK) != 0) s += "Shift ";
        if ((flags & InputEvent.CTRL_DOWN_MASK) != 0) s += "Control ";
        if ((flags & InputEvent.META_DOWN_MASK) != 0) s += "Meta (right button) ";
        if ((flags & InputEvent.ALT_DOWN_MASK) != 0) s += "Alt ";
        s += "]";
        if (s.equals(" [ ]"))
            s = " [no modifiers]";
        return s;
    }

    public void mouseExited(MouseEvent e) {
    }

    public void mouseEntered(MouseEvent e) {
    }

    /**
     * Draws a rubber-band line from the last point to the current cursor position.
     */
    public void drawLine() {
        g = ic.getGraphics();
        g.setXORMode(c);
        g.drawLine(ic.screenX(x1), ic.screenY(y1), ic.screenX(lastx2), ic.screenY(lasty2));
        g.drawLine(ic.screenX(x1), ic.screenY(y1), ic.screenX(x2), ic.screenY(y2));
    }

    /**
     * Draws a polyline using all accumulated coordinates.
     */
    public void drawPolyLine() {
        g.setXORMode(Color.GREEN);
        g.drawPolyline(xCoord, yCoord, xCoord.length);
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
