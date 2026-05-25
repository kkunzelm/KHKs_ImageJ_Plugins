# Match3D Plugin Documentation

## Current Status: Control Panel + ROI Mask System

The Match3D plugin has been enhanced with:
1. **Persistent Control Panel** - A non-modal window that stays open after registration
2. **ROI Mask System** - Memory-based mask storage for filtering registration points

---

## How to Continue After Session Timeout

When starting a new session, say:
```
Read /home/kkunzelm/claude-code/imagej-plugins/KHKs_match3d_2/ROI_MASK_IMPLEMENTATION.md
```

---

## Quick Reference

### Git Status
- **Branch:** `feature/roi-mask`
- **Main branch:** Clean (before ROI work)
- **To merge when ready:** `git checkout main && git merge feature/roi-mask`

### Build & Install
```bash
cd /home/kkunzelm/claude-code/imagej-plugins/KHKs_match3d_2
ant clean build
cp dist/KHKs_match3d_2_.jar ../ImageJ/plugins/
```

### Run ImageJ
```bash
cd /home/kkunzelm/claude-code/imagej-plugins/ImageJ
java -jar ij.jar
```

### Menu Location
```
Plugins > KHKs Match3D >
    Match3D Fiducials+ICP     (Main registration - opens Control Panel)
    ROI Mask >
        Initialize Mask
        ─────────────
        Select All Pixels
        Unselect All Pixels
        Invert Mask
        ─────────────
        Apply ROI (select)
        Apply ROI (unselect)
        Ellipse...
        Horizontal Strip...
        Vertical Strip...
        ─────────────
        Clip to Z Range...
        Clip to Gradient...
        Clip NaN Pixels
        ─────────────
        Show Overlay (30% red)
        Show Outline Only
        Hide Overlay
        Toggle Overlay
        ─────────────
        Mask Info...
        Remove Mask
```

---

## Match3D Control Panel

### Overview

The Match3D Control Panel is a **persistent window** that replaces the old modal dialog. It stays open after registration, displays transformation results, and allows iterative refinement.

### Panel Layout

```
+-------------------------------------------+
|        Match3D Control Panel              |
+-------------------------------------------+
| --- Image Selection ---                   |
|   Source (Image 1):  [dropdown v]         |
|   Target (Image 2):  [dropdown v]         |
+-------------------------------------------+
| --- ICP Parameters ---                    |
|   Algorithm:         [Point-to-Point v]   |
|   Scheme:            [refine_sd v]        |
|   Clamp (median mult): [3.0    ]          |
|   SD (std dev mult):   [2.5    ]          |
|   Clip (percentile):   [0.90   ]          |
|   Sparse (rate):       [0.50   ]          |
|   Min valid points:    [800    ]          |
+-------------------------------------------+
| --- Options ---                           |
|   [x] Use ROI mask (if available)         |
|   [ ] Save transformation matrix          |
|   [x] Restart with previous transformation (ready) |
|   Interpolation:     [bilinear v]         |
+-------------------------------------------+
| --- Results ---                           |
|   Translation: X: 0.1234  Y: -0.5678  Z: 0.0012 |
|   Rotation:   Rx: 0.0001 Ry: -0.0003 Rz: 0.0002 |
|   ICP Steps:  12                          |
|   Final Error: 0.000045                   |
|   Valid Points: 45678                     |
+-------------------------------------------+
| [Run Registration] [Refresh Images] [Close] |
+-------------------------------------------+
```

### Buttons

#### Run Registration
Executes the registration with current parameters. The button changes to "Running..." during execution.

#### Refresh Images
**Purpose:** Synchronizes the control panel with ImageJ's current state.

**What it does:**
1. Re-scans all currently open images in ImageJ
2. Updates the Source and Target dropdown menus with current image list
3. Preserves your previous selection if those images are still open
4. Updates mask availability for the "Use ROI mask" checkbox
5. Enables/disables the Run button based on image availability

**When to use it:**
- After opening new images that you want to register
- After closing images that were in the dropdown list
- If the dropdown shows "(no images)" or outdated image names
- If images were renamed

#### Close
Closes the control panel window.

### Options

#### Use ROI mask (if available)
When checked, uses the ROI mask (if present) to filter which points are included in the ICP registration. Only selected pixels participate in the alignment.

- **Enabled:** When at least one selected image has a mask
- **Disabled:** When no masks are present on either image

#### Save transformation matrix
When checked, prompts to save the 4x4 transformation matrix to a file after registration completes.

#### Restart with previous transformation
**Key Feature for Iterative Refinement**

When checked, the next registration will use the transformation matrix from the previous run as the starting point for ICP, instead of computing a fresh alignment from fiducial markers.

**Status indicator:**
- `(none yet)` - gray: No previous transformation available
- `(ready)` - green: Previous transformation stored and ready to use

**Use cases:**
- **Iterative refinement:** Run registration, examine result, adjust parameters, run again starting from the previous result
- **Fine-tuning:** When the fiducial marker alignment is good but you want to try different ICP parameters
- **Testing:** Compare results with different outlier rejection schemes

**Workflow example:**
1. First run: Computes transformation from fiducial markers → ICP refinement
2. Check results, adjust ICP parameters (e.g., change SD multiplier)
3. Second run with checkbox checked: Skips fiducial computation, uses previous matrix as ICP start
4. Compare results, iterate as needed

**When to uncheck:**
- When you've modified the fiducial markers (polygon ROI points)
- When starting a completely new registration
- When the previous transformation led to poor results

### Results Display

After each successful registration, the panel displays:

| Field | Description |
|-------|-------------|
| **Translation X/Y/Z** | Movement in physical units (same as image calibration) |
| **Rotation Rx/Ry/Rz** | Euler angles in degrees (ZYX convention: roll, pitch, yaw) |
| **ICP Steps** | Number of iterations until convergence |
| **Final Error** | Mean squared error at convergence |
| **Valid Points** | Number of point pairs used in final iteration |

### Logging

The panel writes detailed information to ImageJ's Log window (`Window > Log`):

```
--- Starting Registration ---
Previous transformation available: true
Checkbox enabled: true
Checkbox checked: true
>>> Using previous transformation as starting point for ICP
Previous matrix:
|  0.999998  0.000123 -0.000045  0.123456 |
| -0.000123  0.999999  0.000067 -0.567890 |
|  0.000045 -0.000067  0.999999  0.001234 |
|  0.000000  0.000000  0.000000  1.000000 |
Registration successful
RegistrationResult[
  Translation: X=0.1234, Y=-0.5678, Z=0.0012
  Rotation (deg): Rx=0.0038, Ry=0.0026, Rz=0.0070
  ICP Steps: 12
  Final Error: 0.000045
  Valid Points: 45678
]
Transformation matrix stored for next run
```

---

## Control Panel Files

### New Files (in `src/de/kunzelmann/match3d/`)

| File | Description |
|------|-------------|
| `Match3DControlPanel.java` | Persistent PlugInFrame-based UI panel |
| `RegistrationResult.java` | Container for registration results (matrix, angles, statistics) |
| `TransformationUtils.java` | Utility methods for matrix operations and Euler angle extraction |

### API Reference

#### TransformationUtils
```java
// Extract Euler angles (roll, pitch, yaw in degrees) from 3x3 rotation matrix
double[] angles = TransformationUtils.extractEulerAnglesZYX(rotMatrix3x3);

// Extract from 4x4 transformation matrix
double[] angles = TransformationUtils.extractEulerAngles(matrix4x4);

// Extract translation vector {tx, ty, tz}
double[] trans = TransformationUtils.extractTranslation(matrix4x4);

// Extract 3x3 rotation from 4x4 matrix
double[][] rot = TransformationUtils.extractRotation(matrix4x4);

// Deep copy a matrix
double[][] copy = TransformationUtils.copyMatrix(matrix);

// Format matrix as string
String str = TransformationUtils.matrixToString(matrix4x4);
```

#### RegistrationResult
```java
// Create successful result
RegistrationResult result = RegistrationResult.success(matrix, steps, error, validPoints);

// Create failed result
RegistrationResult result = RegistrationResult.failure("Error message");

// Check and use result
if (result.isSuccess()) {
    double[][] matrix = result.getTransformationMatrix();
    double[] translation = result.getTranslation();      // {tx, ty, tz}
    double[] angles = result.getEulerAngles();           // {roll, pitch, yaw} in degrees
    int steps = result.getIcpSteps();
    double error = result.getFinalError();
    int points = result.getValidPoints();
}
```

#### Match3d_withFiducialMarkersAndICPv2_1
```java
// New method for programmatic registration
RegistrationResult result = plugin.performRegistration(
    sourceImage,        // ImagePlus
    targetImage,        // ImagePlus
    params,             // ParameterICP
    interpolMethod,     // 0=nearest, 1=bilinear, 2=bicubic, 3=Bob Dougherty
    useMask,            // boolean
    saveMatrix,         // boolean
    initialTransform    // double[][] or null for fresh computation
);
```

---

## ICP Algorithms

The plugin supports two ICP (Iterative Closest Point) algorithms for registration refinement:

### Algorithm Selection

| Algorithm | Best For | Convergence | Computation |
|-----------|----------|-------------|-------------|
| **Point-to-Point** | General use, rough surfaces | Slower (more iterations) | Faster per iteration |
| **Point-to-Plane (Neugebauer)** | Smooth surfaces, dental data | Faster (fewer iterations) | Slower per iteration |

### Point-to-Point ICP (Default)

The classic ICP algorithm minimizing Euclidean distances between corresponding points.

**Error metric:** `E = Σ ||p'_i - q_i||²`

**Characteristics:**
- Simple and robust
- Works well for any surface type
- May "slide" along smooth surfaces
- Typically requires 20-50 iterations

### Point-to-Plane ICP (Neugebauer)

Advanced algorithm using point-to-tangent-plane distances. Based on:
- Neugebauer (1997): "Geometrical cloning of 3D objects via simultaneous registration"
- Chen & Medioni (1992): Original point-to-plane concept

**Error metric:** `E = Σ (n_i · (p'_i - q_i))²`

Where `n_i` is the surface normal at model point `q_i`.

**Characteristics:**
- Faster convergence (typically 5-15 iterations)
- Better for smooth surfaces (dental restorations)
- Requires surface normals (computed from heightmap gradient)
- More stable for near-parallel surfaces

### Surface Normal Computation

For 2.5D heightmaps, normals are computed using central differences:

```
dz/dx = (z[row, col+1] - z[row, col-1]) / (2 * pixelSizeX)
dz/dy = (z[row+1, col] - z[row-1, col]) / (2 * pixelSizeY)

n = normalize(-dz/dx, -dz/dy, 1)
```

### Damping and Convergence

The Point-to-Plane algorithm includes safeguards against divergence:

**Rotation damping:** If angle change > 10° per iteration → apply 0.1× damping

**Translation damping:** If translation change > 10% of image diagonal → apply 0.1× damping

**Early stopping:** If RMS increases by > 50% → stop to prevent divergence

**Convergence criteria:**
- RMS error below threshold (1e-6)
- Relative RMS change below threshold
- Parameter updates below 0.001° / 0.001 units

### When to Use Which Algorithm

**Use Point-to-Point when:**
- Surfaces have significant roughness or texture
- Initial alignment is poor
- You want robust, predictable behavior

**Use Point-to-Plane when:**
- Surfaces are smooth (dental restorations, polished surfaces)
- Initial alignment from fiducials is good
- You want faster convergence
- Working with 2.5D heightmaps

### Troubleshooting Point-to-Plane

**Problem:** Algorithm diverges (RMS increases)
- Check that images have correct pixel size calibration
- Ensure fiducial markers provide reasonable initial alignment
- Try Point-to-Point first, then refine with Point-to-Plane

**Problem:** "Matrix not positive definite" warning
- Too few valid point pairs
- Increase `Min valid points` or check mask settings

**Problem:** Slow convergence
- May indicate surfaces are not well-suited for Point-to-Plane
- Switch to Point-to-Point algorithm

### Implementation Files

| File | Description |
|------|-------------|
| `ICPAlgorithm2014.java` | Point-to-Point ICP implementation |
| `ICPPointToPlane.java` | Point-to-Plane (Neugebauer) implementation |
| `ICPAlgorithmType.java` | Enum for algorithm selection |

---

## Architecture: Memory-Based Mask (v2)

### Key Change from v1
- **v1**: Mask stored as slice 2 in ImageStack (caused display scaling issues)
- **v2**: Mask stored in memory via ImagePlus properties (no display issues)

### Storage Structure
```java
// Mask stored as byte array in ImagePlus properties
byte[] mask = new byte[width * height];  // 0=unselected, 1=selected
imp.setProperty("ROI_MASK_DATA", mask);
imp.setProperty("ROI_MASK_WIDTH", width);
```

### Benefits
1. **No display scaling conflict** - Z-data and greyanimate can have different value ranges
2. **Image stays unchanged** - No extra slices added
3. **Transparent overlay** - Uses ImageJ's Overlay system with 30% opacity
4. **Works with any stack** - Single images, Z+greyanimate stacks, etc.

### Visualization
Uses ImageJ's `Overlay` class for semi-transparent display:
- **Show Overlay**: Unselected regions tinted with 30% red
- **Show Outline**: Just the boundary of selected region
- **Hide Overlay**: Remove visualization
- **Toggle Overlay**: Quick on/off

---

## Files

### Control Panel and ICP Files (in `src/de/kunzelmann/match3d/`)

| File | Description |
|------|-------------|
| `Match3DControlPanel.java` | Persistent PlugInFrame UI for registration |
| `RegistrationResult.java` | Container for transformation results and statistics |
| `TransformationUtils.java` | Matrix operations and Euler angle extraction |
| `ICPAlgorithm2014.java` | Point-to-Point ICP implementation |
| `ICPPointToPlane.java` | Point-to-Plane (Neugebauer) ICP implementation |
| `ICPAlgorithmType.java` | Enum for algorithm selection |
| `ParameterICP.java` | ICP parameter configuration |
| `Match3d_withFiducialMarkersAndICPv2_1.java` | Main plugin with `performRegistration()` method |

### ROI Mask Files (in `src/de/kunzelmann/match3d/roi/`)

| File | Description |
|------|-------------|
| `MaskStore.java` | Memory-based mask storage using ImagePlus properties |
| `MaskOverlay.java` | Transparent overlay visualization |
| `MaskOperations.java` | Geometry operations (select, unselect, apply ROI) |
| `ZClipping.java` | Z-value based clipping (range, gradient, NaN) |
| `MaskDialogs.java` | Dialog helpers for user input |
| `RoiMask_Plugin.java` | Plugin entry point for menu commands |

### Deleted Files
- `MaskStack.java` - Replaced by MaskStore
- `MaskRenderer.java` - Replaced by MaskOverlay

### Configuration Files

| File | Changes |
|------|---------|
| `plugins.config` | Menu entries for Match3D and ROI Mask commands |

---

## Usage Workflow

1. **Open** a 32-bit float height map in ImageJ (single image or stack)
2. **Initialize mask:** Plugins > KHKs Match3D > ROI Mask > Initialize Mask
3. **Define region** using any combination of:
   - Draw ROI with ImageJ tools, then "Apply ROI (select)" or "Apply ROI (unselect)"
   - Use "Ellipse...", "Horizontal Strip...", "Vertical Strip..."
   - Use "Clip to Z Range..." to exclude outliers
   - Use "Clip to Gradient..." to exclude steep areas
   - Use "Clip NaN Pixels" to exclude invalid data
4. **Visualize:** "Show Overlay (30% red)" to see unselected areas with transparent red tint
5. **Run Match3D:** The registration will automatically use the mask if present

---

## Greyanimate Compatibility

The new architecture supports greyanimate images:

1. **Z-data only (1 slice)**: Mask stored in memory, works normally
2. **Z-data + Greyanimate (2 slices or separate images)**:
   - Each image can have its own independent mask
   - Or use the same mask on both
   - No display scaling conflicts

To work with greyanimate:
1. Open Z-data image
2. Initialize mask on Z-data
3. Open greyanimate image separately (or as linked stack)
4. Draw ROI on greyanimate (better detail visibility)
5. The ROI coordinates work on both images (same x,y)
6. Apply ROI to Z-data's mask
7. Run Match3D on Z-data with mask

---

## Testing Checklist

### Control Panel
- [ ] Control Panel opens when running Match3D Fiducials+ICP
- [ ] Panel stays open after registration completes
- [ ] Image dropdowns show all open 32-bit images
- [ ] Refresh Images button updates dropdown list
- [ ] Refresh Images preserves previous selection if still valid
- [ ] Run Registration executes and displays results
- [ ] Results show Translation X/Y/Z values
- [ ] Results show Rotation Rx/Ry/Rz values (degrees)
- [ ] Results show ICP Steps count
- [ ] Results show Final Error value
- [ ] Status label changes from "(none yet)" to "(ready)" after first run
- [ ] "Restart with previous transformation" checkbox becomes enabled after first run
- [ ] Second run with checkbox checked uses previous transformation (check Log window)
- [ ] Second run with checkbox unchecked computes fresh from fiducials
- [ ] Log window shows detailed debug information
- [ ] Close button closes the panel

### ROI Mask System
- [ ] Initialize mask on single-slice image
- [ ] Initialize mask on existing stack
- [ ] Select/Unselect All works
- [ ] Invert Mask works
- [ ] Apply ROI with drawn rectangle/ellipse/polygon
- [ ] Ellipse dialog creates correct selection
- [ ] Horizontal/Vertical strip dialogs work
- [ ] Clip to Z Range removes outliers
- [ ] Clip to Gradient removes steep areas
- [ ] Clip NaN removes invalid pixels
- [ ] Show Overlay displays transparent red on unselected
- [ ] Show Outline displays boundary only
- [ ] Toggle Overlay works
- [ ] Mask Info shows correct statistics

### Integration
- [ ] Control Panel shows "Use ROI mask" checkbox
- [ ] Checkbox enabled when mask present on images
- [ ] Checkbox disabled when no mask present
- [ ] Match3D registration uses mask to filter points when checked
- [ ] Match3D works normally when no mask present
- [ ] Remove Mask clears the mask

---

## API Reference

### MaskStore (memory-based storage)
```java
MaskStore.create(imp)              // Create mask (all selected)
MaskStore.hasMask(imp)             // Check if mask exists
MaskStore.getMask(imp)             // Get byte array (0=unselected, 1=selected)
MaskStore.isSelected(imp, x, y)    // Check if pixel selected
MaskStore.setSelected(imp, x, y, selected)
MaskStore.selectAll(imp)
MaskStore.unselectAll(imp)
MaskStore.invert(imp)
MaskStore.getSelectedCount(imp)
MaskStore.remove(imp)              // Delete mask
```

### MaskOverlay (visualization)
```java
MaskOverlay.show(imp)              // Show 30% red overlay
MaskOverlay.show(imp, color, opacity)
MaskOverlay.showOutline(imp, color, lineWidth)
MaskOverlay.hide(imp)
MaskOverlay.toggle(imp)
```

### MaskOperations (geometry)
```java
MaskOperations.selectAll(imp)
MaskOperations.unselectAll(imp)
MaskOperations.invert(imp)
MaskOperations.applyRoi(imp, roi, select)
MaskOperations.applyCurrentRoi(imp, select)
MaskOperations.applyEllipse(imp, cx, cy, rx, ry, select)
MaskOperations.applyHorizontalStrip(imp, rowMin, rowMax, select)
MaskOperations.applyVerticalStrip(imp, colMin, colMax, select)
```

### ZClipping (Z-value based)
```java
ZClipping.clipToZRange(imp, zMin, zMax)
ZClipping.clipToGradient(imp, maxAngleDegrees, pixelSize)
ZClipping.clipNaN(imp)
ZClipping.getSelectedZRange(imp)
```

---

## Change Log

```
2026-05-25: v4 - Added Point-to-Plane ICP Algorithm (Neugebauer)
  - Created ICPPointToPlane.java implementing Neugebauer's algorithm
  - Created ICPAlgorithmType.java enum for algorithm selection
  - Algorithm dropdown in Control Panel: Point-to-Point or Point-to-Plane
  - Surface normals computed via central differences on heightmap
  - 6x6 normal equations solved via Cholesky decomposition
  - Bug fixes:
    * Fixed Euler angle update order (was alpha/beta/gamma, now gamma/beta/alpha)
    * Fixed unit-dependent damping threshold (now 10% of image diagonal)
    * Added early stopping when RMS increases (divergence detection)
  - Improved debug output with RMS change tracking

2026-05-25: v3 - Added Persistent Control Panel
  - Created Match3DControlPanel.java (PlugInFrame-based persistent UI)
  - Created RegistrationResult.java (container for results and statistics)
  - Created TransformationUtils.java (matrix utilities, Euler angle extraction)
  - Added performRegistration() method for programmatic access
  - Added "Restart with previous transformation" feature for iterative refinement
  - Results display shows translation, rotation, ICP steps, error, valid points
  - Refresh Images button to sync with ImageJ window list
  - Detailed logging to ImageJ Log window
  - Marked showDialog() as @Deprecated

2025-05-25: v2 - Refactored to memory-based mask storage
  - Created MaskStore.java for memory-based storage
  - Created MaskOverlay.java for transparent overlay visualization
  - Deleted MaskStack.java and MaskRenderer.java
  - Updated all operations to use MaskStore
  - Fixed display scaling issues with greyanimate
  - Added overlay toggle and outline-only options

2025-05-25: v1 - Initial implementation (slice-based)
  - Step 1-6 completed
  - Had display scaling issues with greyanimate
```
