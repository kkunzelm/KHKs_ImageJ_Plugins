/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

/**
 * MicroCT Microradiography Analysis Plugin for ImageJ
 *
 * This plugin provides tools for analyzing microCT data in a manner similar to
 * microradiography evaluation. It allows:
 * - Selection of a reference plane via 2 mouse clicks
 * - Selection of an evaluation integral range via 2 mouse clicks
 * - Calculation of deltaZ (mineral loss integral)
 * - Calculation of average reference level
 * - Export of profile data and results
 *
 * Usage:
 * 1. Select a reference plane = 2 mouse clicks
 * 2. Select the range for the evaluation integral = 2 mouse clicks
 *
 * @author Prof. Dr. Karl-Heinz Kunzelmann
 * @version 3.0
 */

import ij.ImagePlus;
import ij.gui.ProfilePlot;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;
import ij.text.TextPanel;
import ij.io.FileInfo;
import java.util.Locale;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import javax.swing.*;
import java.awt.BorderLayout;

public class microCT_goes_Microradiography_3 implements PlugInFilter {

    static ImagePlus orgImg;
    Graph graph;
    double originalData[];
    double yAxis[];

    int points;
    double xScale;
    double yScale;
    int startX;
    int startY;
    Point startEnamel;
    Point startReferenceLevel;
    Point endReferenceLevel;
    Point startIntegral;
    Point endIntegral;
    int temp2switch, startRL, endRL, startI, endI;
    int numberOfClicks;
    double deltaZ;
    int noOfPointsInIntegral;
    int startPointIntegral;
    int endPointIntegral;
    double avgMineralLoss;
    Point startGraph;
    int actualX;
    int actualY;
    JFrame frame;
    JMenu menu;
    JMenuBar bar;
    JMenuItem resetItem;
    JMenuItem savefile;
    JMenuItem table;
    JMenuItem export;
    JMenuItem beenden;
    java.util.List data;
    int firstEnamelPoint;
    double pixelWidthOfVoxelElement;
    double lesionWidth;
    double lesionDepth;
    boolean chooseStart;
    public int startProfile;
    public int readFirstEnamelPoint;
    private boolean avgCalculated;
    private boolean deltaZCalculated;
    int[] xPoints;
    int[] yPoints;
    int imageType;
    String voxelSizeUnit;
    String textForTextPanel;
    String headerForTextPanel;
    int numberOfXPixels;

    private double calculatedAvg;

    public int setup(String arg, ImagePlus imp) {
        orgImg = imp;
        FileInfo fi = imp.getFileInfo();

        pixelWidthOfVoxelElement = fi.pixelWidth;

        System.out.println("PixelWidth: " + fi.pixelWidth + "; VoxelUnit: " + fi.unit);

        imageType = fi.fileType;

        if (fi.unit == null) {
            voxelSizeUnit = "pixel";
        } else {
            voxelSizeUnit = fi.unit;
        }

        return DOES_8G + DOES_16 + DOES_32 + ROI_REQUIRED;
    }

    public void run(ImageProcessor processor) {
        frame = new JFrame("Prof. Kunzelmann's MicroCT_goes_Microradiography:  " + orgImg.getTitle());

        initGUI();
        ProfilePlot plot = new ProfilePlot(orgImg);
        originalData = plot.getProfile();

        // Graph is the inner class for displaying the diagram
        graph = new Graph();
        resetData();

        chooseStart = true;
        Container c = frame.getContentPane();
        c.setLayout(new BorderLayout());
        c.add(graph, BorderLayout.CENTER);
        c.add(new JLabel("1. Select a reference plan = 2 mouse clicks, 2. Select the range for the evaluation integral = 2 mouse clicks"), BorderLayout.SOUTH);

        frame.setBounds(100, 70, 900, 800);
        frame.pack();
        frame.setVisible(true);
    }

    public microCT_goes_Microradiography_3() {
        graph = null;
        originalData = new double[0];
        yAxis = new double[0];

        points = 0;
        xScale = 0;
        yScale = 0;
        startEnamel = null;
        startReferenceLevel = null;
        endReferenceLevel = null;
        startIntegral = null;
        endIntegral = null;
        temp2switch = 0;
        startRL = 0;
        endRL = 0;
        startI = 0;
        endI = 0;
        deltaZ = 0;
        avgMineralLoss = 0;
        startGraph = null;
        frame = null;
        menu = new JMenu("File");
        bar = new JMenuBar();
        resetItem = new JMenuItem("Reset");
        savefile = new JMenuItem("Save File");
        table = new JMenuItem("TableView");
        export = new JMenuItem("Export");
        beenden = new JMenuItem("Exit");
        data = new ArrayList();
        firstEnamelPoint = -1;

        lesionWidth = 0.0D;
        lesionDepth = 0.0D;
        chooseStart = false;
        readFirstEnamelPoint = -1;
        avgCalculated = false;
        deltaZCalculated = false;

        noOfPointsInIntegral = 0;
        startPointIntegral = 0;
        endPointIntegral = 0;
        calculatedAvg = 0.0D;
    }

    private void initGUI() {
        frame.setJMenuBar(bar);
        Action action = new AbstractAction("Exit") {
            public void actionPerformed(ActionEvent e) {
                frame.dispose();
            }
        };

        Action export = new AbstractAction("Export") {
            public void actionPerformed(ActionEvent e) {
                exportData();
            }
        };

        Action importantData = new AbstractAction("Show Table") {
            public void actionPerformed(ActionEvent e) {
                showImportantData();
            }
        };

        Action save = new AbstractAction("Save File...") {
            public void actionPerformed(ActionEvent e) {
                saveAs("C:\\microct\\");
            }
        };

        bar.add(menu);
        menu.add(table);
        menu.add(savefile);
        export.setEnabled(true);
        menu.add(beenden);
        beenden.setAction(action);
        table.setAction(importantData);
        savefile.setAction(save);
    }

    String saveAs(String dir) {
        JFileChooser c;
        FileOutputStream fos;
        File file;
        byte bytedata[];
        c = new JFileChooser(new File(dir));
        fos = null;
        file = null;
        bytedata = (byte[]) null;
        StringBuffer output = new StringBuffer();

        for (int i = 0; i < originalData.length; i++)
            output.append(originalData[i]).append(i != originalData.length - 1 ? "#" : "");

        output.append(";");
        output.append(startProfile).append(";");
        output.append(startGraph == null ? " " : startGraph.getX() + "#" + startGraph.getY()).append(";");
        output.append(firstEnamelPoint).append(";");
        output.append(startEnamel == null ? " " : startEnamel.getX() + "#" + startEnamel.getY()).append(";");
        bytedata = output.toString().getBytes();

        if (c.showSaveDialog(frame) != 0) {
            c = null;
            return "";
        } else {
            file = c.getSelectedFile();
            if (file != null) {
                try {
                    fos = new FileOutputStream(file);
                    fos.write(bytedata);
                    fos.flush();
                    c = null;
                    return "";
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(frame, "Error, file not saved");
                    c = null;
                    return "";
                }
            }
            return "";
        }
    }

    private void exportData() {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(new File("C:\\microct_data.csv"));
            StringBuffer sb = new StringBuffer();
            for (int i = 0; i < yAxis.length; i++)
                sb.append(i + ";" + String.valueOf(yAxis[i]).replace('.', ',') + ";\n");

            fos.write(sb.toString().getBytes());
            fos.flush();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (fos != null)
                try {
                    fos.close();
                } catch (Exception exception1) {
                }
        }
        return;
    }

    public void showImportantData() {
        final TextPanel textPanel = new TextPanel("Title");

        headerForTextPanel = ("info_kh\tslice\tdeltaZ\tlesionDepth\tratio\tpixelWidth\tvoxelUnit");
        textForTextPanel = (orgImg.getTitle() + "\t" + String.valueOf(orgImg.getCurrentSlice()) + "\t"
                + formatDouble(graph.calculateDeltaZ()) + "\t" + formatDouble(lesionDepth) + "\t"
                + formatDouble(avgMineralLoss) + "\t" + pixelWidthOfVoxelElement + "\t" + voxelSizeUnit);

        textPanel.setColumnHeadings(headerForTextPanel);
        textPanel.appendLine(textForTextPanel);

        JFrame tw = new JFrame("Important Data for slice: " + orgImg.getCurrentSlice() + " in file: " + orgImg.getTitle());
        JButton but = new JButton("Copy to Clipboard...");
        JButton butHeader = new JButton("Copy Header to Clipboard...");

        but.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e1) {
                TextTransfer textTransfer = new TextTransfer();
                textTransfer.setClipboardContents(textForTextPanel);
            }
        });

        butHeader.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e2) {
                TextTransfer textTransfer = new TextTransfer();
                textTransfer.setClipboardContents(headerForTextPanel);
            }
        });

        BoxLayout box = new BoxLayout(tw.getContentPane(), 1);
        tw.getContentPane().setLayout(box);
        tw.getContentPane().add(textPanel);
        tw.getContentPane().add(but);
        tw.getContentPane().add(butHeader);
        tw.setBounds(100, 300, 950, 160);
        tw.setVisible(true);
    }

    public String formatDouble(double in) {
        Locale.setDefault(Locale.US);
        if (imageType == 4) {
            DecimalFormat format = new DecimalFormat("#,##0.000");
            return format.format(in);
        } else if (imageType == 0) {
            DecimalFormat format = new DecimalFormat("###0");
            return format.format(in);
        } else {
            DecimalFormat format = new DecimalFormat("#,##0.00");
            return format.format(in);
        }
    }

    public String formatDoubleY(double in) {
        Locale.setDefault(Locale.US);
        if (imageType == 4) {
            DecimalFormat format = new DecimalFormat("#,##0.000");
            return format.format(in);
        } else {
            DecimalFormat format = new DecimalFormat("###0");
            return format.format(in);
        }
    }

    public void chooseStart(int startPoint) {
        double temp[] = new double[yAxis.length];
        for (int i = 0; i < yAxis.length; i++) {
            temp[i] = yAxis[i];
        }

        yAxis = new double[temp.length - startPoint];
        for (int i = startPoint; i < temp.length; i++)
            yAxis[i - startPoint] = temp[i];
    }

    public void resetData() {
        // Copy original plot data to the yAxis[] array
        yAxis = new double[originalData.length];
        for (int i = 0; i < originalData.length; i++)
            yAxis[i] = originalData[i];

        chooseStart = false;
        export.setEnabled(true);
        startEnamel = null;
        startGraph = null;
        avgMineralLoss = 0.0D;
        lesionWidth = 0.0D;
        lesionDepth = 0.0D;
        avgCalculated = false;
        deltaZCalculated = false;
        noOfPointsInIntegral = 0;
        startPointIntegral = 0;
        endPointIntegral = 0;
        calculatedAvg = 0.0D;
        startReferenceLevel = null;
        endReferenceLevel = null;
        startIntegral = null;
        endIntegral = null;
        return;
    }

    public class Graph extends JPanel implements MouseMotionListener, MouseListener {

        private boolean painted;

        Graph() {
            setPreferredSize(new Dimension(900, 700));
            setBorder(BorderFactory.createEtchedBorder());
            addMouseMotionListener(this);
            addMouseListener(this);
        }

        @Override
        public void paint(Graphics g) {
            // repaint() automatically calls update(Graphics g), which clears the screen
            // and then calls the paint method

            Color col;
            col = new Color(255, 245, 185);
            g.setColor(col);
            g.fillRect(0, 0, 900, 800);

            startX = 70;    // Origin of coordinate system X
            startY = 450;   // Origin of coordinate system Y (in Java origin is top left)

            g.setColor(Color.BLUE);
            g.drawLine(startX, startY, 695, startY);  // X-axis
            g.drawLine(startX, startY, startX, 30);   // Y-axis

            int countX = yAxis.length;
            numberOfXPixels = 600;
            xScale = (double) numberOfXPixels / countX;

            double min = 0;
            double max = 0;

            g.setColor(Color.BLACK);
            int pp = (int) ((actualX - startX) / xScale);

            g.setColor(Color.BLUE);

            // Automatic y-axis scaling
            for (int i = 0; i < yAxis.length - 1; i++) {
                min = Math.min(yAxis[i], min);
                max = Math.max(yAxis[i], max);
            }

            yScale = (startY - 30) / (max - min);

            // Calculate X-axis tickmarks
            double xTeiler = 30D;
            int index = 0;
            double xAxisScale = ((double) yAxis.length) / xTeiler;

            for (double i = 0; i < yAxis.length; i += xAxisScale) {
                // Minor tickmark
                if (i != 0)
                    g.drawLine(startX + (int) ((double) i * xScale), startY - 1,
                            startX + (int) ((double) i * xScale), startY + 1);

                // Major tickmark every 5 coordinate points
                if (index % 5 == 0)
                    g.drawLine(startX + (int) ((double) i * xScale), startY - 3,
                            startX + (int) ((double) i * xScale), startY + 3);

                // Label for major tickmarks
                if (index % 5 == 0) {
                    g.drawString(formatDouble((double) i * pixelWidthOfVoxelElement),
                            (startX + (int) ((double) i * xScale)) - 6, startY + 17);
                }
                index = index + 1;
            }

            g.drawString(voxelSizeUnit, startX + 650, startY + 17);

            // Calculate Y-axis tickmarks
            int yTeiler = 20;
            if (chooseStart && startEnamel != null)
                max = 100D;

            double yAxisScale = ((max - min) / yTeiler);

            if (chooseStart && startEnamel != null)
                yAxisScale = 10;

            for (double i = 0; i < max; i += yAxisScale) {
                // Minor tickmarks
                if (i != 0)
                    g.drawLine(startX - 1, (int) ((double) startY - (double) i * (yScale)),
                            startX + 1, (int) ((double) startY - (double) i * (yScale)));

                g.drawString(formatDoubleY(i), startX - 5 - (formatDoubleY(i).length() * 7),
                        (int) ((double) (3 + startY) - (double) i * yScale));
            }

            // Unit label for Y-axis
            String yAxisText = !chooseStart || startEnamel == null ? "Lin.Att.Coeff." : "Vol%";
            g.drawString(yAxisText, 5, 20);
            g.setColor(Color.BLACK);

            // Display DeltaZ integral visualization
            if (deltaZCalculated == true) {
                xPoints = new int[noOfPointsInIntegral + 3];
                yPoints = new int[noOfPointsInIntegral + 3];

                for (int i = 0; i <= noOfPointsInIntegral; i++) {
                    xPoints[i] = startX + (int) ((startPointIntegral + i) * xScale);
                    yPoints[i] = startY - (int) (yAxis[startPointIntegral + i] * yScale);
                }

                // Top right corner at average line
                xPoints[noOfPointsInIntegral + 1] = startX + (int) ((startPointIntegral + noOfPointsInIntegral) * xScale);
                yPoints[noOfPointsInIntegral + 1] = startY - (int) (calculatedAvg * yScale * 0.95);

                // Top left corner at average line
                xPoints[noOfPointsInIntegral + 2] = startX + (int) (startPointIntegral * xScale);
                yPoints[noOfPointsInIntegral + 2] = startY - (int) (calculatedAvg * yScale * 0.95);

                g.setColor(Color.LIGHT_GRAY);
                g.fillPolygon(xPoints, yPoints, yPoints.length);
            }

            // Crosshair lines through cursor
            if (actualX > startX && actualX < 690 && actualY < startY && actualY > 30) {
                g.setColor(Color.DARK_GRAY);
                g.drawLine((int) actualX, 0, (int) actualX, startY);
                g.drawLine(startX, (int) actualY, 690, (int) actualY);

                // Display cursor coordinates
                int startYText = startY + 60;
                g.drawString("Current Point X [in screen pixels]: " + formatDouble(actualX), 530, startYText + 30);
                g.drawString("Current Point Y [in screen pixels]: " + formatDouble(actualY), 530, startYText + 50);
                g.setColor(Color.BLACK);
            }

            if (actualX > startX && actualY < startY && actualY > 30 && actualX < 690 && pp >= 0 && pp < yAxis.length) {
                g.setColor(Color.BLACK);
                g.drawString("(" + formatDouble(pp * pixelWidthOfVoxelElement) + "," + formatDouble(yAxis[pp]) + ")",
                        (actualX + 5), (actualY - 5));
            }

            // Draw the curve line
            g.setColor(Color.BLUE);

            for (int i = 0; i < yAxis.length - 1; i++) {
                g.setColor(Color.BLUE);

                // Line of the curve
                g.drawLine(startX + (int) ((double) i * xScale), startY - (int) (yAxis[i] * yScale),
                        startX + (int) ((double) (i + 1) * xScale), startY - (int) (yAxis[i + 1] * yScale));

                // Points on the curve
                if (i == 0) {
                    g.fillRect(-1 + startX + (int) ((double) i * xScale), (-1 + startY) - (int) (yAxis[i] * yScale), 3, 3);
                } else {
                    g.fillRect(-1 + startX + (int) ((double) (i + 1) * xScale), (-1 + startY) - (int) (yAxis[i + 1] * yScale), 3, 3);
                }
            }

            // Draw colored rectangles for the 4 mouse click coordinates
            g.setColor(Color.GREEN);
            if (startReferenceLevel != null && endReferenceLevel != null) {
                g.drawLine(startRL, 30, startRL, startY);
                g.drawLine(endRL, 0, endRL, startY);
                g.fillRect(startRL, 0, endRL - startRL, 30);
            }

            g.setColor(Color.LIGHT_GRAY);
            if (startIntegral != null && endIntegral != null) {
                g.drawLine(startX + (int) (startPointIntegral * xScale), 30, startX + (int) (startPointIntegral * xScale), startY);
                g.drawLine(startX + (int) (endPointIntegral * xScale), 0, startX + (int) (endPointIntegral * xScale), startY);
                g.fillRect(startX + (int) (startPointIntegral * xScale), 0, (int) ((endPointIntegral - startPointIntegral) * xScale), 30);
            }

            // Display results in text form
            g.setColor(Color.BLACK);
            if (avgCalculated == true) {
                int startYText = startY + 60;
                g.drawString("Average ReferenceLevel 100%: " + formatDouble(calculatedAvg), 130, startYText + 30);
                g.drawString("Average ReferenceLevel  95%: " + formatDouble(calculatedAvg * 0.95), 130, startYText + 50);

                int lineAvg100 = (int) (startY - (calculatedAvg * yScale));
                g.drawLine(startX, lineAvg100, startX + 650, lineAvg100);

                int lineAvg95 = (int) (startY - (calculatedAvg * yScale) * 0.95);
                int lineAvg20 = (int) (startY - (calculatedAvg * yScale) * 0.20);

                g.setColor(Color.RED);
                g.drawLine(startX, lineAvg95, startX + 650, lineAvg95);
                g.drawLine(startX, lineAvg20, startX + 650, lineAvg20);
                g.setColor(Color.BLACK);

                g.drawString("Integral('deltaZ') [(sum[i] += avg*0.95 - yAxis[i])*pixel width]: " + deltaZ, 130, startYText + 70);
                g.drawString("width-Integral [noOfPoints*pixel width]: " + (((endI - startI) / xScale) * pixelWidthOfVoxelElement), 130, startYText + 90);
                g.drawString("avgMineralLoss=Integral/width-Integral [Greylevel*pixel width]: " + avgMineralLoss, 130, startYText + 110);
                g.drawString("Pixel width (assumed to be equal in x,y,z): " + pixelWidthOfVoxelElement + " " + voxelSizeUnit, 130, startYText + 130);
            }
        }

        double calculateAverage() {
            double sum = 0.0D;

            // Convert from pixel coordinates to index values
            int startPointAverage = (int) ((double) (startRL - startX) / xScale);
            int endPointAverage = (int) ((double) (endRL - startX) / xScale);

            for (int i = startPointAverage; i < endPointAverage; i++) {
                sum += yAxis[i];
            }
            calculatedAvg = sum / (double) (endPointAverage - startPointAverage);
            return calculatedAvg;
        }

        double calculateDeltaZ() {
            double sum = 0.0D;

            // Convert from pixel coordinates to index values
            startPointIntegral = (int) ((double) (startI - startX) / xScale);
            endPointIntegral = (int) ((double) (endI - startX) / xScale);
            noOfPointsInIntegral = endPointIntegral - startPointIntegral;
            double avg = calculateAverage();

            System.out.println("StartPointInt: " + startPointIntegral + "; endPointIntegral: " + endPointIntegral
                    + "; noOfP: " + noOfPointsInIntegral + "; arraylength: " + yAxis.length);

            for (int i = startPointIntegral; i < endPointIntegral; i++) {
                sum += avg * 0.95 - yAxis[i];
            }

            deltaZ = sum * pixelWidthOfVoxelElement;
            lesionDepth = noOfPointsInIntegral * pixelWidthOfVoxelElement;

            System.out.println("noOfPointsInIntegra: " + noOfPointsInIntegral);
            System.out.println("pixelWidthofVoxelEle: " + pixelWidthOfVoxelElement);

            avgMineralLoss = deltaZ / lesionDepth;
            return deltaZ;
        }

        public void mouseDragged(MouseEvent mouseevent) {
        }

        public void mouseMoved(MouseEvent e) {
            Point p = e.getPoint();
            actualX = (int) p.getX();
            actualY = (int) p.getY();
            repaint();
        }

        public Point checkPointPosition(Point e) {
            // Limit x coordinates to the length of the curve to avoid
            // array index out of bounds during integral calculation

            Point p = e;
            actualX = (int) p.getX();
            actualY = (int) p.getY();

            if (actualX > numberOfXPixels + startX) {
                // numberOfXPixels + startX is max value range in x
                p.setLocation((numberOfXPixels + startX) - xScale, actualY);
            }
            if (actualX < startX) {
                p.setLocation(startX, actualY);
            }

            return p;
        }

        public void mousePressed(MouseEvent e) {
            // Handle marking points for evaluation
            if (numberOfClicks >= 4) {
                numberOfClicks = 0;
                resetData();
            }

            // Left mouse button selects the reference plane and area integral
            if (SwingUtilities.isLeftMouseButton(e)) {
                numberOfClicks += 1;

                if (numberOfClicks == 1) {
                    startReferenceLevel = checkPointPosition(e.getPoint());
                    endReferenceLevel = null;
                    System.out.println("*************************noOfClicks1 " + startReferenceLevel.x);
                } else if (numberOfClicks == 2) {
                    endReferenceLevel = checkPointPosition(e.getPoint());
                    System.out.println("*************************noOfClicks2 " + endReferenceLevel.x);
                } else if (numberOfClicks == 3) {
                    startIntegral = checkPointPosition(e.getPoint());
                    endIntegral = null;
                    System.out.println("*************************noOfClicks3 " + startIntegral.x);
                } else if (numberOfClicks == 4) {
                    endIntegral = checkPointPosition(e.getPoint());
                    System.out.println("*************************noOfClicks4 " + endIntegral.x);
                }
            }

            // Sort in ascending order for further calculations
            if (startReferenceLevel != null && endReferenceLevel != null) {
                if (endReferenceLevel.x < startReferenceLevel.x) {
                    startRL = endReferenceLevel.x;
                    endRL = startReferenceLevel.x;
                } else {
                    startRL = startReferenceLevel.x;
                    endRL = endReferenceLevel.x;
                }
            }

            if (startIntegral != null && endIntegral != null) {
                if (endIntegral.x < startIntegral.x) {
                    startI = endIntegral.x;
                    endI = startIntegral.x;
                } else {
                    startI = startIntegral.x;
                    endI = endIntegral.x;
                }
            }

            if (startReferenceLevel != null && endReferenceLevel != null) {
                if (avgCalculated == false) {
                    calculateAverage();
                }
                avgCalculated = true;
            }

            if (startIntegral != null && endIntegral != null) {
                if (deltaZCalculated == false) {
                    calculateDeltaZ();
                }
                deltaZCalculated = true;
            }

            repaint();
        }

        public void mouseClicked(MouseEvent mouseevent) {
        }

        public void mouseEntered(MouseEvent mouseevent) {
        }

        public void mouseExited(MouseEvent mouseevent) {
        }

        public void mouseReleased(MouseEvent mouseevent) {
        }
    }
}
