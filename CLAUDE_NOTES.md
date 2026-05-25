# Claude Session Notes - ImageJ Plugins Monorepo

## Project Overview
Monorepo containing ImageJ plugins developed by Prof. Dr. Karl-Heinz Kunzelmann for dental research and image analysis.

## Directory Structure
```
/home/kkunzelm/claude-code/imagej-plugins/
├── README.md                 # Monorepo documentation
├── TODO.md                   # Tasks and known issues
├── ij.jar                    # ImageJ core
├── external/                 # Shared dependencies (JAMA, vecmath, ij-plugins-toolkit)
├── ImageJ/                   # ImageJ installation
│   └── plugins/              # Plugin installation directory
├── internal-KHKs_Plugins/    # Backup (untouched, gitignored)
├── internal-infos/           # Internal documentation (gitignored)
│
├── KHKs_match3d_2/           # 3D surface registration (FULLY REFACTORED)
├── KHKs_microCT/             # MicroCT import/export tools
├── KHKs_QLF/                 # Quantitative Light-induced Fluorescence
├── KHKs_QuantiGap/           # Gap measurement tools
├── KHKs_StackReducing/       # Stack binning utilities
├── KHKs_StackSRG/            # Seeded Region Growing (HAS BUILD ISSUES)
└── KHKs_Utilities/           # General utilities (NaN handling, etc.)
```

## Build Status (2025-05-25)

| Plugin | Status | Notes |
|--------|--------|-------|
| KHKs_match3d_2 | ✓ BUILD OK (113 KB) | Fully refactored, no code deprecations |
| KHKs_microCT | ✓ BUILD OK (104 KB) | No code deprecations (fixed) |
| KHKs_QuantiGap | ✓ BUILD OK (67 KB) | 25 remaining warnings (setDisplayList deprecated) |
| KHKs_Utilities | ✓ BUILD OK (61 KB) | No code deprecations (fixed) |
| KHKs_QLF | ✓ BUILD OK (28 KB) | No code deprecations (fixed) |
| KHKs_StackReducing | ✓ BUILD OK (10 KB) | No code deprecations |
| KHKs_StackSRG | ✗ BUILD FAILED | API incompatibility with ij-plugins-toolkit |

Note: All plugins show 4 "options" warnings about source/target 8 being deprecated (build config, not code).

## Build Commands
```bash
cd <plugin-directory>
ant resolve     # Download dependencies (first time)
ant build       # Compile and create JAR
ant clean       # Remove build artifacts
ant rebuild     # Clean and rebuild
```

## KHKs_StackSRG Issue
The `SeededRegionGrowingForStacksWithMask.java` uses older ij-plugins-toolkit API:
- Code uses: `setSeeds(Point[][])`
- Current toolkit (1.5.2) requires: `setSeeds(ByteProcessor)`
- **Fix option:** Use older toolkit JAR from `/home/kkunzelm/IJ-Netbeans/ij-plugins_toolkit_src_1.3.0_r1107/dist/ij-plugins_toolkit.jar`

## Package Structure (KHKs_match3d_2)
Changed from `de.lmu.dental.match3d` to `de.kunzelmann.match3d` (user owns domain, personal work).

Packages:
- `de.kunzelmann.match3d` - Core ICP algorithm, SVD, KD-tree
- `de.kunzelmann.match3d.geometry` - Pnt3d, Vec3, Ray, Triangle3D
- `de.kunzelmann.match3d.marchingcubes` - GridCell, Vertex, Triangle, MarchingCubes

## Dependencies (external/)
- JAMA 1.0.3 (matrix operations)
- vecmath 1.5.2 (3D vector math)
- imagescience 3.0.0 (image processing)
- TransformJ_ 4.0.0 (transformations)
- ij-plugins_toolkit-nodep.jar (SRG algorithm)

## Next Steps (from TODO.md)
- Add README.md files to individual plugins
- Add copyright headers to source files
- Refactor/improve code in newer plugins (like was done for KHKs_match3d_2)

## Session History
- 2025-05-21: Initial monorepo setup with Ant/Ivy build system
- 2025-05-22: Refactored KHKs_match3d_2 package structure
- 2025-05-23: Created marchingcubes package, translated German comments
- 2025-05-23: Set up monorepo with all 7 plugins from internal-KHKs_Plugins
- 2025-05-23: Built all plugins (6 successful, 1 with API issues)
- 2025-05-24: GreyAnimate_ enhanced with ROI synchronization for Match3D workflow
  - Creates separate Greycast window (shaded visualization) alongside original
  - ROIs automatically synchronized via WindowListener when switching windows
  - Greycast marks z=0/NaN areas as NaN, cos(theta)<0.01 as black
  - Match3D updated to read z-values from stack slice 1 (backward compatibility)
  - README.md updated with GreyAnimate workflow documentation
- 2025-05-24: GreyAnimate_Neugebauer updated to match GreyAnimate_ features
- 2025-05-24: Code formatting/translation task started (7 plugins)
  - COMPLETE: KHKs_match3d_2, KHKs_QLF, KHKs_StackReducing, KHKs_StackSRG
  - PARTIAL: KHKs_microCT (14/22), KHKs_Utilities (22/24), KHKs_QuantiGap (14/15)
  - Remaining files listed in TODO.md with continuation prompt
- 2025-05-24: Code formatting/translation task COMPLETED (all 7 plugins)
  - All Java files formatted with consistent 4-space indentation
  - German comments translated to English
  - Personal/informal comments reformulated professionally
  - Opening braces on same line, proper spacing around operators
  - Blank lines between methods, trailing whitespace removed
  - Final files processed: Import_Clip_ISQ6.java, KHKs_Werth_rek_FileReader.java,
    KHKs_Scanco_ISQ_FileReader.java, ResultsAndText_gj.java
  - All plugins build successfully (only deprecation warnings)

- 2025-05-25: Fixed deprecation warnings across all plugins
  - KHKs_microCT: Fixed getBoundingRect() → getBounds(), getValue(int,int) → getValue(String,int), IJ.write() → IJ.log()
  - KHKs_Utilities: Fixed drawPixels(), getBoundingRect(), Roi constructors, getValue(), IJ.write(), show() → setVisible(true)
  - KHKs_QLF: Fixed new Integer/Float() → valueOf(), added TreeMap generics, added Stack generics
  - KHKs_QuantiGap: Fixed Vector generics, Integer valueOf, setInstanceColor → setStrokeColor, setLineWidth → setStrokeWidth, getModifiers → getModifiersEx, SHIFT_MASK → SHIFT_DOWN_MASK, Event masks → InputEvent masks, PolygonRoi constructors, getBoundingRect, IJ.write, getValue
  - Remaining in KHKs_QuantiGap: setDisplayList(Vector) deprecated - requires refactoring to use Overlay API (more significant change)

## Key Files Reference
- Main ICP plugin: `KHKs_match3d_2/src/de/kunzelmann/match3d/Match3d_withFiducialMarkersAndICPv2_1.java`
- GreyAnimate (Sobel): `KHKs_match3d_2/src/GreyAnimate_.java`
- GreyAnimate (Prewitt): `KHKs_match3d_2/src/GreyAnimate_Neugebauer.java`
- Marching Cubes: `KHKs_match3d_2/src/de/kunzelmann/match3d/marchingcubes/`
- SRG plugin: `KHKs_StackSRG/src/SeededRegionGrowingForStacksWithMask.java`
