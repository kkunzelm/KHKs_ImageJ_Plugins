# Claude Session Notes - ImageJ Plugins Project

## Project Overview
ImageJ plugin collection for 3D surface matching and analysis (KHKs_match3d_2).

## Directory Structure
```
/home/kkunzelm/claude-code/imagej-plugins/
├── KHKs_match3d_2/          # Main plugin project
│   ├── src/                 # Source files (28 Java files)
│   ├── build/               # Compiled classes (gitignored)
│   ├── dist/                # Output JAR (gitignored)
│   ├── build.xml            # Ant build file
│   ├── ivy.xml              # Ivy dependencies
│   └── ivysettings.xml      # Ivy repository config
├── external/                # Downloaded dependencies (JAMA, vecmath, etc.)
├── ImageJ/                  # ImageJ installation
│   └── plugins/             # Plugin installation directory
├── internal-KHKs_Plugins/   # Backup/working copies (gitignored)
└── ij.jar                   # Duplicate - can be removed
```

## Important: Running ImageJ
ImageJ looks for plugins relative to where ij.jar is located.
- Run from `ImageJ/` directory, OR
- Use: `java -Dplugins.dir=/path/to/ImageJ -jar ij.jar`

## Build Commands
```bash
cd KHKs_match3d_2
ant clean build    # Compile and create JAR
ant install        # Copy JAR to ImageJ/plugins
ant run            # Launch ImageJ with plugin
```

## Dependencies (ivy.xml)
- JAMA 1.0.3 (matrix operations)
- vecmath 1.5.2 (3D vector math)
- imagescience 3.0.0 (image processing)
- TransformJ_ 4.0.0 (transformations)

## Plugin Menu Structure
**File > Import:**
- Viff Reader (.xv)

**File > Save As:**
- STL (Delaunay)...
- STL (Marching Cubes)...
- STL (Vec3 based)...
- Wavefront OBJ...
- Viff (.xv)...

**Plugins > KHKs Match3D:**
- GreyAnimate (Sobel)
- GreyAnimate (Prewitt/Neugebauer)
- Fit Plane/Cubic/Sphere
- Match3D with Fiducials + ICP
- Transform 2.5D (apply matrix)

## Key Files
- `Match3d_withFiducialMarkersAndICPv2_1.java` - Main 3D registration plugin (ICP algorithm)
- `KHKsRangeDataTransformJ.java` - Core transformation logic for 2.5D/range data
- `KHKs_RangeDataTransformJ.java` - UI frontend for transformation
- `ViffReader.java` - VIFF image format reader (renamed from KHKs_ViffReader)
- `triangulate.java` - Delaunay triangulation

## Known Issues / Notes
- `TJ_Matrix.saved()` is not public in TransformJ - removed usage in KHKs_RangeDataTransformJ.java
- Deprecation warnings exist (getROIs, getBoundingRect, etc.) - not critical
- Source uses raw types (List, Vector) without generics - causes unchecked warnings

## Session History
- 2025-05: Merged source from IJ-Netbeans and IdeaProjects directories
- 2025-05: Cleaned personal comments (KHK prefixes, German comments)
- 2025-05: Renamed KHKs_ViffReader to ViffReader
- 2025-05: Fixed compilation errors (TJ.error, TJ_Matrix.saved)
- 2025-05: Moved export plugins to File > Save As menu
- 2025-05: Moved unused files to internal-KHKs_Plugins/KHKs_match3d_2/src_unused/
