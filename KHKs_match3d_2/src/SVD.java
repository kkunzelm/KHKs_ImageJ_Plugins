/*************************************************************************
 *  Compilation:  javac -classpath .:jama.jar SVD.java
 *  Execution:    java  -classpath .:jama.jar SVD
 *  Dependencies: jama.jar
 *  
 *  Test client for computing singular values of a matrix.
 *  
 *       http://math.nist.gov/javanumerics/jama/
 *       http://math.nist.gov/javanumerics/jama/Jama-1.0.1.jar
 *
 *************************************************************************/

import Jama.Matrix;
import Jama.SingularValueDecomposition;

public class SVD {
   public static void main(String[] args) { 

      // create M-by-N matrix that doesn't have full rank
      /*int M = 8, N = 5;
      Matrix B = Matrix.random(5, 3);
      Matrix A = Matrix.random(M, N).times(B).times(B.transpose()); 
      */
      
      /* 
       * todo: als Test, ob die Zerlegung stimmt
       * einfach USV^T Matrix-Multiplizieren, dann muss A rauskommen 
       */ 
 
      // Drill to show different ways to construct a matrix 
      
      double[][] anyArrayKH = new double[3][3];
      //double [][] anyArrayKH = { { -3,  3,  9 }, { 12,  3, 9 }, { 6,  3, 18 } };
      anyArrayKH[0][0]=-3;
      anyArrayKH[0][1]=3;
      anyArrayKH[0][2]=9;
      Matrix anyMatrixKH = new Matrix(anyArrayKH);
      System.out.print("anyMatrixKH: ");
      anyMatrixKH.print(9, 6);
      
      
      Matrix A = new Matrix(new double[][] { { -3,  3,  9 },
                                             { 12,  3, 9 },
                                             { 6,  3, 18 } });
       

      
      System.out.print("A = ");
      A.print(9, 6);

      // compute the singular vallue decomposition
      System.out.println("A = U S V^T");
      System.out.println();
      SingularValueDecomposition s = A.svd();
      System.out.print("U = ");
      Matrix U = s.getU();
      U.print(9, 6);
      System.out.print("Sigma = ");
      Matrix S = s.getS();
      S.print(9, 6);
      System.out.print("V = ");
      Matrix V = s.getV();
      
      double [][] vArray = V.getArrayCopy();
      
      V.print(9, 6);
      
      System.out.println("KH: 1st element of V: " + vArray[0][0]);
      
      for (int i = 0; i < V.getRowDimension(); i++){
  
          for (int j = 0; j < V.getColumnDimension(); j++){
              System.out.println("KH: "+i+","+j+" element of V: " + vArray[i][j]);
          }
      }
      
      System.out.println("KH: det(V): "+V.det());
      System.out.println("rank = " + s.rank());
      System.out.println("condition number = " + s.cond());
      System.out.println("2-norm = " + s.norm2());

      // print out singular values
      System.out.print("singular values = ");
      Matrix svalues = new Matrix(s.getSingularValues(), 1);
      svalues.print(9, 6);
   }

}
