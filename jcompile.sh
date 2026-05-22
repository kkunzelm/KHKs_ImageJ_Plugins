#!/bin/bash                                                                                               
  mkdir -p build                                                                                            
  rm -rf build/*                                                                                            
                                                                                                            
  JAVAC_OPTS=(                                                                                              
      -d build                                                                                              
      -cp "../ij.jar:../external/*"                                                                         
      -source 1.8                                                                                           
      -target 1.8                                                                                           
  )                                                                                                         
                                                                                                            
  javac "${JAVAC_OPTS[@]}" src/**/*.java && \                                                               
  jar cf KHKs_match3d_2_.jar -C build .                                                                     
                                                                                                            
  echo "Created KHKs_match3d_2_.jar"
