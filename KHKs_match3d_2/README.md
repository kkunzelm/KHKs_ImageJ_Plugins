# Match3D - 3D Surface Registration and Wear Analysis for ImageJ

A suite of ImageJ plugins for registering 2.5D surface scans and quantifying material loss, originally developed for dental wear research.

## Purpose

Match3D enables researchers to:

- **Load and visualize** 2.5D depth images (heightmaps) from laser scanners
- **Register (align)** two surfaces using various ICP algorithms
- **Compute difference images** showing surface changes between scans
- **Fit geometric primitives** (planes, spheres) to isolate and measure wear
- **Calculate volume statistics** for quantitative wear analysis

### Dental Wear Analysis Workflow

The primary use case is comparing dental surface scans taken at different time points:

1. **Scan acquisition**: Obtain 3D surface scans of teeth or dental materials using a laser scanner
2. **Coarse alignment**: Use landmark points or center-of-mass to roughly align the surfaces
3. **Fine registration**: Apply ICP algorithms optimized for 2.5D data to achieve precise alignment
4. **Difference calculation**: Subtract aligned surfaces to reveal wear patterns
5. **Quantification**: Use statistics and volume calculations to measure material loss

## Included Plugins

### Core Registration

| Plugin | Description |
|--------|-------------|
| **Match3D with Fiducial Markers and ICP** | Main registration plugin. Combines landmark-based coarse alignment with ICP refinement. Supports multiple outlier rejection schemes. |

### Surface Fitting

| Plugin | Description |
|--------|-------------|
| **FitPlaneCubicSphere** | Fits geometric primitives (plane, cubic polynomial, or sphere) to selected ROIs. Useful for background subtraction and isolating wear regions. |

### File I/O

| Plugin | Description |
|--------|-------------|
| **ViffReader** | Reads Khoros VIFF format depth images |
| **ViffWriter** | Writes Khoros VIFF format depth images |
| **STLOutput** | Exports surfaces as ASCII STL files (Delaunay triangulation) |
| **STLOutput_MC** | Exports surfaces as STL using Marching Cubes |
| **WavefrontOutput** | Exports surfaces as Wavefront OBJ files |
| **SimpleSTL_WriterVec3Based** | Simplified STL export using grid-based triangulation |

### Transformation and Visualization

| Plugin | Description |
|--------|-------------|
| **KHKsRangeDataTransformJ** | Applies transformation matrices to depth images |
| **GreyAnimate** | Creates animated visualizations of depth data |

## Installation

### Requirements

- ImageJ 1.x or Fiji
- Java 8 or higher

### From JAR

1. Download `KHKs_match3d_2.jar` from the releases
2. Copy to your ImageJ/Fiji `plugins` folder
3. Restart ImageJ

### From Source

```bash
# Clone the repository
git clone <repository-url>
cd KHKs_match3d_2

# Build with Ant (downloads dependencies automatically)
ant jar

# Copy to ImageJ plugins folder
cp dist/KHKs_match3d_2.jar /path/to/ImageJ/plugins/
```

## Usage

### Basic Registration Workflow

1. **Open two depth images** in ImageJ (baseline and follow-up scans)
2. **Define landmark points** using the polygon ROI tool on both images
3. Run **Plugins > Match3D > Match3D with Fiducial Markers and ICP**
4. Configure parameters:
   - Select source (model) and target (data) images
   - Choose interpolation method
   - Select ICP refinement scheme
5. The plugin outputs:
   - Transformed image aligned to the source
   - Transformation matrix (rotation + translation)
   - Registration error statistics

### ICP Refinement Schemes

| Scheme | Description | Use Case |
|--------|-------------|----------|
| **refine_clamp** | Rejects pairs beyond threshold × median distance | General outlier rejection |
| **refine_sd** | Rejects pairs beyond mean + k×stdDev | Normally distributed errors |
| **refine_clip** | Keeps only the best N% of correspondences | Heavy outlier contamination |
| **refine_sparse** | Uses every Nth point for speed | Large datasets |
| **refine_unique** | Enforces one-to-one correspondences | Prevents many-to-one matches |

### Surface Fitting

1. **Open a depth image**
2. **Define ROIs** covering flat or spherical reference areas (use ROI Manager)
3. Run **Plugins > Match3D > FitPlaneCubicSphere**
4. Select fitting type:
   - **Plane**: For flat reference surfaces
   - **Cubic**: For gently curved backgrounds
   - **Sphere**: For spherical reference geometry
5. The fitted surface is subtracted, isolating the wear region

## Technical Details

### Coordinate System

- Images represent 2.5D heightmaps: `z = f(x, y)`
- Pixel intensity encodes height (z-value)
- X and Y coordinates derived from pixel position and calibration

### Algorithms

- **Point Registration**: SVD-based rotation estimation (Kanatani/Horn method)
- **Nearest Neighbor Search**: KD-tree with O(log n) lookup
- **Interpolation**: Nearest neighbor, bilinear, or bicubic (Dougherty)
- **Triangulation**: Delaunay triangulation for STL export
- **Surface Extraction**: Marching Cubes for volumetric data

### File Formats

| Format | Extension | Description |
|--------|-----------|-------------|
| VIFF | `.xv`, `.viff` | Khoros Visualization Image File Format |
| STL | `.stl` | Stereolithography (ASCII) |
| OBJ | `.obj` | Wavefront 3D object |

## Building

### Prerequisites

- JDK 8 or higher
- Apache Ant

### Build Commands

```bash
ant compile    # Compile source files
ant jar        # Create plugin JAR
ant clean      # Remove build artifacts
ant javadoc    # Generate API documentation
```

### Dependencies

Dependencies are automatically downloaded to `../external/` on first build:

- ImageJ 1.x
- JAMA (Java Matrix Package)
- Java3D vecmath
- TransformJ

## Project Structure

```
KHKs_match3d_2/
├── src/
│   ├── de/lmu/dental/match3d/       # Core registration package
│   │   ├── Match3d_...java          # Main plugin
│   │   ├── ICPAlgorithm2014.java    # ICP implementation
│   │   ├── KDNode.java              # KD-tree
│   │   ├── ParameterICP.java        # ICP configuration
│   │   ├── SVD.java                 # Singular value decomposition
│   │   └── geometry/                # 3D geometry classes
│   ├── FitPlaneCubicSphere_.java    # Surface fitting plugin
│   ├── ViffReader.java              # VIFF I/O
│   └── ...                          # Other plugins
├── build.xml                        # Ant build script
└── README.md
```

## History

- **2008**: Initial development for dental wear research
- **2012**: First functional version with ICP registration
- **2014**: Major rewrite with improved algorithms
- **2024**: Code cleanup and modernization

## Author

**Prof. Dr. Karl-Heinz Kunzelmann**
Ludwig Maximilians Universität München
Department of Conservative Dentistry and Periodontology

- Email: karl-heinz@kunzelmann.de
- Web: www.kunzelmann.de

## References

- Besl, P.J. & McKay, N.D. (1992). "A Method for Registration of 3-D Shapes." IEEE PAMI.
- Kanatani, K. (1994). "Analysis of 3-D Rotation Fitting." IEEE PAMI, 16(5), 543-549.
- Neugebauer, P. (1991). "Feinjustierung von Tiefenbildern." (Thesis)

## License

MIT License - See [LICENSE](LICENSE) file.

## Notice Regarding Historical Code Origin

This project contains core logic and implementations originally developed circa 2011. Elements of this codebase rely heavily on external open-source code/snippets sourced at that time. Due to the passage of time, the exact original authors, URLs, and licenses for those specific dependencies can no longer be accurately traced.

This repository is published in good faith under the MIT License for historical and educational preservation. If you recognize any of your original code in this repository, please reach out via an Issue or Pull Request—I would be more than happy to properly credit your work, update the license headers, or remove the code if requested.
