# ROI Mask System Implementation Progress

## How to Continue After Session Timeout
When starting a new session, say:
```
Read /home/kkunzelm/claude-code/imagej-plugins/KHKs_match3d_2/ROI_MASK_IMPLEMENTATION.md
and continue with the next uncompleted step.
```

---

## Implementation Steps

### Step 1: RoiMask Core Class
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/RoiMask.java`
**Description:** Create the core boolean mask data structure with:
- Constructor(rows, cols)
- isSelected(row, col), setSelected(row, col, value)
- selectAll(), unselectAll(), invert()
- isEmpty(), getSelectedCount()
- Null mask optimization (null = all selected)

---

### Step 2: Geometric Selection - Polygon & Ellipse
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/RoiMaskOperations.java`
**Description:** Static utility methods:
- applyPolygon(mask, xPoints, yPoints, nPoints, select)
- applyEllipse(mask, centerX, centerY, radiusX, radiusY, select)
- applyImageJRoi(mask, Roi roi, select) - leverage ImageJ's contains()
- Bounding box optimization for all operations

---

### Step 3: Geometric Selection - Strips
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/RoiMaskOperations.java` (add to existing)
**Description:** Add strip selection methods:
- applyHorizontalStrip(mask, rowMin, rowMax, select)
- applyVerticalStrip(mask, colMin, colMax, select)
- Auto-swap if min > max

---

### Step 4: Z-Value Clipping
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/ZClipping.java`
**Description:** Z-based mask operations:
- clipToZRange(mask, FloatProcessor, zMin, zMax)
- clipToGradient(mask, FloatProcessor, maxAngleDegrees, pixelSize)
- Proper NaN handling

---

### Step 5: RGB Renderer
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/RoiMaskRenderer.java`
**Description:** Visualization:
- DisplayMode enum: SHOW_ALL, ROI_ONLY
- createRGBImage(FloatProcessor, mask, mode, minZ, maxZ)
- Red tint formula for unselected pixels
- Black for NaN pixels

---

### Step 6: Polygon I/O
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/PolygonIO.java`
**Description:** File persistence:
- savePolygon(path, xPoints, yPoints)
- loadPolygon(path) returns float[][]
- Simple text format: one "x y" per line

---

### Step 7: Interactive Polygon Tool
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/InteractivePolygonTool.java`
**Description:** Mouse-based polygon drawing:
- MouseListener/MouseMotionListener/KeyListener
- Left-click adds vertex, right-click/double-click closes
- Backspace removes last vertex, Escape cancels
- Rubber-band line visualization via Overlay
- Callback interface for completion

---

### Step 8: UI Dialogs
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/RoiMaskDialogs.java`
**Description:** GenericDialog wrappers:
- showEllipseDialog() - returns center/radii
- showStripDialog() - returns min/max
- showZRangeDialog() - returns zMin/zMax
- showGradientDialog() - returns angle/pixelSize

---

### Step 9: Main UI Controller
**Status:** NOT STARTED
**File:** `src/de/kunzelmann/match3d/roi/RoiMaskController.java`
**Description:** Central controller that:
- Holds current RoiMask instance
- Connects UI actions to mask operations
- Manages display mode toggle
- Triggers re-rendering on changes

---

### Step 10: Match3D Integration
**Status:** NOT STARTED
**Files:** Modify existing `Match3d_withFiducialMarkersAndICPv2_1.java`
**Description:**
- Add RoiMask field
- Modify getCorrespondingPointListFromImageDataAsArray() to filter by mask
- Add mask configuration to dialog
- Use RoiMaskRenderer for output visualization

---

### Step 11: Menu Integration & Plugin Entry
**Status:** NOT STARTED
**Files:**
- `src/de/kunzelmann/match3d/roi/RoiMask_Plugin.java` (new PlugIn)
- `plugins.config` (menu entries)
**Description:**
- Create standalone plugin for ROI mask editing
- Add menu entries under Plugins > Match3D > ROI Mask
- Can be used independently or with Match3D

---

### Step 12: Testing & Documentation
**Status:** NOT STARTED
**Description:**
- Test each operation with sample images
- Test edge cases (empty mask, all selected, NaN regions)
- Add usage documentation to README

---

## Design Notes

### Coordinate Convention
- Use (row, col) internally in RoiMask (row-major layout)
- Convert to ImageJ (x=col, y=row) at API boundaries
- Index formula: `index = row * cols + col`

### Null Mask Optimization
- `mask == null` means "all pixels selected"
- First call to setSelected(false) allocates array
- Saves memory for common "select all" case

### Memory Estimate
- 4000x4000 image: 16M booleans = 16MB
- Alternative: BitSet = 2MB (implement if needed)

---

## Completed Steps Log
(Add entries here as steps are completed)

```
Example:
2025-05-25: Step 1 completed - RoiMask.java created and tested
2025-05-26: Step 2 completed - Polygon/Ellipse operations working
```

---
