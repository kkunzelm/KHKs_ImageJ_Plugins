# ROI Mask System Implementation Progress

## Current Status: COMPLETE

All 6 implementation steps are finished. The ROI mask system is ready for testing.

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
Plugins > KHKs Match3D > ROI Mask >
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
    Show All (red tint)
    Show ROI Only
    ─────────────
    Mask Info...
```

---

## Architecture: Stack-Based Mask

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

---

## Files Created/Modified

### New Files (in `src/de/kunzelmann/match3d/roi/`)

| File | Description |
|------|-------------|
| `MaskStack.java` | Core utility for 2-slice stack management |
| `MaskOperations.java` | Geometric selections (polygon, ellipse, strips) |
| `ZClipping.java` | Z-value based clipping (range, gradient, NaN) |
| `MaskRenderer.java` | RGB visualization with mask overlay |
| `MaskDialogs.java` | Dialog helpers for user input |
| `RoiMask_Plugin.java` | Main plugin entry point |

### Modified Files

| File | Changes |
|------|---------|
| `Match3d_withFiducialMarkersAndICPv2_1.java` | Added mask filtering in `getCorrespondingPointListFromImageDataAsArray()`, added "Use ROI mask" checkbox in dialog |
| `plugins.config` | Added ROI Mask submenu with all commands |

---

## Usage Workflow

1. **Open** a 32-bit float height map in ImageJ
2. **Initialize mask:** Plugins > KHKs Match3D > ROI Mask > Initialize Mask
3. **Define region** using any combination of:
   - Draw ROI with ImageJ tools, then "Apply ROI (select)" or "Apply ROI (unselect)"
   - Use "Ellipse...", "Horizontal Strip...", "Vertical Strip..."
   - Use "Clip to Z Range..." to exclude outliers
   - Use "Clip to Gradient..." to exclude steep areas
   - Use "Clip NaN Pixels" to exclude invalid data
4. **Visualize:** "Show All (red tint)" to see selected vs unselected
5. **Run Match3D:** The registration will automatically use the mask if present

---

## Known Issues Fixed

### Duplicate Command Warning (Fixed 2025-05-25)
ImageJ has built-in commands named "Create Mask" and "Select All". Renamed our menu entries:
- "Create Mask" → "Initialize Mask"
- "Select All" → "Select All Pixels"
- "Unselect All" → "Unselect All Pixels"
- "Invert Selection" → "Invert Mask"

---

## Optional Enhancements (Future Work)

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

### Enhancement D: GreyAnimate Compatibility
- Support 3-slice stacks (Z + Greycast + Mask)
- Currently only 2-slice stacks are supported

---

## Testing Checklist

- [ ] Initialize mask on single-slice image (converts to 2-slice stack)
- [ ] Initialize mask on existing stack (adds slice 2)
- [ ] Select/Unselect All works
- [ ] Invert Mask works
- [ ] Apply ROI with drawn rectangle/ellipse/polygon
- [ ] Ellipse dialog creates correct selection
- [ ] Horizontal/Vertical strip dialogs work
- [ ] Clip to Z Range removes outliers
- [ ] Clip to Gradient removes steep areas
- [ ] Clip NaN removes invalid pixels
- [ ] Show All displays red tint on unselected
- [ ] Show ROI Only displays black on unselected
- [ ] Mask Info shows correct statistics
- [ ] Match3D dialog shows mask info when present
- [ ] Match3D registration uses mask to filter points
- [ ] Match3D works normally when no mask present

---

## Implementation Details

### Step 1: MaskStack Utility Class
**File:** `src/de/kunzelmann/match3d/roi/MaskStack.java`
```java
public class MaskStack {
    public static final int Z_SLICE = 1;
    public static final int MASK_SLICE = 2;
    public static final int SELECTED = 255;
    public static final int UNSELECTED = 0;

    public static ImagePlus createMaskStack(ImagePlus zDataImage)
    public static void ensureMaskSlice(ImagePlus imp)
    public static boolean hasMaskSlice(ImagePlus imp)
    public static FloatProcessor getZProcessor(ImagePlus imp)
    public static ByteProcessor getMaskProcessor(ImagePlus imp)
    public static boolean isSelected(ImagePlus imp, int x, int y)
    public static int getSelectedCount(ImagePlus imp)
    public static int getTotalPixelCount(ImagePlus imp)
}
```

### Step 2: Mask Operations (Geometric)
**File:** `src/de/kunzelmann/match3d/roi/MaskOperations.java`
```java
public class MaskOperations {
    public static void selectAll(ImagePlus imp)
    public static void unselectAll(ImagePlus imp)
    public static void invert(ImagePlus imp)
    public static void applyPolygon(ImagePlus imp, float[] xPts, float[] yPts, boolean select)
    public static void applyEllipse(ImagePlus imp, float cx, float cy, float rx, float ry, boolean select)
    public static void applyHorizontalStrip(ImagePlus imp, int rowMin, int rowMax, boolean select)
    public static void applyVerticalStrip(ImagePlus imp, int colMin, int colMax, boolean select)
    public static void applyRoi(ImagePlus imp, Roi roi, boolean select)
}
```

### Step 3: Z-Value Clipping
**File:** `src/de/kunzelmann/match3d/roi/ZClipping.java`
```java
public class ZClipping {
    public static void clipToZRange(ImagePlus imp, float zMin, float zMax)
    public static void clipToGradient(ImagePlus imp, float maxAngleDegrees, float pixelSize)
    public static void clipNaN(ImagePlus imp)
    public static float[] getSelectedZRange(ImagePlus imp)
}
```

### Step 4: Visualization Renderer
**File:** `src/de/kunzelmann/match3d/roi/MaskRenderer.java`
```java
public class MaskRenderer {
    public enum DisplayMode { SHOW_ALL, ROI_ONLY }
    public static ColorProcessor render(ImagePlus imp, DisplayMode mode, float minZ, float maxZ)
    public static ColorProcessor render(ImagePlus imp, DisplayMode mode)
    public static ImagePlus showRendered(ImagePlus imp, DisplayMode mode)
}
```

### Step 5: UI and Menu Integration
**Files:** `MaskDialogs.java`, `RoiMask_Plugin.java`

### Step 6: Match3D Integration
**File:** `Match3d_withFiducialMarkersAndICPv2_1.java`
- Added `useMaskFlag` class variable
- Modified `showDialog()` to show mask info and checkbox
- Modified `getCorrespondingPointListFromImageDataAsArray()` to filter by mask

---

## Completed Steps Log

```
2025-05-25: Step 1 completed - MaskStack.java created and tested (builds OK)
2025-05-25: Step 2 completed - MaskOperations.java with polygon, ellipse, strips, applyRoi
2025-05-25: Step 3 completed - ZClipping.java with clipToZRange, clipToGradient, clipNaN
2025-05-25: Step 4 completed - MaskRenderer.java with SHOW_ALL/ROI_ONLY modes, red tint
2025-05-25: Step 5 completed - MaskDialogs.java + RoiMask_Plugin.java
2025-05-25: Step 6 completed - Match3D integration with mask filtering in ICP point extraction
2025-05-25: plugins.config updated with ROI Mask submenu
2025-05-25: Fixed duplicate command names (Create Mask, Select All) conflicting with ImageJ built-ins
```

---
