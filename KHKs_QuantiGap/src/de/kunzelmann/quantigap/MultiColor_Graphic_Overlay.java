/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.quantigap;

import ij.*;
import ij.process.*;
import ij.gui.*;
import ij.plugin.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;

/**
 * MultiColor_Graphic_Overlay - Demonstrates non-destructive color overlays in ImageJ.
 *
 * This plugin demonstrates how to display color objects in a non-destructive
 * graphic overlay on an image.
 */
public class MultiColor_Graphic_Overlay implements PlugIn {

    public void run(String arg) {
        if (IJ.versionLessThan("1.39f")) return;

        ImagePlus img = IJ.getImage();
        ImageCanvas ic = img.getCanvas();
        Vector<Roi> list = new Vector<>();

        // Display two red lines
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

    /**
     * Adds a shape element with specified color and line width to the display list.
     */
    void addElement(Vector<Roi> list, Shape shape, Color color, int lineWidth) {
        Roi roi = new ShapeRoi(shape);
        roi.setStrokeColor(color);
        roi.setStrokeWidth(lineWidth);
        list.addElement(roi);
    }
}
