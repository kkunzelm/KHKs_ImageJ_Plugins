//todos:
// Auswahlmaske f�r Schwellwert isolevel
// Cubus-Gr�sse cubeSize
// mc steht für Marching Cube... arbeitet auf Stack!!

/*
 * 
 * takes a 8bit-graylevel-stack as input
 * 
 
Format Specifications

An ASCII STL file begins with the line:

 solid name

where name is an optional string. The file continues with any number of triangles, each represented as follows:

solid name
 facet normal n1 n2 n3
   outer loop
     vertex v11 v12 v13
     vertex v21 v22 v23
     vertex v31 v32 v33
   endloop
 endfacet
 endsolid name

where n1-n3 and v11-v33 are floating point numbers in sign-mantissa'e'-sign-exponent format and concludes with:

 endsolid name

The structure of the format suggests that other possibilities exist (eg Facets with more than one 'loop' or loops with other than three vertices) but in practice, all facets are simple triangles.

White space (spaces, tabs, newlines) may be used anywhere in the file except within numbers or words. The spaces between 'facet' and 'normal' and between 'outer' and 'loop' are required.

The Facet Normal

In both ASCII and binary versions of STL, the facet normal should be a unit vector pointing outwards from the solid object. In most software this may be set to (0,0,0) and the software will automatically calculate a normal based on the order of the triangle vertices using the 'right hand rule'. 
 */



/**
 *
 * @author kkunzelm
 */


import java.io.*;
import ij.*;
import ij.process.*;
import ij.measure.*;
import java.text.NumberFormat;
import java.util.Locale;

import java.io.*;

import ij.plugin.filter.PlugInFilter;
import ij.gui.*;
import ij.io.*;
import ij.process.*;
//import s_match3d.MarchingCubes.*;


//todo: improve triangulation


// Saves an image described by an ImageProcessor object as a tab-delimited text file. */
// STL File Format

public class STLOutput_MC implements PlugInFilter {
    
        int cubeSize = 4; // in pixels
        ImagePlus imp;
        ImageProcessor ipSliceK;
        ImageProcessor ipSliceKplus1;
        
        
        boolean run_verbose;
        boolean run_debug = false;
	
        int width;
	int height;
        int numSlices;
      
        GRIDCELL grid;
        
	private String name;
	private String directory;

        int isolevel = 128;

        
        int triangleMax = 100;
        int ntriang;
        TRIANGLE[] triangle = new TRIANGLE[ triangleMax];
    
       
        /** Helper object for formatting float numbers. */
	private static final NumberFormat FLOAT_FORMATTER;
	static
		{
		FLOAT_FORMATTER = NumberFormat.getNumberInstance(Locale.US);
		FLOAT_FORMATTER.setMinimumFractionDigits(0);
		FLOAT_FORMATTER.setMaximumFractionDigits(1);
		}
        
        public int setup(String arg, ImagePlus imp) {
            this.imp = imp;
            return DOES_8G+STACK_REQUIRED;
	}
        
        public void run(ImageProcessor ip) {

            //grid = null;
            run_verbose = false;
            dialogMask();
            System.out.println("hello...starting our business. The size of the cubes is "+cubeSize+ "[pixels]");
     
            // get stack dimensions
            
            numSlices = imp.getStackSize();
            if (run_verbose) System.out.println("numSlices" + numSlices);
            ImageStack stack = imp.getStack();
            width = stack.getWidth();
            height = stack.getHeight();
            if (run_verbose) System.out.println(width + ":" + height);

            

            
            
            String path = getPath("STL-File", ".stl");
            
            // I would put the call to marching cubes here
            for (int t=0; t<triangleMax; t++){
                XYZ p1 = new XYZ();
                XYZ p2 = new XYZ();
                XYZ p3 = new XYZ();
                triangle[t] = new TRIANGLE(p1,p2,p3);
            }
            ntriang = 0;
            //Get a slice 
            for (int k=0;k<numSlices-cubeSize;k=k+cubeSize) {               //todo: check -> -2 or -1 correct?
		ipSliceK = stack.getProcessor(k+1);
                ipSliceKplus1 = stack.getProcessor(k+1+cubeSize);    // cubeSize ber�cksichtigen
                //if (k % (numSlices/10) == 0)
			System.out.println("Slice " + k + " of "+numSlices);
            		for (int j=0;j<height-cubeSize;j=j+cubeSize) {
                		for (int i=0;i<width-cubeSize;i=i+cubeSize) {
                                    if (run_verbose) System.out.println("k,j,i: "+k+", "+j+", "+i);
                                    grid = new GRIDCELL();
                                    setupGridCell(k, j, i);
                                    //System.out.println("grid.p0.x: "+grid.p[0].x);
                                    TRIANGLE[] addTriangles;
                                    
                                    addTriangles = new TRIANGLE[MarchingCubes.Polygonise(grid, isolevel).length];
                       
                                    if (run_debug) System.out.println("breakpoint 1");
                                    
                                    addTriangles=MarchingCubes.Polygonise(grid, isolevel);
                                    
                                    
                                    if (run_debug) System.out.println("breakpoint 2");
                                    
                                    /* Check that we haven't exceeded the edge list size */
                                    
                                    // unbedingt ntriang �berpr�fen ... 
                                    
                                    if (ntriang+addTriangles.length >= triangleMax)
                                    {
                                            triangleMax += 100;
                                            TRIANGLE[] triangle_n = new TRIANGLE[triangleMax];
                                            for (int ie=0; ie<triangleMax; ie++) {
                                                XYZ p1 = new XYZ();
                                                XYZ p2 = new XYZ();
                                                XYZ p3 = new XYZ();
                                                triangle_n[ie] = new TRIANGLE(p1,p2,p3);
                                            }
                                            System.arraycopy(triangle, 0, triangle_n, 0, triangle.length);
                                            triangle = triangle_n;
                                    }
                                    if (run_debug) System.out.println("breakpoint 3");
                                    
                                    // unbedingt ntriang �berpr�fen ... 
                                    // hier auch noch nuller eliminieren ... cubeindex null - k�nnte man auch �ber eine
                                    // zus�tzliche boolean in TRIANGLE l�sen
                                    
                                    for (int trilen=0; trilen<addTriangles.length;trilen++){
                                                                   // todo check. when do I have to add 1 - here or after triangle
                                        
                                        
                                        if (addTriangles[trilen].p1.x != 0 && addTriangles[trilen].p1.y != 0 &&  addTriangles[trilen].p1.z != 0 &&  
                                            addTriangles[trilen].p2.x != 0 && addTriangles[trilen].p2.y != 0 &&  addTriangles[trilen].p2.z != 0 &&
                                            addTriangles[trilen].p3.x != 0 && addTriangles[trilen].p3.y != 0 &&  addTriangles[trilen].p3.z != 0){
                                                    triangle[ntriang]=addTriangles[trilen];
                                                    //System.out.println(triangle[ntriang].p1.x+" "+triangle[ntriang].p1.y+" "+triangle[ntriang].p1.z);
                                                //System.out.println(addTriangles[0].p2.x+" "+addTriangles[0].p2.y+" "+addTriangles[0].p2.z);
                                                //System.out.println(addTriangles[0].p3.x+" "+addTriangles[0].p3.y+" "+addTriangles[0].p3.z);
                                            ntriang = ntriang+1;
                                        }
                                        
                                         
                                    }
                                     
                                   if (run_debug) System.out.println("breakpoint 4");
                                }
                        }
            }
            
            

            
            // call to write-out routine comes here

            try {

                    //TextEncoder file = new TextEncoder(imp.getProcessor(), cal, precision);
                    DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(path)));
                    //file.
                    write(out);
                    out.close();
            }
            catch (IOException e) {
                    showErrorMessage(e);
            }
	}
        
     
        GRIDCELL setupGridCell(int k, int j, int i){
            
            boolean want_see_all;
            want_see_all = false;
            
            grid.x[0]=i;
            grid.y[0]=j;
            grid.z[0]=k;
            grid.val[0] = ipSliceK.getPixel(i,j);  
            
            if (want_see_all) System.out.println("grid " +grid.x[0]+" "+grid.y[0]+" "+grid.z[0]+" val:"+grid.val[0]);

            grid.x[1]=i+cubeSize;
            grid.y[1]=j;
            grid.z[1]=k;
            grid.val[1] = ipSliceK.getPixel(i+cubeSize,j);
            
            if (want_see_all) if (want_see_all) System.out.println("grid " +grid.x[1]+" "+grid.y[1]+" "+grid.z[1]+" val:"+grid.val[1]);

            
            grid.x[2]=i+cubeSize;
            grid.y[2]=j+cubeSize;
            grid.z[2]=k;
            grid.val[2] = ipSliceK.getPixel(i+cubeSize,j+cubeSize); 
            
            if (want_see_all) System.out.println("grid " +grid.x[2]+" "+grid.y[2]+" "+grid.z[2]+" val:"+grid.val[2]);
            grid.x[3]=i;
            grid.y[3]=j+cubeSize;
            grid.z[3]=k;
            grid.val[3] = ipSliceK.getPixel(i,j+cubeSize);  
            
            if (want_see_all) System.out.println("grid " +grid.x[3]+" "+grid.y[3]+" "+grid.z[3]+" val:"+grid.val[3]);

            grid.x[4]=i;
            grid.y[4]=j;
            grid.z[4]=k+cubeSize;
            grid.val[4] = ipSliceKplus1.getPixel(i,j);
            
            if (want_see_all) System.out.println("grid " +grid.x[4]+" "+grid.y[4]+" "+grid.z[4]+" val:"+grid.val[4]);

            
            grid.x[5]=i+cubeSize;
            grid.y[5]=j;
            grid.z[5]=k+cubeSize;
            grid.val[5] = ipSliceKplus1.getPixel(i+cubeSize,j); 
            
            if (want_see_all) System.out.println("grid " +grid.x[5]+" "+grid.y[5]+" "+grid.z[5]+" val:"+grid.val[5]);

            
            grid.x[6]=i+cubeSize;
            grid.y[6]=j+cubeSize;
            grid.z[6]=k+cubeSize;
            grid.val[6] = ipSliceKplus1.getPixel(i+cubeSize,j+cubeSize);
            
            if (want_see_all) System.out.println("grid " +grid.x[6]+" "+grid.y[6]+" "+grid.z[6]+" val:"+grid.val[6]);

            
            grid.x[7]=i;
            grid.y[7]=j+cubeSize;
            grid.z[7]=k+cubeSize;
            grid.val[7] = ipSliceKplus1.getPixel(i,j+cubeSize); 
            
            if (want_see_all) System.out.println("grid " +grid.x[7]+" "+grid.y[7]+" "+grid.z[7]+" val:"+grid.val[7]);

            
            return grid;
        }
               
        
        String getPath(String type, String extension) {
        name = imp.getTitle();
        SaveDialog sd = new SaveDialog("Save as "+type, name, extension);
        name = sd.getFileName();
        if (name==null)
                return null;
        directory = sd.getDirectory();
        imp.startTiming();
        String path = directory+name;
        return path;
	}
		
        
	/** Saves the image as a text file. */
	public void write(DataOutputStream out) throws IOException {
           
		PrintWriter pw = new PrintWriter(out);
		
		
                // **** ab hier erfolgt die Ausgabe �ber die pw.println Befehle
                
                pw.println("solid khk");                
               
		for (int tt=0; tt<ntriang; tt++)
		{
                         XYZ a = new XYZ();
                         a = dotProduct(triangle[tt].p1,triangle[tt].p2);
                         pw.println("facet normal "+a.x+" "+a.y+" "+a.z);
                           pw.println("outer loop");
                             pw.println("vertex "+ triangle[tt].p1.x+" "+triangle[tt].p1.y+" "+triangle[tt].p1.z);
                             pw.println("vertex "+ triangle[tt].p2.x+" "+triangle[tt].p2.y+" "+triangle[tt].p2.z);
                             pw.println("vertex "+ triangle[tt].p3.x+" "+triangle[tt].p3.y+" "+triangle[tt].p3.z);
                           pw.println("endloop");
                         pw.println("endfacet");
            
                 
			
		}
                 
	        pw.println("endsolid khk");
                pw.println();
                
                
                //*************************    
               
		pw.close();
		IJ.showProgress(1.0);
		//IJ.showStatus("");
                System.out.println("ready ..");
	}
		void showErrorMessage(IOException e) {
		String msg = e.getMessage();
		if (msg.length()>100)
			msg = msg.substring(0, 100);
		IJ.error("FileSaver", "An error occured writing the file.\n \n" + msg);
	}
               
  

   XYZ dotProduct(XYZ b, XYZ c){
       
       // for Paraview normalization not necessary
       
       /* dot product a = b x c  -> Wikipedia.org
        *         (a_x)
        *     a = (a_y) , same for b and c
        *         (a_z)    
        * 
        *     a_x = b_y c_z - b_z c_y  
        *     a_y = b_z c_x - b_x c_z  
        *     a_z = b_x c_y - b_y c_x   
        */
        
        
        /* Normalizing a vector involves two steps:
              1   calculate its length, then,
              2   divide each of its (xy or xyz) components by its length. 
       */
        /*
        double norm_b = Math.sqrt((b.x * b.x) + (b.y * b.y) + (b.z * b.z));
        double norm_c = Math.sqrt((c.x * c.x) + (c.y * c.y) + (c.z * c.z));
        
        // normalize b and c
        
        b.x = b.x/norm_b;
        b.y = b.y/norm_b;
        b.z = b.z/norm_b;
        c.x = c.x/norm_c;
        c.y = c.y/norm_c;
        c.z = c.z/norm_c;
        */  
        
        
        
        
        XYZ a = new XYZ();
        a.x = b.y*c.z - b.z*c.y;
        a.y = b.z*c.x - b.x*c.z;
        a.z = b.x*c.y - b.y*c.x;
        //System.out.println("normal x/y/z: "+a.x+"/"+a.y+"/"+a.z);
        return a;
   }
   
   
private void dialogMask(){
    GenericDialog gd = new GenericDialog("Kunzelmann`s Isosurfacer with marching cube algorithm");

                     

                        gd.addMessage("\nEnter the values for \n   the size of the marching cubes \n   and the grey value for the isosurface");

                        gd.addNumericField("size of cubes [pixels]: ", cubeSize, 0);
                        gd.addNumericField("gray value for the isosurface [0-256]: ", isolevel, 0);
                        
                        
                        
                        gd.showDialog();
                        if (gd.wasCanceled()) {
                            
                            return;
                        }

                        cubeSize = (int)gd.getNextNumber();
                        isolevel = (int)gd.getNextNumber();
                        

} 
}

//XYZ[] points = new XYZ[ validPoints.length+3 ];


/* COPIED FROM: http://local.wasp.uwa.edu.au/~pbourke/geometry/polygonise/

 The indexing convention for vertices and edges used in the algorithm are shown below 

 *           4------4------ 5
 *          / |            /|
 *         /  8           / |
 *        7   |          5  9
 *        /   |          /  | 
 *       /    0----0----/---1
 *      7----/-6------6    /
 *      |   /          |  /
 *      11 3          10 1
 *      | /           | /
 *      3------2------2
 * 
 * 
The first part of the algorithm uses a table (edgeTable) which maps the vertices under the isosurface to the intersecting edges. An 8 bit index is formed where each bit corresponds to a vertex. 

   cubeindex = 0;
   if (grid.val[0] < isolevel) cubeindex |= 1;
   if (grid.val[1] < isolevel) cubeindex |= 2;
   if (grid.val[2] < isolevel) cubeindex |= 4;
   if (grid.val[3] < isolevel) cubeindex |= 8;
   if (grid.val[4] < isolevel) cubeindex |= 16;
   if (grid.val[5] < isolevel) cubeindex |= 32;
   if (grid.val[6] < isolevel) cubeindex |= 64;
   if (grid.val[7] < isolevel) cubeindex |= 128;

Looking up the edge table returns a 12 bit number, each bit corresponding to an edge, 
0 if the edge isn't cut by the isosurface, 1 if the edge is cut by the isosurface. 
If none of the edges are cut the table returns a 0, 
this occurs when cubeindex is 0 (all vertices below the isosurface) or 
0xff (all vertices above the isosurface). 

The intersection points are now calculated by linear interpolation. 
If P1 and P2 are the vertices of a cut edge and V1 and V2 are the scalar values 
at each vertex, the the intersection point P is given by 

    P = P1 + (isovalue - V1) (P2 - P1) / (V2 - V1) 

The last part of the algorithm involves forming the correct facets from the 
positions that the isosurface intersects the edges of the grid cell. 
Again a table (triTable) is used which this time uses the same cubeindex 
but allows the vertex sequence to be looked up for as many triangular 
facets are necessary to represent the isosurface within the grid cell. 
There at most 5 triangular facets necessary. 

example

Lets say vertex 0 and 3 are below the isosurface. cubeindex will then be 0000 1001 == 9. 
The 9th entry into the egdeTable is 905hex == 1001 0000 0101 
which means edge 11,8,2, and 0 are cut and so we work out the 
vertices of the intersection of the isosurface with those edges. 
Next, 9 in the triTable is 0, 11, 2, 8, 11, 0. 
This corresponds to 2 triangular facets, one between the 
intersection of edge 0 11 and 2. The other between the intersections along edges 8 11 and 0. 

*/
