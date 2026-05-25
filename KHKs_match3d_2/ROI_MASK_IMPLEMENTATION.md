# ROI Mask System Implementation Progress

## How to Continue After Session Timeout
When starting a new session, say:
```
Read /home/kkunzelm/claude-code/imagej-plugins/KHKs_match3d_2/ROI_MASK_IMPLEMENTATION.md
and continue with the next uncompleted step.
```

---

## Architecture: Stack-Based Mask

Instead of a custom boolean array, we use an ImageJ stack:

```
ImageStack (2 slices):
├── Slice 1: Z-data (32-bit float, original height map)
└── Slice 2: Mask (8-bit, 0=excluded, 255=selected)
```

**Why 8-bit mask with 0/255:**
- 0 and 255 are standard ImageJ binary values
- Works with `ip.fill(roi)` which uses current foreground value
- Compatible with ImageJ's Process > Binary operations
- `ip.invert()` swaps 0↔255 correctly

**Key ImageJ Methods We Leverage:**
- `ip.fill(Roi roi)` - fill ROI with current value
- `ip.setValue(255)` / `ip.setValue(0)` - set fill value
- `ip.invert()` - invert selection
- `ip.set(x, y, value)` - set single pixel
- `ip.get(x, y)` - read single pixel
- `ImagePlus.setSlice(n)` - switch active slice

---

## Implementation Steps

### Step 1: MaskStack Utility Class
**Status:** COMPLETED
**File:** `src/de/kunzelmann/match3d/roi/MaskStack.java`
**Description:** Utility to create/manage mask stacks:
```java
public class MaskStack {
    // Create new stack with mask slice (all selected)
    public static ImagePlus createMaskStack(ImagePlus zDataImage)

    // Add mask slice to existing image (if not already a stack)
    public static void ensureMaskSlice(ImagePlus imp)

    // Get Z-data processor (slice 1)
    public static FloatProcessor getZProcessor(ImagePlus imp)

    // Get mask processor (slice 2)
    public static ByteProcessor getMaskProcessor(ImagePlus imp)

    // Check if pixel is selected
    public static boolean isSelected(ImagePlus imp, int x, int y)

    // Count selected pixels
    public static int getSelectedCount(ImagePlus imp)
}
```

---

### Step 2: Mask Operations (Geometric)
**Status:** COMPLETED
**File:** `src/de/kunzelmann/match3d/roi/MaskOperations.java`
**Description:** Geometric selection using ImageJ's built-in ROI filling:
```java
public class MaskOperations {
    // Select/unselect all
    public static void selectAll(ImagePlus imp)
    public static void unselectAll(ImagePlus imp)
    public static void invert(ImagePlus imp)

    // Geometric operations (select=true fills with 255, false fills with 0)
    public static void applyPolygon(ImagePlus imp, float[] xPts, float[] yPts, boolean select)
    public static void applyEllipse(ImagePlus imp, float cx, float cy, float rx, float ry, boolean select)
    public static void applyHorizontalStrip(ImagePlus imp, int rowMin, int rowMax, boolean select)
    public static void applyVerticalStrip(ImagePlus imp, int colMin, int colMax, boolean select)

    // Apply any ImageJ ROI
    public static void applyRoi(ImagePlus imp, Roi roi, boolean select)
}
```
**Implementation:** Use `getMaskProcessor()`, then `ip.setValue(select ? 255 : 0)`, then `ip.fill(roi)`

---

### Step 3: Z-Value Clipping
**Status:** COMPLETED
**File:** `src/de/kunzelmann/match3d/roi/ZClipping.java`
**Description:** Modify mask based on Z-values:
```java
public class ZClipping {
    // Unselect pixels outside Z range
    public static void clipToZRange(ImagePlus imp, float zMin, float zMax)

    // Unselect pixels where gradient exceeds threshold
    public static void clipToGradient(ImagePlus imp, float maxAngleDegrees, float pixelSize)
}
```
**Implementation:**
- Get both processors (Z and mask)
- Loop through pixels, check Z-value condition
- Set mask pixel to 0 if condition fails
- Skip NaN pixels in Z-data

---

### Step 4: Visualization Renderer
**Status:** COMPLETED
**File:** `src/de/kunzelmann/match3d/roi/MaskRenderer.java`
**Description:** Create RGB visualization showing mask state:
```java
public class MaskRenderer {
    public enum DisplayMode { SHOW_ALL, ROI_ONLY }

    // Create RGB image with mask visualization
    public static ColorProcessor render(ImagePlus imp, DisplayMode mode,
                                         float minZ, float maxZ)

    // Update display (creates temp RGB, shows it)
    public static void updateDisplay(ImagePlus imp, DisplayMode mode)
}
```
**SHOW_ALL mode:**
- Selected pixels: normal colormap
- Unselected pixels: red tint (R*0.7+77, G*0.7, B*0.7)
- NaN pixels: black

**ROI_ONLY mode:**
- Selected pixels: normal colormap
- Unselected/NaN pixels: black

---

### Step 5: UI and Menu Integration
**Status:** COMPLETED
**Files:**
- `src/de/kunzelmann/match3d/roi/MaskDialogs.java` (dialog helpers)
- `src/de/kunzelmann/match3d/roi/RoiMask_Plugin.java` (main plugin)
**Description:** User interface:
```java
public class MaskDialogs {
    public static float[] showEllipseDialog()      // returns {cx, cy, rx, ry}
    public static int[] showHStripDialog()         // returns {rowMin, rowMax}
    public static int[] showVStripDialog()         // returns {colMin, colMax}
    public static float[] showZRangeDialog(float currentMin, float currentMax)
    public static float showGradientDialog()       // returns maxAngle
}

public class RoiMask_Plugin implements PlugIn {
    // Main entry point, shows control panel or processes commands
    public void run(String arg)
}
```
**Menu entries** (in plugins.config):
```
Plugins>Match3D>ROI Mask, "Select All", RoiMask_Plugin("selectAll")
Plugins>Match3D>ROI Mask, "Unselect All", RoiMask_Plugin("unselectAll")
Plugins>Match3D>ROI Mask, "Invert", RoiMask_Plugin("invert")
Plugins>Match3D>ROI Mask, "Select Polygon", RoiMask_Plugin("selectPolygon")
... etc
```

---

### Step 6: Match3D Integration
**Status:** COMPLETED
**File:** `src/de/kunzelmann/match3d/Match3d_withFiducialMarkersAndICPv2_1.java`
**Description:** Use mask in registration:
```java
// In getCorrespondingPointListFromImageDataAsArray():
// Check for mask and filter points:
boolean useMask = useMaskFlag && MaskStack.hasMaskSlice(imp);
ByteProcessor maskProcessor = useMask ? MaskStack.getMaskProcessor(imp) : null;

// In loop:
if (z == 0.0f || Float.isNaN(z)) continue;
if (useMask && maskProcessor.get(j, i) == 0) continue;
```
Implemented:
- Added `useMaskFlag` class variable (default: true)
- Added checkbox in dialog: "Use ROI mask (if available)"
- Dialog shows mask detection info and selected pixel counts
- `getCorrespondingPointListFromImageDataAsArray()` filters points by mask when enabled

---

## Optional Enhancements (Later)

### Enhancement A: Polygon File I/O
- Save polygon vertices to text file
- Load polygon from file
- Simple format: "x y" per line

### Enhancement B: Interactive Polygon Drawing
- Custom tool for drawing polygon on mask
- Or use ImageJ's polygon tool + "Apply to Mask" button

### Enhancement C: Commit Selection
- Set Z-values to NaN for unselected pixels
- Remove mask slice after commit
- Destructive operation with warning

---

## Design Notes

### Coordinate Convention
- ImageJ uses (x, y) where x=column, y=row
- Pixel access: `ip.get(x, y)` = `ip.get(col, row)`
- Consistent with ImageJ throughout

### NaN Handling
- Z-data uses NaN for invalid/missing data
- Mask uses 0/255 (not NaN)
- NaN pixels in Z-data should be rendered as black regardless of mask

### Existing Stack Compatibility
- GreyAnimate_ creates 2-slice stacks (Z + Greycast)
- This system would create 2-slice stacks (Z + Mask)
- Could potentially support 3-slice (Z + Greycast + Mask) if needed

---

## Completed Steps Log

```
2025-05-25: Step 1 completed - MaskStack.java created and tested (builds OK)
2025-05-25: Step 2 completed - MaskOperations.java with polygon, ellipse, strips, applyRoi
2025-05-25: Step 3 completed - ZClipping.java with clipToZRange, clipToGradient, clipNaN
2025-05-25: Step 4 completed - MaskRenderer.java with SHOW_ALL/ROI_ONLY modes, red tint
2025-05-25: Step 5 completed - MaskDialogs.java + RoiMask_Plugin.java
2025-05-25: Step 6 completed - Match3D integration with mask filtering in ICP point extraction
```

---
