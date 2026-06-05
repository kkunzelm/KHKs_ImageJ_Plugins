/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.quantigap;

import ij.*;
import ij.plugin.*;
import ij.plugin.filter.*;
import ij.gui.*;
import ij.process.*;
import ij.measure.*;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/**
 * Named_Measurement2 - Extended ROI Measurement Plugin for ImageJ
 *
 * This plugin is an extended version of Wayne Rasband's measurement plugin.
 * It allows naming of individual segments as they are measured and saves
 * the ROIs for repeated processing. The DoSomethingOnThisRoi function is
 * customizable for specific processing requirements (currently contains
 * a demonstration function).
 *
 * @created    December 11, 2003
 * @author     Audrey Karperien (akarpe01@postoffice.csu.edu.au)
 */
public class Named_Measurement2 implements PlugIn, ActionListener, Measurements {

    int max = 500;
    Roi[] rois = new Roi[max];
    String[] segmentnames = new String[max];
    ImagePlus img;
    ImagePlus imp;
    JPanel panel;
    JButton RunButton, NewButton;
    Roi CurrentRoi;
    int n = 0;

    /**
     * Analyzes the passed ROI. Customize this method for specific analysis requirements.
     */
    public void DoSomethingOnThisRoi(Roi roi, int i) {
        if (roi == null) {
            IJ.error("Selection required");
            return;
        }

        // Example analysis of ROI
        Analyzer a = new Analyzer();
        ImageStatistics stats = imp.getStatistics(Analyzer.getMeasurements());
        a.saveResults(stats, roi);

        // Store in system results table
        ResultsTable rt = Analyzer.getResultsTable();
        int G = (int) stats.mean;
        rt.addValue("Stats.mean", G);

        double angle = 0.0;
        if (roi.getType() == Roi.LINE) {
            Line line = (Line) roi;
            angle = roi.getAngle(line.x1, line.y1, line.x2, line.y2);
        } else if (roi.getType() != Roi.OVAL && roi.getType() != Roi.RECTANGLE) {
            angle = ((PolygonRoi) roi).getAngle();
        }

        rt.addValue("Length", roi.getLength());
        rt.addValue("Angle", angle);
        rt.addLabel("Name", segmentnames[i]);
        a.displayResults();
        a.updateHeadings();
        IJ.run("Line Width...", "line=1");
        IJ.run("Draw");
        drawLabel(imp, roi);
    }

    /**
     * Gets measurements for the passed ROI without drawing.
     */
    public void getTheRoi(Roi roi, int i) {
        if (roi == null) {
            IJ.error("Selection required");
            return;
        }

        Analyzer a = new Analyzer();
        ImageStatistics stats = imp.getStatistics(Analyzer.getMeasurements());
        a.saveResults(stats, roi);

        // Get the system results table
        ResultsTable rt = Analyzer.getResultsTable();

        double angle = 0.0;
        if (roi.getType() == Roi.LINE) {
            Line line = (Line) roi;
            angle = roi.getAngle(line.x1, line.y1, line.x2, line.y2);
        } else if (roi.getType() != Roi.OVAL) {
            angle = ((PolygonRoi) roi).getAngle();
        }

        rt.addValue("Length", roi.getLength());
        rt.addValue("Angle", angle);
        rt.addLabel("Name", segmentnames[i]);
        a.displayResults();
        a.updateHeadings();
    }

    /**
     * Draws a label at the center of the ROI bounding rectangle.
     */
    void drawLabel(ImagePlus imp, Roi roi) {
        if (roi == null)
            return;

        Rectangle r = roi.getBounds();
        ImageProcessor ip = imp.getProcessor();
        String count = "" + Analyzer.getCounter();
        int x = r.x + r.width / 2 - ip.getStringWidth(count) / 2;
        int y = r.y + r.height / 2 + 6;
        ip.setFont(new Font("SansSerif", Font.PLAIN, 9));
        ip.drawString(count, x, y);
        imp.updateAndDraw();
    }

    public void run(String arg) {
        if (IJ.versionLessThan("1.18o"))
            return;

        imp = WindowManager.getCurrentImage();
        if (imp == null) {
            IJ.noImage();
            return;
        } else {
            ShowIt();
        }
    }

    /**
     * Sets up the control buttons for the plugin.
     */
    public void ShowIt() {
        JFrame frame = new JFrame("SaveRois_2");
        frame.getContentPane().setLayout(new FlowLayout());
        panel = new JPanel();
        panel.setLayout(new GridLayout(4, 4, 5, 5));

        RunButton = new JButton();
        RunButton.setText("Measure and Store Roi");
        RunButton.setToolTipText("Click to record measurements and to store this ROI");
        RunButton.setBackground(new Color(45, 119, 176));
        RunButton.addActionListener(this);
        panel.add(RunButton);

        NewButton = new JButton();
        NewButton.setText("Do All Again");
        NewButton.setToolTipText("Click to analyze the active image using the same ROIs");
        NewButton.setBackground(new Color(45, 119, 176));
        NewButton.addActionListener(NewListener);
        panel.add(NewButton);

        JButton StartAgainButton = new JButton();
        StartAgainButton.setText("Clear Rois");
        StartAgainButton.setToolTipText("Click to clear stored ROIs");
        StartAgainButton.setBackground(new Color(45, 119, 176));
        StartAgainButton.addActionListener(ClearListener);
        panel.add(StartAgainButton);

        frame.getContentPane().add(panel);
        frame.pack();
        frame.setVisible(true);
    }

    /**
     * Listener to clear the list of ROIs.
     */
    ActionListener ClearListener = new ActionListener() {
        public void actionPerformed(ActionEvent e) {
            segmentnames = new String[max];
            rois = new Roi[max];
            n = 0;
        }
    };

    /**
     * Listener to re-process all stored ROIs.
     */
    ActionListener NewListener = new ActionListener() {
        public void actionPerformed(ActionEvent e) {
            redoAllRois();
        }
    };

    /**
     * Iterates through all stored ROIs and processes each one.
     */
    public void redoAllRois() {
        for (int i = 0; i < n; i++) {
            imp.setRoi(rois[i]);
            DoSomethingOnThisRoi(rois[i], i);
        }
    }

    /**
     * Gets the name for each segment and initiates analysis.
     */
    public void actionPerformed(ActionEvent e) {
        rois[n] = imp.getRoi();
        segmentnames[n] = "";

        GenericDialog gd = new GenericDialog("Name of segment:", IJ.getInstance());
        gd.addStringField("Name of segment:", "", 0);
        gd.showDialog();

        if (gd.wasCanceled())
            ;
        else
            segmentnames[n] = gd.getNextString();

        DoSomethingOnThisRoi(rois[n], n);
        n++;
    }
}
