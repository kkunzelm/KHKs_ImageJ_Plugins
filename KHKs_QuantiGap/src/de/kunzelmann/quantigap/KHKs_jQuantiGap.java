/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.quantigap;

import ij.*;
import ij.gui.*;
import ij.plugin.filter.*;
import ij.process.*;
import ij.text.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import javax.swing.*;

/**
 * jQuantiGap - Quantitative Margin Analysis Plugin for ImageJ
 *
 * Prof. Dr. Karl-Heinz Kunzelmann
 * www.kunzelmann.de
 *
 * January 2013: Bugfix for length measurement calculation (enamel/dentin differences)
 * July 2010: Initial release (early beta version)
 *
 * This plugin was developed for quantitative margin analysis used in dentistry.
 * The comments and labels are written with the dental application in mind,
 * but can be easily renamed for other purposes.
 *
 * TODO: Clean code and improve documentation
 *
 * Acknowledgement: Source code inspiration from:
 *     - Orthogonal_Views.java (Dimiter Prodanov)
 *     - MouseListener.java (Wayne Rasband)
 *     - MultiColor_Graphic_Overlay
 *
 * The ImageJ demo "mouseListener.java" provided the initial implementation ideas.
 * MouseListener and MouseMotionListener listen for mouse events from the current image.
 * MultiColor_Graphic_Overlay.java was another valuable source.
 */
public class KHKs_jQuantiGap implements PlugInFilter, MouseListener, MouseMotionListener, KeyListener {

    ImagePlus imp;
    ImageCanvas ic;

    private Point p;
    private Updater updater = new Updater();
    private ImageWindow win;
    private static KHKs_jQuantiGap instance;
    private double min, max;

    Integer id;
    ImageProcessor imgproc;

    static Vector<Integer> images = new Vector<>();
    Vector<Roi> list = new Vector<>();

    // Number of points clicked for evaluation
    int np = 0;

    // Arrays to store line data: x-coordinate, y-coordinate, and lineColor
    // Hardcoded upper limit of 1000 points/line segments (should be sufficient)
    int[] xCoord = new int[1000];
    int[] yCoord = new int[1000];

    Line2D[] line = new Line2D[1000];
    Color[] lineColor = new Color[1000];

    Color c = new Color(255, 255, 255);

    // Sum array for accumulating lengths of all criteria
    // Currently supports 9 colors representing 9 criteria
    long[] sumOfLines = new long[9];

    boolean firstPoint = true;
    boolean delete = false;
    boolean debug = true;

    // Sample identification fields
    int groupNumber = 1;
    int sampleNumber = 1;
    String description1 = "";
    String description2 = "";

    String textForTextPanel;
    String headerForTextPanel;

    JFrame f = new JFrame();
    JFrame f2 = new JFrame();

    public int setup(String arg, ImagePlus img) {
        this.imp = img;
        IJ.register(KHKs_jQuantiGap.class);
        return DOES_ALL + NO_CHANGES;
    }

    public void run(ImageProcessor ip) {
        // Remove default keyboard shortcuts that conflict with this plugin
        //
        // ImageJ associates nearly every key with a shortcut.
        // The shortcut logic is implemented in MacroInstaller.java and Menus.java
        //
        // Initial approach: clear all shortcuts with Menus.getShortcuts().clear();
        // Better approach: remove only the specific keys needed
        // TODO: Restore deleted shortcuts (CommandLister.java may be helpful)
        //
        // Key code calculation (from Menus.java convertShortcutToCode):
        //   if (c >= 97 && c <= 122) // a-z
        //       code = KeyEvent.VK_A + c - 97;
        //
        // ASCII (decimal): a=97, b=98, s=115, d=100, f=102, w=120, e=101, r=114, t=116, g=103
        // ImageJ keycode:  a=65, b=66, s=83,  d=68,  f=70,  w=88,  e=69,  r=82,  t=84,  g=71

        Hashtable shortcuts = Menus.getShortcuts();
        shortcuts.remove(65);  // a
        shortcuts.remove(83);  // s
        shortcuts.remove(68);  // d
        shortcuts.remove(70);  // f
        shortcuts.remove(66);  // b
        shortcuts.remove(69);  // e
        shortcuts.remove(82);  // r
        shortcuts.remove(84);  // t
        shortcuts.remove(71);  // g
        shortcuts.remove(81);  // q

        imgproc = ip;
        id = Integer.valueOf(imp.getID());

        if (instance != null && imp == instance.imp) {
            return;
        }

        if (images.contains(id)) {
            IJ.log("Already listening to this image");
            return;
        } else {
            instance = this;
            win = imp.getWindow();

            collectDetails();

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
        // It is generally better to use mouseReleased instead of mouseClicked.
        if (e.getClickCount() == 2) {
        }
    }

    public void mousePressed(MouseEvent e) {
        // SHIFT + left mouse button deletes points that need correction
        if ((e.getModifiersEx() & InputEvent.SHIFT_DOWN_MASK) != 0) {
            if (np > 1) {
                np--;  // Ensure np never becomes negative (arrays cannot have negative indices)
                delete = true;  // Flag indicating a point was deleted
            }
            if (debug) System.out.println("np (SHIFT + left mouse button): " + np);
        } else {
            delete = false;  // No point was deleted
            p = ic.getCursorLoc();

            xCoord[np] = p.x;
            yCoord[np] = p.y;
            np++;
            if (debug) System.out.println("np: " + np);
        }

        for (int i = 0; i < np; i++) {
            if (debug) System.out.println("x/y/n: " + xCoord[i] + "/" + yCoord[i] + "/" + i);
        }

        if (np > 1 && delete == false) {
            // np is incremented in the else-statement, so the counter is one higher
            // than the actual number of clicks. Therefore use np-1.
            line[np - 1] = new Line2D.Double(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            lineColor[np - 1] = c;

            // TODO: Extract this block into a separate method
            // Accumulate line lengths by criterion color
            if (c == Color.RED) {
                sumOfLines[0] = sumOfLines[0] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.MAGENTA) {
                sumOfLines[1] = sumOfLines[1] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.PINK) {
                sumOfLines[2] = sumOfLines[2] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.ORANGE) {
                sumOfLines[3] = sumOfLines[3] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.BLUE) {
                sumOfLines[4] = sumOfLines[4] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.CYAN) {
                sumOfLines[5] = sumOfLines[5] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.GREEN) {
                sumOfLines[6] = sumOfLines[6] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.YELLOW) {
                sumOfLines[7] = sumOfLines[7] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            } else if (c == Color.DARK_GRAY) {
                sumOfLines[8] = sumOfLines[8] + distance(xCoord[np - 1], yCoord[np - 1], xCoord[np - 2], yCoord[np - 2]);
            }

            // TODO: Handle white/undefined lines
            if (debug) {
                for (int i = 0; i < 9; i++) {
                    System.out.println("Sum of Lines: i = " + i + ", length = " + sumOfLines[i] + " Pixels");
                }
            }
        } else {
            // This block executes when a line correction is needed and SHIFT was pressed
            // to delete a point. In this case np is decremented, so use "np" directly.
            line[np] = new Line2D.Double(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            lineColor[np] = c;

            // TODO: Extract this block into a separate method
            // Same as accumulation above, but subtracting
            if (c == Color.RED) {
                sumOfLines[0] = sumOfLines[0] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.MAGENTA) {
                sumOfLines[1] = sumOfLines[1] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.PINK) {
                sumOfLines[2] = sumOfLines[2] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.ORANGE) {
                sumOfLines[3] = sumOfLines[3] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.BLUE) {
                sumOfLines[4] = sumOfLines[4] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.CYAN) {
                sumOfLines[5] = sumOfLines[5] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.GREEN) {
                sumOfLines[6] = sumOfLines[6] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.YELLOW) {
                sumOfLines[7] = sumOfLines[7] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            } else if (c == Color.DARK_GRAY) {
                sumOfLines[8] = sumOfLines[8] - distance(xCoord[np], yCoord[np], xCoord[np - 1], yCoord[np - 1]);
            }

            // TODO: Handle white/undefined lines
            if (debug) {
                for (int i = 0; i < 9; i++) {
                    System.out.println("Sum of Lines: i = " + i + ", length = " + sumOfLines[i] + " Pixels");
                }
            }
        }

        update();
    }

    public void mouseReleased(MouseEvent e) {
    }

    public void mouseMoved(MouseEvent e) {
        // Rubber-banding from the last clicked point
        p = ic.getCursorLoc();
        update();
    }

    public void mouseDragged(MouseEvent e) {
    }

    public void mouseExited(MouseEvent e) {
    }

    public void mouseEntered(MouseEvent e) {
    }

    public void keyTyped(KeyEvent evt) {
        // Handle character input for color selection.
        // If the typed key represents a color, change the line color and redraw.
        //
        // Color code rationale:
        //   Left hand home row (asdf) codes enamel criteria:
        //     a = underfilled, s = overhang, d = gap, f = perfect margin (most frequent)
        //   One row up (bert) codes dentin criteria:
        //     b = underfilled, e = overhang, r = gap, t = perfect margin
        //   g = artifact/not evaluable
        //   q = quit and save measurement
        //   ESC = quit without saving

        char ch = evt.getKeyChar();

        if (ch == 'a') {
            c = Color.ORANGE;
            if (debug) System.out.println("a pressed " + c);
        } else if (ch == 's') {
            c = Color.PINK;
            if (debug) System.out.println("s pressed " + c);
        } else if (ch == 'd') {
            c = Color.MAGENTA;
            if (debug) System.out.println("d pressed " + c);
        } else if (ch == 'f') {
            c = Color.RED;
            if (debug) System.out.println("f pressed " + c);
        }

        if (ch == 'b') {
            c = Color.YELLOW;
            if (debug) System.out.println("b pressed " + c);
        } else if (ch == 'e') {
            c = Color.GREEN;
            if (debug) System.out.println("e pressed " + c);
        } else if (ch == 'r') {
            c = Color.CYAN;
            if (debug) System.out.println("r pressed " + c);
        } else if (ch == 't') {
            c = Color.BLUE;
            if (debug) System.out.println("t pressed " + c);
        } else if (ch == 'g') {
            c = Color.DARK_GRAY;
            if (debug) System.out.println("g pressed " + c);
        } else if (ch == 'q') {
            // Quit and save
            if (debug) System.out.println("Q (quit) pressed");
            IJ.beep();
            allDone();
        }
        update();
    }

    public void keyPressed(KeyEvent evt) {
        // Quit without saving
        int key = evt.getKeyCode();
        if (key == KeyEvent.VK_ESCAPE) {
            IJ.beep();
            dispose();
        }
    }

    public void keyReleased(KeyEvent evt) {
        // Empty method, required by the KeyListener interface
    }

    /**
     * Completes the measurement session, keeping lines as an overlay on the image.
     */
    void allDone() {
        updater.quit();
        updater = null;

        ic.removeMouseListener(this);
        ic.removeMouseMotionListener(this);
        ic.removeKeyListener(this);

        list.removeAllElements();

        for (int i = 1; i < np; i++) {
            addElement(list, line[i], lineColor[i], 2);
        }

        ic.setDisplayList(list);
        ic.setCustomRoi(true);

        win.setResizable(true);
        images.removeElement(id);
        instance = null;

        showImportantData2();

        f.dispose();
    }

    /**
     * Disposes of the measurement session, removing all lines.
     */
    void dispose() {
        updater.quit();
        updater = null;

        ic.removeMouseListener(this);
        ic.removeMouseMotionListener(this);
        ic.removeKeyListener(this);

        ic.setDisplayList(null);
        ic.setCustomRoi(false);
        win.setResizable(true);
        images.removeElement(id);
        instance = null;

        f.dispose();
    }

    private void exec() {
        if (ic == null) return;
        int width = imp.getWidth();
        int height = imp.getHeight();

        if (p.y >= height) p.y = height - 1;
        if (p.x >= width) p.x = width - 1;
        if (p.x < 0) p.x = 0;
        if (p.y < 0) p.y = 0;

        // Approach: We have a vector (list of shapes with all curves).
        // The entire vector is cleared and redrawn from scratch on each update.
        // TODO: Consider a more elegant approach.

        list.removeAllElements();

        // Rubber-banding line showing the currently selected criterion color
        Line2D testLine = new Line2D.Double(p.x, p.y, xCoord[np - 1], yCoord[np - 1]);
        addElement(list, testLine, c, 1);

        // Draw all existing line segments with their respective colors
        for (int i = 1; i < np; i++) {
            addElement(list, line[i], lineColor[i], 2);
        }

        ic.setDisplayList(list);
        ic.setCustomRoi(true);
    }

    /**
     * Refresh the output windows by sending a signal to the Updater thread.
     */
    void update() {
        if (updater != null)
            updater.doUpdate();
    }

    /**
     * Calculates the Euclidean distance between two points.
     */
    public long distance(int x1, int y1, int x2, int y2) {
        double dx = x1 - x2;  // Horizontal difference
        double dy = y1 - y2;  // Vertical difference
        long dist = Math.round(Math.sqrt(dx * dx + dy * dy));  // Pythagorean theorem
        return dist;
    }

    /**
     * Collects measurement details from the user via a dialog.
     */
    public void collectDetails() {
        GenericDialog gd = new GenericDialog("KHKs jQuantiGap");
        gd.addMessage("Please enter the relevant information for your measurement.");
        gd.addNumericField("Group number: ", groupNumber, 0);
        gd.addNumericField("Sample number: ", sampleNumber, 0);
        gd.addStringField("Description1: ", description1, 60);
        gd.addStringField("Description2: ", description2, 60);
        gd.addMessage(" ");

        gd.showDialog();
        if (gd.wasCanceled()) {
            System.out.println("Generic dialog was canceled");
            return;
        }

        groupNumber = (int) gd.getNextNumber();
        sampleNumber = (int) gd.getNextNumber();
        description1 = gd.getNextString();
        description2 = gd.getNextString();

        showHelp();
    }

    /**
     * Displays a help table showing keyboard shortcuts and color codes.
     */
    private void showHelp() {
        // TODO: Format table (centered text, colored background)

        String[][] rowData = {
            {"f", "Enamel: perfect margin", "red"},
            {"d", "Enamel: gap", "magenta"},
            {"s", "Enamel: overhang", "pink"},
            {"a", "Enamel: underfilled", "orange"},
            {"t", "Dentin: perfect margin", "blue"},
            {"r", "Dentin: gap", "cyan"},
            {"e", "Dentin: overhang", "green"},
            {"b", "Dentin: underfilled", "yellow"},
            {"g", "Artifact", "dark_grey"},
        };

        String[] columnNames = {
            "Shortcut", "Criterion", "Color code"
        };

        f.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JTable table = new JTable(rowData, columnNames);
        f.add(new JScrollPane(table));
        f.setSize(300, 200);
        f.setVisible(true);
    }

    /**
     * Displays measurement results in a table with clipboard copy functionality.
     * This replaces showImportantData() to avoid ImageJ TextPanel vertical scrollbar issues.
     */
    private void showImportantData2() {
        // TODO: Format table (centered text, colored background)

        headerForTextPanel = ("Group_number\tSample_number\tdescription1\tdescription2\te_perf_red\te_gap_magenta\te_overhang_pink\te_underfill_orange\td_perf_blue\td_gap_cyan\td_overhang_green\td_underfill_yellow\tartifact_darkgrey");
        textForTextPanel = (groupNumber + "\t" + sampleNumber + "\t" + description1 + "\t" + description2 + "\t" + sumOfLines[0] + "\t" + sumOfLines[1] + "\t" + sumOfLines[2] + "\t" + sumOfLines[3] + "\t" + sumOfLines[4] + "\t" + sumOfLines[5] + "\t" + sumOfLines[6] + "\t" + sumOfLines[7] + "\t" + sumOfLines[8]);

        String[][] rowData = {
            {Integer.toString(groupNumber), Integer.toString(sampleNumber), description1, description2, Long.toString(sumOfLines[0]), Long.toString(sumOfLines[1]), Long.toString(sumOfLines[2]), Long.toString(sumOfLines[3]), Long.toString(sumOfLines[4]), Long.toString(sumOfLines[5]), Long.toString(sumOfLines[6]), Long.toString(sumOfLines[7]), Long.toString(sumOfLines[8])}
        };

        String[] columnNames = {
            "Group_number", "Sample_number", "description1", "description2", "e_perf_red", "e_gap_magenta", "e_overhang_pink", "e_underfill_orange", "d_perf_blue", "d_gap_cyan", "d_overhang_green", "d_underfill_yellow", "artifact_darkgrey"
        };

        f2.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JTable table = new JTable(rowData, columnNames);
        f2.add(new JScrollPane(table));
        JPanel panel = new JPanel();  // Panel with default FlowLayout

        JButton buttonCopyDataToClipboard = new JButton("Copy to Clipboard...");
        JButton buttonCopyHeaderToClipboard = new JButton("Copy Header to Clipboard...");
        panel.add(buttonCopyDataToClipboard);
        panel.add(buttonCopyHeaderToClipboard);

        // Copy results to system clipboard
        TextTransfer textTransfer = new TextTransfer();
        textTransfer.setClipboardContents(textForTextPanel);

        // Handler for copying data to clipboard
        buttonCopyDataToClipboard.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e1) {
                TextTransfer textTransfer = new TextTransfer();
                textTransfer.setClipboardContents(textForTextPanel);
            }
        });

        // Handler for copying headers to clipboard
        buttonCopyHeaderToClipboard.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e2) {
                TextTransfer textTransfer = new TextTransfer();
                textTransfer.setClipboardContents(headerForTextPanel);
            }
        });

        BoxLayout box = new BoxLayout(f2.getContentPane(), 1);
        f2.getContentPane().setLayout(box);

        f2.getContentPane().add(panel);
        f2.setSize(800, 100);
        f2.setVisible(true);
    }

    /**
     * Displays measurement results using ImageJ's TextPanel.
     * TODO: Consider saving files directly (see TextPanel.java, Measurements.java,
     *       ResultsTable.java, Analyzer.java for implementation ideas)
     */
    public void showImportantData() {
        final TextPanel textPanel = new TextPanel("Results of group/sample " + groupNumber + "/" + sampleNumber);

        headerForTextPanel = ("Group_number\tSample_number\tdescription1\tdescription2\te_perf_red\te_gap_magenta\te_overhang_pink\te_underfill_orange\td_perf_blue\td_gap_cyan\td_overhang_green\td_underfill_yellow\tartifact_darkgrey");
        textForTextPanel = (groupNumber + "\t" + sampleNumber + "\t" + description1 + "\t" + description2 + "\t" + sumOfLines[0] + "\t" + sumOfLines[1] + "\t" + sumOfLines[2] + "\t" + sumOfLines[3] + "\t" + sumOfLines[4] + "\t" + sumOfLines[5] + "\t" + sumOfLines[6] + "\t" + sumOfLines[7] + "\t" + sumOfLines[8]);

        textPanel.setColumnHeadings(headerForTextPanel);
        textPanel.appendLine(textForTextPanel);

        JFrame jf = new JFrame("Important Data of the evaluation process");
        JPanel panel = new JPanel();  // Panel with default FlowLayout

        JButton buttonCopyDataToClipboard = new JButton("Copy to Clipboard...");
        JButton buttonCopyHeaderToClipboard = new JButton("Copy Header to Clipboard...");
        panel.add(buttonCopyDataToClipboard);
        panel.add(buttonCopyHeaderToClipboard);

        // Copy results to system clipboard
        TextTransfer textTransfer = new TextTransfer();
        textTransfer.setClipboardContents(textForTextPanel);

        // Handler for copying data to clipboard
        buttonCopyDataToClipboard.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e1) {
                TextTransfer textTransfer = new TextTransfer();
                textTransfer.setClipboardContents(textForTextPanel);
            }
        });

        // Handler for copying headers to clipboard
        buttonCopyHeaderToClipboard.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e2) {
                TextTransfer textTransfer = new TextTransfer();
                textTransfer.setClipboardContents(headerForTextPanel);
            }
        });

        BoxLayout box = new BoxLayout(jf.getContentPane(), 1);
        jf.getContentPane().setLayout(box);
        jf.getContentPane().add(textPanel);
        jf.getContentPane().add(panel);
        // setBounds: window upper left corner at (x, y), with specified width and height
        jf.setBounds(100, 100, 950, 200);
        jf.setVisible(true);
    }

    /**
     * Helper class for delegating repainting to a separate thread.
     * Adapted from Orthogonal_Views.java (Dimiter Prodanov)
     *
     * @author Albert Cardona
     */
    private class Updater extends Thread {
        long request = 0;

        // Constructor auto-starts the thread
        Updater() {
            super("Orthogonal Views Updater");
            setPriority(Thread.NORM_PRIORITY);
            start();
        }

        void doUpdate() {
            if (isInterrupted()) return;
            synchronized (this) {
                request++;
                notify();
            }
        }

        void quit() {
            interrupt();
            synchronized (this) {
                notify();
            }
        }

        @Override
        public void run() {
            while (!isInterrupted()) {
                try {
                    final long r;
                    synchronized (this) {
                        r = request;
                    }

                    // Call update from this thread
                    if (r > 0)
                        exec();

                    synchronized (this) {
                        if (r == request) {
                            request = 0;  // Reset
                            wait();
                        }
                        // Otherwise loop through to update again
                    }
                } catch (Exception e) {
                }
            }
        }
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

// Available predefined colors:
// Color.BLACK, Color.DARK_GRAY, Color.GRAY, Color.LIGHT_GRAY, Color.WHITE,
// Color.MAGENTA, Color.RED, Color.PINK, Color.ORANGE, Color.YELLOW,
// Color.GREEN, Color.CYAN, Color.BLUE
