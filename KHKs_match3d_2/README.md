# Match3D - 3D Surface Registration and Wear Analysis for ImageJ

A suite of ImageJ plugins for registering 2.5D surface scans and quantifying material loss, originally developed for dental wear research.

## Personal Remarks

Over the course of my career, I have developed numerous plugins to support my research. I learned to program using [ImageJ](https://imagej.nih.gov/ij/). As a self-taught developer, my learning was always problem-driven. This approach has clear advantages—project-based motivation leads to rapid progress and tangible results. However, it also has a significant drawback: without formal training, one often feels that the resulting code is inelegant or even amateurish. The fear of embarrassment in the eyes of professional developers creates a substantial barrier to publishing code that could save others considerable effort.

I have also come to understand why so much documentation is inadequate. As a developer, you are relieved when a project finally works. Then everyday responsibilities take over. This is why most of my plugins have been on GitHub for years without even a proper README file.

In 2024, I initiated an effort to improve the documentation of my plugins. However, while working with ImageJ was quite accessible for a self-taught programmer, the evolution to [Fiji](https://fiji.sc/) has made things considerably more complex. Fiji is excellent software—I use it regularly because it includes many plugins that work well together. Yet for hobbyist programmers, the sophisticated software tools required for distributed collaboration present a significant learning curve. In 2024, I thought a new IDE might simplify things. Instead, I spent valuable time learning the intricacies of IDE configuration rather than simply writing code. The time invested in IntelliJ IDEA once again prevented progress on documentation.

Now there is help for this problem. I have utilized [Claude Code](https://claude.ai/claude-code) to assist with this effort and am providing an updated, easier-to-install version of my plugins. Claude has generated the majority of the documentation based on my code, my comments, and extended documentation that I maintain locally.

I have chosen to keep everything as simple as possible. The 2026 workflow involves: installing my plugins, adding the latest ImageJ JAR file, updating external dependencies if necessary, and after successful compilation, manually copying the newly built plugin JAR from the `dist` directory to the ImageJ plugins folder.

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
| **Match3D with Fiducial Markers and ICP** | Main registration plugin. Combines landmark-based coarse alignment with ICP refinement. Supports Point-to-Point (Besl & McKay) and Point-to-Plane (Neugebauer) algorithms with multiple outlier rejection schemes. |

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
| **GreyAnimate (Sobel)** | Creates shaded surface visualization with synchronized ROIs |
| **GreyAnimate (Prewitt/Neugebauer)** | Alternative shading using Neugebauer's linear model |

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
   - Choose ICP algorithm type (Point-to-Point or Point-to-Plane)
   - Select ICP point selection/refinement scheme
   - Choose interpolation method
5. The plugin outputs:
   - Transformed image aligned to the source
   - Transformation matrix (rotation + translation)
   - Registration error statistics

### Using GreyAnimate for Easier Polygon Marking

The original 2.5D depth images (with z-values as pixel intensities) can be difficult to interpret visually. **GreyAnimate (Sobel)** creates a shaded surface visualization that makes it easier to identify landmarks for polygon marking.

#### Workflow

1. **Open your 2.5D depth image** (e.g., a VIFF file)
2. Run **Plugins > KHKs Match3D > GreyAnimate (Sobel)**
   - Creates a "Greycast" window showing the shaded surface
   - The original image remains unchanged
   - Both windows are positioned side by side
3. **Draw your polygon ROI on the Greycast image** (better visualization)
   - Use the Polygon selection tool
   - Complete the polygon (double-click or right-click to close)
4. **Click on the original image window** to activate it
   - The ROI is automatically synchronized to the original image
5. **Use the original image in Match3D** (it contains the z-values needed for registration)

#### Technical Notes

- ROIs are synchronized when switching between windows (window activation)
- The Greycast visualization uses a diffuse reflection model: `intensity = cos(theta)`
- Areas with z=0 or NaN in the original (undefined/shadow regions) are marked as NaN in the Greycast
- Very steep areas (cos(theta) < 0.01) are set to black for better contrast

### ICP Algorithm Types

Match3D offers two ICP algorithm variants:

| Algorithm | Description | Best For |
|-----------|-------------|----------|
| **Point-to-Point (Besl & McKay)** | Minimizes Euclidean distance between corresponding points. Uses SVD for rotation estimation. | Surfaces with distinct features (edges, corners) |
| **Point-to-Plane (Neugebauer)** | Minimizes distance along surface normals. Uses linearized rotation and solves a 6×6 linear system. | Smooth, continuous surfaces where faster convergence is needed |

Point-to-Plane typically converges 5-10x faster on smooth surfaces because it allows tangential "sliding" without penalty. For detailed mathematical background, see [Point-to-Plane ICP Technical Documentation](docs/Point-to-Plane-ICP.md).

### Rotation Representation (Point-to-Plane only)

When using Point-to-Plane ICP, you can select the rotation representation:

| Mode | Description | Recommended For |
|------|-------------|-----------------|
| **Euler Angles (Approximation)** | Direct angle addition for incremental updates. Fast but uses small-angle approximation. | Well-aligned surfaces with small corrections |
| **Quaternion (Exact Composition)** | Uses unit quaternions for mathematically exact rotation composition. No gimbal lock. | Large misalignments (>15°), maximum accuracy |

The quaternion mode provides more accurate rotation updates, especially for larger angular changes, and avoids gimbal lock issues near ±90° pitch.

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

- **Point-to-Point ICP**: SVD-based rotation estimation (Kanatani/Horn method)
- **Point-to-Plane ICP**: Linearized 6-DOF optimization with Cholesky solver (Neugebauer)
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
│   ├── de/kunzelmann/match3d/       # Core registration package
│   │   ├── Match3d_...java          # Main plugin
│   │   ├── ICPAlgorithm2014.java    # Point-to-Point ICP (Besl & McKay)
│   │   ├── ICPPointToPlane.java     # Point-to-Plane ICP (Neugebauer)
│   │   ├── ICPAlgorithmType.java    # Algorithm selection enum
│   │   ├── RotationRepresentation.java  # Rotation mode enum (Euler/Quaternion)
│   │   ├── KDNode.java              # KD-tree for nearest neighbor
│   │   ├── ParameterICP.java        # ICP configuration
│   │   ├── SVD.java                 # Singular value decomposition
│   │   ├── geometry/                # 3D geometry classes
│   │   └── marchingcubes/           # Marching cubes algorithm
│   ├── FitPlaneCubicSphere_.java    # Surface fitting plugin
│   ├── ViffReader.java              # VIFF I/O
│   └── ...                          # Other plugins
├── docs/
│   └── Point-to-Plane-ICP.md        # Technical documentation
├── build.xml                        # Ant build script
└── README.md
```

## History

- **2008**: Initial development for dental wear research
- **2012**: First functional version with ICP registration
- **2014**: Major rewrite with improved algorithms
- **2024**: Code cleanup and modernization
- **2026**: Added Point-to-Plane ICP algorithm (Neugebauer method)
- **2026**: Added quaternion rotation representation for exact rotation composition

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
