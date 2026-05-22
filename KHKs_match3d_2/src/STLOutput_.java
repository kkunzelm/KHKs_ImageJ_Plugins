/*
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



import java.io.*;
import ij.*;
import ij.process.*;
import ij.measure.*;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Vector;
import java.lang.*;

import ij.plugin.filter.PlugInFilter;

import ij.io.*;

//import s_match3d.triangulate.*;
//todo: improve triangulation
// Saves an image described by an ImageProcessor object as a tab-delimited text file. */
// STL File Format

public class STLOutput_ implements PlugInFilter {
    
	private ImageProcessor ip;
	private Calibration cal;
        double scaleX;
        double scaleY;
	
        int width;
	int height;
        Pnt3d validPoints[];
        Pnt3d ret[]; 
        
        static ImagePlus imp;
        

	private String name;
	private String directory;
        
        //Vector temp = new Vector();
        
        /** Helper object for formatting float numbers. */
	private static final NumberFormat FLOAT_FORMATTER;
	static
		{
		FLOAT_FORMATTER = NumberFormat.getNumberInstance(Locale.US);
		FLOAT_FORMATTER.setMinimumFractionDigits(0);
		FLOAT_FORMATTER.setMaximumFractionDigits(1);
		}
        
        public int setup(String arg, ImagePlus imp) {

            return DOES_32;
	}
        
        public void run(ImageProcessor ip) {
            imp = WindowManager.getCurrentImage();
            
            FileInfo fi = imp.getFileInfo();
            scaleX = fi.pixelWidth; 
            scaleY = fi.pixelHeight;

            this.ip = ip;


		String path = getPath("STL-File", ".stl");
                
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
		boolean calibrated = cal!=null && cal.calibrated();    // calibrated wird im MOment nicht verwendet. Ich gehe den Umweg über FileInfo und scaleX/Y
		if (calibrated)
			ip.setCalibrationTable(cal.getCTable());
		else
			ip.setCalibrationTable(null);
		width = ip.getWidth();
		height = ip.getHeight();

		//IJ.showStatus("Exporting as text...");
		

                validPoints = readVerticesForObjectFile();
                for (int i = 0; i < validPoints.length; i++){
                    // System.out.println("validPoints: i " + i + " = "+validPoints[i].x+ " / " + validPoints[i].y + " / " + validPoints[i].z);
                }
                
                //************************
                // ab hier wird triangulate.java aufgerufen
                
                // hier müsste die eigene Punkteliste übergeben werden
                // man benötigt im productive mode nv nicht als Vorgabe. Ergibt sich aus validPoints.length von selbst
                
		XYZ[] points = new XYZ[ validPoints.length+3 ];
		

		for (int i=0; i< points.length-3; i++){
		   
                //hier schleicht sich leicht ein Fehler ein - Array out of bounds pointslength ist um 3 länger als nv
                   
                    points[i] = new XYZ(validPoints[i].x, validPoints[i].y, validPoints[i].z);
                    //System.out.println("i = " + i + " " +points[i].x);
                
                }
                
                // an die Stelle der letzten drei Punkte wird das "Supertriangle" geschrieben
                // belege ich hier nur vor, damit ich keine Fehlermeldung bekomme
     
                points[validPoints.length] = new XYZ(0.0,0.0,0.0);
                points[validPoints.length+1] = new XYZ(0.0,0.0,0.0);
                points[validPoints.length+2] = new XYZ(0.0,0.0,0.0);
                
                ITRIANGLE[] triangles = new ITRIANGLE[ validPoints.length*3 ];
		
		for (int i=0; i<triangles.length; i++){
			triangles[i] = new ITRIANGLE();
                }
                
		int ntri = triangulate.Triangulate( validPoints.length, points, triangles );  // points und triangles sind arrays
	         
                pw.println("solid khk");                
                
		for (int tt=0; tt<ntri; tt++)
		{
                         XYZ a = new XYZ();
                         a = dotProduct(points[triangles[tt].p1],points[triangles[tt].p2],points[triangles[tt].p3]);
                         pw.println("facet normal "+a.x+" "+a.y+" "+a.z);
                           pw.println("outer loop");
                           // todo check: if scaleX and Y are different, the it could be that I have to swap scaleX and scaleY here --- see comment line 260ff
                             pw.println("vertex "+ points[triangles[tt].p1].x*scaleX+" "+points[triangles[tt].p1].y*scaleY+" "+points[triangles[tt].p1].z);
                             pw.println("vertex "+ points[triangles[tt].p2].x*scaleX+" "+points[triangles[tt].p2].y*scaleY+" "+points[triangles[tt].p2].z);
                             pw.println("vertex "+ points[triangles[tt].p3].x*scaleX+" "+points[triangles[tt].p3].y*scaleY+" "+points[triangles[tt].p3].z);
                           pw.println("endloop");
                         pw.println("endfacet");
            
                 
			
		}
	        pw.println("endsolid khk");
                pw.println();
                
                /*
                for (int tt=0; tt<validPoints.length; tt++){
                    pw.println("v "+ FLOAT_FORMATTER.format(points[tt].x)+" "+FLOAT_FORMATTER.format(points[tt].y)+" "+FLOAT_FORMATTER.format(points[tt].z));
                }
                pw.println();
                pw.println("g all");
                pw.println("s 1");
                pw.println();
                pw.println("usemtl green");
                pw.println();
                
                for (int tt=0; tt<ntri; tt++){
                    pw.println("f "+ (triangles[tt].p1+1) + " " + (triangles[tt].p2+1) +  " " +  (triangles[tt].p3+1));
                }
                */
                //*************************    
               
		pw.close();
		IJ.showProgress(1.0);
		//IJ.showStatus("");
	}
		void showErrorMessage(IOException e) {
		String msg = e.getMessage();
		if (msg.length()>100)
			msg = msg.substring(0, 100);
		IJ.error("FileSaver", "An error occured writing the file.\n \n" + msg);
	}
               
   public class Pnt3d {
	public float x, y, z;
	
	public Pnt3d (float x, float y, float z){
		this.x = x;  
		this.y = y;
                this.z = z;
                // System.out.println("Point3d: " + x + " / " + y + " / " + z);
	}
   }
   

   Pnt3d[] readVerticesForObjectFile() {
       
        // method taken from ICPDemoApplet.java
        // generates a long list of valid 3D Points in an 3D Point Array
       
	double sparse_accum = 0.0;    // ist sparce ein Trick sicher zu stellen, dass immer Triplets existieren? Schon, oder?
        double sparse = 0.5;
	Vector temp = new Vector();
	
	    
	    float x = 0, y = 0, z = 0;
             
            float valueX, valueY, valueZ;
            for (int k=0; k<width; k++) {
                for (int l=0; l<height; l++) {
                    valueZ = ip.getPixelValue(k,l);
                    valueX = k;
                    valueY = l;

                    
                    // wichtiges Detail:
                    // ich hatte das Problem, dass die Triangulation nie vollst�ndig war
                    // Grund: die Punkte waren nicht in aufsteigender x Richtung sortiert
                    // durch Vertauschen von Zeile und Spalte (width und height UND valueX = k sowie valueY = l)
                    // erhalte ich jetzt eine richtige Triangulation --- aber um 90 Grad gedreht!
                    
                    // todo... die Null Werte Vorgabe in den Vertizes eliminieren, sonst st�rtzen Dreicke immer ab
                    
                    
                    
                    if (valueZ > 0) {  //abfrage nach g�ltigem Punkt

                            x = valueX;
                            y = valueY;
                            z = valueZ;

                        sparse_accum += (1.0 - sparse);
                        if (sparse_accum < 1.0) {
                            temp.add(new Pnt3d(x, y, z));
                        } else {
                            sparse_accum -= 1.0;
                        }
                     }
                   }
            }
            
	    ret = new Pnt3d[temp.size()];
            temp.toArray(ret); // to preserve type Point3d[]
	    return ret;
   }

   XYZ dotProduct(XYZ P1, XYZ P2, XYZ P3){
       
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
         
        
        The cross product of two sides of the triangle equals the surface normal. So, if V = P2 - P1 and W = P3 - P1, and N is the surface normal, then:

        Nx=(Vy∗Wz)−(Vz∗Wy)
        Ny=(Vz∗Wx)−(Vx∗Wz)
        Nz=(Vx∗Wy)−(Vy∗Wx)
        */
       
       
       // bei dieser Regel gehen die beiden Vektoren, mit denen die Normale berechnet wird 
       // beide vom Punkt P1 aus. Die Richtung der Normale ergibt ich nach der Rechten Handregel:
       // Daumen zeigt von P1 nach P2, Zeigefinger zeigt von P1 nach P3, Normale zeigt in Richtung Mittelfinger
       
        XYZ V = new XYZ();
        XYZ W = new XYZ();
       
        V.x = P2.x - P1.x;
        V.y = P2.y - P1.y;
        V.z = P2.z - P1.z;
        
        W.x = P3.x - P1.x;
        W.y = P3.y - P1.y;
        W.z = P3.z - P1.z;        
            
        XYZ N = new XYZ();
        N.x = V.y*W.z - V.z*W.y;
        N.y = V.z*W.x - V.x*W.z;
        N.z = V.x*W.y - V.y*W.x;
        

        
        /*
        
        Cross product vectors can vary in size depending upon the components, so in order for OpenGL to make some comparisons needed for lighing, it is necessary to "normalize" the result by making them all uniform in some way. This is done by creating a normal vector with distance of one (1) unit long. To scale the normal, it is necessary to divide each component part by the total length or distance of the cross product vector which will scale each portion appropriately. 

        The length of the cross product vector or its distance is calculated with the following formula:
        dist = SQRT( cross[x]2 + cross[y]2 + cross[z]2)

        The components of the normal would then become:
        norm[x] = cross[x] / dist
        norm[y] = cross[y] / dist
        norm[z] = cross[z] / dist
        
        */
        
        double dist = Math.sqrt(N.x*N.x+N.y*N.y+N.z*N.z);
        
        XYZ normOfN = new XYZ();
        
        normOfN.x = N.x/dist;
        normOfN.y = N.y/dist;
        normOfN.z = N.z/dist;
        
        //System.out.println("normal x/y/z: "+a.x+"/"+a.y+"/"+a.z);
        return normOfN;
   }
     
}