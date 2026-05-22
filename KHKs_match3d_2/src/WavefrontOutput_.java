
import java.io.*;
import ij.*;
import ij.process.*;
import ij.measure.*;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Vector;
import java.io.*;

import ij.plugin.filter.PlugInFilter;

import ij.io.*;
import ij.process.*;





// todo: Müllcode vom ersten Versuch entfernen
// todo: Punktearray sortieren
// aus sortiertem Punktearray Triangulation machen
// Sortierkriterium: x,y
// erst nach Zeilen sortieren, dann innerhalb von Zeile nach Spalte
// for n= 0 bis Ende von Liste, n ++
//   1stPoint = n;
//   2ndPoint = n+1;
//   3rdPoint = n+2;
// next n

/** Saves an image described by an ImageProcessor object as a tab-delimited text file. */
public class WavefrontOutput_ implements PlugInFilter {
    
	private ImageProcessor ip;
	private Calibration cal;
	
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

            this.ip = ip;


		String path = getPath("Wavefront-Object-File", ".obj");
                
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
        
	
	
		
        
	/** Saves the image as a tab-delimited text file. */
	public void write(DataOutputStream out) throws IOException {
           
		PrintWriter pw = new PrintWriter(out);
		boolean calibrated = cal!=null && cal.calibrated();
		if (calibrated)
			ip.setCalibrationTable(cal.getCTable());
		else
			ip.setCalibrationTable(null);
		width = ip.getWidth();
		height = ip.getHeight();
		int inc = height/20;
		if (inc<1) inc = 1;
		//IJ.showStatus("Exporting as text...");
		
                        validPoints = readVerticesForObjectFile();
                        
                        
			//if (y%inc==0) IJ.showProgress((double)y/height);
                
                for (int i = 0; i < validPoints.length; i++){
                    // System.out.println("validPoints: i " + i + " = "+validPoints[i].x+ " / " + validPoints[i].y + " / " + validPoints[i].z);
                }
                
                  //************************
                          
               int nv = validPoints.length;
		
		// System.out.println("Reading " + nv + " points.");
		
                // hier m�sste die eigene Punkteliste �bergeben werden
                // man ben�tigt im productive mode nv nicht als Vorgabe. Ergibt sich aus points.length von selbst
                
		XYZ[] points = new XYZ[ nv+3 ];
		
                // an die Stelle der letzten drei Punkte wird das "Supertriangle" geschrieben
                // belege ich hier nur vor, damit ich keine Fehlermeldung bekomme
                
                // System.out.println("Punkt 1");
                
                
                // hier werden die Punkte nur gef�llt, damit im debug mode was passiert

		for (int i=0; i< points.length-3; i++){
			// points[i] = new XYZ( i*4.0, 400.0 * Math.random(), 0.0 );
                    
           //hier Fehler - Array out of bounds pointslength ist um 3 l�nger als nv
                   
		       points[i] = new XYZ(validPoints[i].x, validPoints[i].y, validPoints[i].z);
               // System.out.println("i = " + i + " " +points[i].x);
                
                }
                // // System.out.println("Point nv-1.x " +points[nv-1].x);
                // // System.out.println("points.length = "+points.length+"    nv = "+nv); 
                
                points[nv] = new XYZ(0.0,0.0,0.0);
                //// System.out.println("Point nv.x " +points[nv].x);
                points[nv+1] = new XYZ(0.0,0.0,0.0);
                points[nv+2] = new XYZ(0.0,0.0,0.0);
                
                //// System.out.println("Punkt 2");
                //// System.out.println("Punkt 3");
                
                ITRIANGLE[]	 triangles 	= new ITRIANGLE[ nv*3 ];
		
		for (int i=0; i<triangles.length; i++)
			triangles[i] = new ITRIANGLE();
		// System.out.println("Punkt 4");
		int ntri = triangulate.Triangulate( nv, points, triangles );  // points und triangles sind arrays
	         
                /*
                // System.out.println("size(400,400); noFill();");
		
		for (int tt=0; tt<points.length; tt++)
		{
			// System.out.println("rect("+points[tt].x+","+points[tt].y+", 3, 3);");
		}
		
		for (int tt=0; tt<ntri; tt++)
		{
			// System.out.println("beginShape(TRIANGLES);");
			// System.out.println("vertex( "+points[triangles[tt].p1].x+","+points[triangles[tt].p1].y+");");
			// System.out.println("vertex( "+points[triangles[tt].p2].x+","+points[triangles[tt].p2].y+");");
			// System.out.println("vertex( "+points[triangles[tt].p3].x+","+points[triangles[tt].p3].y+");");
                        // System.out.println("triangle: " + triangles[tt].p1 + " / " + triangles[tt].p2 +  " / " +  triangles[tt].p3);
			// System.out.println("endShape();");
		}
		
                */
                for (int tt=0; tt<nv; tt++){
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
                // // System.out.println("Point3d: " + x + " / " + y + " / " + z);
	}
   }
   

   Pnt3d[] readVerticesForObjectFile() {
       
        // method taken from ICPDemoApplet.java
        // generates a long list of valid 3D Points in an 3D Point Array
       
	double sparse_accum = 0.0;
        double sparse = 0.5;
	Vector temp = new Vector();
	
	    
	    float x = 0, y = 0, z = 0;
             
            float valueX, valueY, valueZ;
            for (int k=0; k<width; k++) {
                for (int l=0; l<height; l++) {
                    valueZ = ip.getPixelValue(l,k);
                    valueX = k;
                    valueY = l;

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

     
}