/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

import de.kunzelmann.match3d.marchingcubes.GridCell;
import de.kunzelmann.match3d.marchingcubes.MarchingCubes;
import de.kunzelmann.match3d.marchingcubes.Triangle;
import de.kunzelmann.match3d.marchingcubes.Vertex;

import ij.*;
import ij.gui.*;
import ij.io.*;
import ij.plugin.filter.PlugInFilter;
import ij.process.*;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Exports an 8-bit grayscale image stack to STL format using the Marching Cubes algorithm.
 *
 * <p>This plugin generates a triangulated isosurface from a 3D volume (image stack)
 * at a user-specified gray level threshold. The output is an ASCII STL file that
 * can be viewed in software like ParaView or imported into CAD programs.
 *
 * <h3>STL Format Specification</h3>
 * <pre>
 * solid name
 *   facet normal n1 n2 n3
 *     outer loop
 *       vertex v11 v12 v13
 *       vertex v21 v22 v23
 *       vertex v31 v32 v33
 *     endloop
 *   endfacet
 * endsolid name
 * </pre>
 *
 * <p>The facet normal is computed using the cross product of two triangle edges.
 * Most STL viewers will recalculate normals, so this is mainly for compatibility.
 *
 * @see MarchingCubes
 */
public class STLOutput_MC implements PlugInFilter {

    /** Size of marching cubes in pixels (controls mesh resolution). */
    private int cubeSize = 4;

    /** Gray value threshold for isosurface extraction. */
    private int isolevel = 128;

    private ImagePlus imp;
    private String name;
    private String directory;

    @Override
    public int setup(String arg, ImagePlus imp) {
        this.imp = imp;
        return DOES_8G + STACK_REQUIRED;
    }

    @Override
    public void run(ImageProcessor ip) {
        if (!showDialog()) {
            return;
        }

        IJ.log("Starting isosurface extraction. Cube size: " + cubeSize + " pixels");

        ImageStack stack = imp.getStack();
        int width = stack.getWidth();
        int height = stack.getHeight();
        int numSlices = stack.getSize();

        String path = getPath("STL-File", ".stl");
        if (path == null) {
            return;
        }

        // Extract isosurface using marching cubes
        List<Triangle> triangles = extractIsosurface(stack, width, height, numSlices);

        // Write STL file
        writeStlFile(path, triangles);

        IJ.log("Completed. Generated " + triangles.size() + " triangles.");
    }

    /**
     * Extracts the isosurface from the image stack using the Marching Cubes algorithm.
     *
     * @param stack the image stack
     * @param width image width
     * @param height image height
     * @param numSlices number of slices in the stack
     * @return list of triangles forming the isosurface
     */
    private List<Triangle> extractIsosurface(ImageStack stack, int width, int height, int numSlices) {
        List<Triangle> triangles = new ArrayList<>();

        // Process each cube in the volume
        for (int k = 0; k < numSlices - cubeSize; k += cubeSize) {
            ImageProcessor sliceK = stack.getProcessor(k + 1);
            ImageProcessor sliceKPlusCube = stack.getProcessor(k + 1 + cubeSize);

            IJ.log("Processing slice " + k + " of " + numSlices);

            for (int j = 0; j < height - cubeSize; j += cubeSize) {
                for (int i = 0; i < width - cubeSize; i += cubeSize) {
                    GridCell grid = setupGridCell(sliceK, sliceKPlusCube, k, j, i);
                    Triangle[] cubeTriangles = MarchingCubes.polygonise(grid, isolevel);

                    // Add non-degenerate triangles to the list
                    for (Triangle tri : cubeTriangles) {
                        if (!tri.isDegenerate()) {
                            triangles.add(tri);
                        }
                    }
                }
            }
        }

        return triangles;
    }

    /**
     * Sets up a grid cell with vertex positions and scalar values from two adjacent slices.
     *
     * @param sliceK the lower slice
     * @param sliceKPlusCube the upper slice (offset by cubeSize)
     * @param k z-coordinate (slice index)
     * @param j y-coordinate
     * @param i x-coordinate
     * @return configured grid cell
     */
    private GridCell setupGridCell(ImageProcessor sliceK, ImageProcessor sliceKPlusCube,
                                    int k, int j, int i) {
        GridCell grid = new GridCell();

        // Lower slice vertices (z = k)
        grid.x[0] = i;
        grid.y[0] = j;
        grid.z[0] = k;
        grid.val[0] = sliceK.getPixel(i, j);

        grid.x[1] = i + cubeSize;
        grid.y[1] = j;
        grid.z[1] = k;
        grid.val[1] = sliceK.getPixel(i + cubeSize, j);

        grid.x[2] = i + cubeSize;
        grid.y[2] = j + cubeSize;
        grid.z[2] = k;
        grid.val[2] = sliceK.getPixel(i + cubeSize, j + cubeSize);

        grid.x[3] = i;
        grid.y[3] = j + cubeSize;
        grid.z[3] = k;
        grid.val[3] = sliceK.getPixel(i, j + cubeSize);

        // Upper slice vertices (z = k + cubeSize)
        grid.x[4] = i;
        grid.y[4] = j;
        grid.z[4] = k + cubeSize;
        grid.val[4] = sliceKPlusCube.getPixel(i, j);

        grid.x[5] = i + cubeSize;
        grid.y[5] = j;
        grid.z[5] = k + cubeSize;
        grid.val[5] = sliceKPlusCube.getPixel(i + cubeSize, j);

        grid.x[6] = i + cubeSize;
        grid.y[6] = j + cubeSize;
        grid.z[6] = k + cubeSize;
        grid.val[6] = sliceKPlusCube.getPixel(i + cubeSize, j + cubeSize);

        grid.x[7] = i;
        grid.y[7] = j + cubeSize;
        grid.z[7] = k + cubeSize;
        grid.val[7] = sliceKPlusCube.getPixel(i, j + cubeSize);

        return grid;
    }

    /**
     * Writes the triangles to an ASCII STL file.
     *
     * @param path output file path
     * @param triangles list of triangles to write
     */
    private void writeStlFile(String path, List<Triangle> triangles) {
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(path)))) {
            pw.println("solid khk");

            for (Triangle tri : triangles) {
                Vertex normal = tri.computeNormal();
                pw.println("facet normal " + normal.x + " " + normal.y + " " + normal.z);
                pw.println("outer loop");
                pw.println("vertex " + tri.p1.x + " " + tri.p1.y + " " + tri.p1.z);
                pw.println("vertex " + tri.p2.x + " " + tri.p2.y + " " + tri.p2.z);
                pw.println("vertex " + tri.p3.x + " " + tri.p3.y + " " + tri.p3.z);
                pw.println("endloop");
                pw.println("endfacet");
            }

            pw.println("endsolid khk");
        } catch (IOException e) {
            showErrorMessage(e);
        }

        IJ.showProgress(1.0);
    }

    /**
     * Shows the parameter dialog for cube size and isolevel.
     *
     * @return true if user clicked OK, false if canceled
     */
    private boolean showDialog() {
        GenericDialog gd = new GenericDialog("Isosurface Extraction (Marching Cubes)");

        gd.addMessage("Configure parameters for isosurface extraction:");
        gd.addNumericField("Cube size (pixels):", cubeSize, 0);
        gd.addNumericField("Isolevel (gray value 0-255):", isolevel, 0);

        gd.showDialog();
        if (gd.wasCanceled()) {
            return false;
        }

        cubeSize = (int) gd.getNextNumber();
        isolevel = (int) gd.getNextNumber();
        return true;
    }

    /**
     * Prompts user for save location and returns the path.
     */
    private String getPath(String type, String extension) {
        name = imp.getTitle();
        SaveDialog sd = new SaveDialog("Save as " + type, name, extension);
        name = sd.getFileName();
        if (name == null) {
            return null;
        }
        directory = sd.getDirectory();
        imp.startTiming();
        return directory + name;
    }

    private void showErrorMessage(IOException e) {
        String msg = e.getMessage();
        if (msg.length() > 100) {
            msg = msg.substring(0, 100);
        }
        IJ.error("FileSaver", "An error occurred writing the file.\n\n" + msg);
    }
}
