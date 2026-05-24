# ImageJ Plugins - Work Status and Continuation Prompt

## Current Status (2025-05-24)

### Active Task: Code Formatting and Translation (INCOMPLETE)

**Status:** Partially complete - agents were stopped mid-process

#### Task Description

Translate all German comments to English, reformulate personal/informal comments professionally (keeping technical content), and format Java code consistently:
- 4-space indentation
- Opening braces on same line as statement
- Proper spacing around operators
- Blank lines between methods
- Remove trailing whitespace

**Do NOT change logic or functionality - only comments and formatting.**

---

### Completion Status

| Plugin | Status | Notes |
|--------|--------|-------|
| KHKs_match3d_2 | ✅ COMPLETE | All files processed |
| KHKs_QLF | ✅ COMPLETE | 7 files processed |
| KHKs_StackReducing | ✅ COMPLETE | 3 files processed |
| KHKs_StackSRG | ✅ COMPLETE | 3 files processed |
| KHKs_microCT | ⚠️ PARTIAL | 14 of 22 files done |
| KHKs_Utilities | ⚠️ PARTIAL | 22 of 24 files done |
| KHKs_QuantiGap | ⚠️ PARTIAL | 14 of 15 files done |

---

### Files Still Requiring Processing

#### KHKs_microCT (8 files remaining)
```
src/de/kunzelmann/microct/ShimadzuReader_4.java
src/de/kunzelmann/microct/microCT_goes_Microradiography_3.java
src/de/kunzelmann/microct/Import_Clip_ISQ6.java
src/de/kunzelmann/microct/Crop_ISQ.java
src/de/kunzelmann/microct/KHKs_Werth_rek_FileReader.java
src/de/kunzelmann/microct/KHKs_Scanco_ISQ_FileReader.java
src/de/kunzelmann/microct/KHKs_Shimadzu_uCT_FileReader.java
src/de/kunzelmann/microct/KHKs_Crop_ISQ.java
```

#### KHKs_Utilities (2 files remaining)
```
src/de/kunzelmann/utilities/Measure_Stacks.java
src/de/kunzelmann/utilities/Measure_StacksOrg.java
```

#### KHKs_QuantiGap (1 file remaining)
```
src/de/kunzelmann/quantigap/ResultsAndText_gj.java
```

---

### Continuation Prompt for Formatting Task

To continue this task, use this prompt:

```
Continue the code formatting and translation task for the remaining Java files.

For each file:
1. Translate ALL German comments to English
2. Reformulate personal/informal comments professionally while keeping technical content
3. Format code consistently:
   - 4-space indentation
   - Opening braces on same line as statement
   - Proper spacing around operators
   - Blank lines between methods
   - Remove trailing whitespace

Do NOT change logic or functionality.

Remaining files:

KHKs_microCT (8 files):
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/ShimadzuReader_4.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/microCT_goes_Microradiography_3.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/Import_Clip_ISQ6.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/Crop_ISQ.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/KHKs_Werth_rek_FileReader.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/KHKs_Scanco_ISQ_FileReader.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/KHKs_Shimadzu_uCT_FileReader.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_microCT/src/de/kunzelmann/microct/KHKs_Crop_ISQ.java

KHKs_Utilities (2 files):
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_Utilities/src/de/kunzelmann/utilities/Measure_Stacks.java
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_Utilities/src/de/kunzelmann/utilities/Measure_StacksOrg.java

KHKs_QuantiGap (1 file):
- /home/kkunzelm/claude-code/imagej-plugins/KHKs_QuantiGap/src/de/kunzelmann/quantigap/ResultsAndText_gj.java

After processing, run `ant build` in each plugin directory to verify compilation.
```

---

## Previously Completed Tasks

### Code Refactoring (DONE)

All 6 plugins refactored with proper package structure (de.kunzelmann.<plugin>):

| Plugin | Package | Build Status |
|--------|---------|--------------|
| KHKs_StackSRG | de.kunzelmann.stacksrg | SUCCESS |
| KHKs_QLF | de.kunzelmann.qlf | SUCCESS |
| KHKs_StackReducing | de.kunzelmann.stackreducing | SUCCESS |
| KHKs_Utilities | de.kunzelmann.utilities | SUCCESS |
| KHKs_QuantiGap | de.kunzelmann.quantigap | SUCCESS |
| KHKs_microCT | de.kunzelmann.microct | SUCCESS |

### README.md Files (DONE)

All 6 plugins have README.md documentation.

---

## Session Notes (2025-05-24)

### Completed Today

1. **GreyAnimate_ enhanced** with ROI synchronization for Match3D workflow
   - Creates separate Greycast window alongside original
   - ROIs synchronized via WindowListener when switching windows
   - z=0/NaN areas marked as NaN in Greycast
   - cos(theta) < 0.01 set to black for contrast

2. **GreyAnimate_Neugebauer updated** to match GreyAnimate_ features
   - Same ROI sync, NaN handling, value thresholding

3. **README.md updated** with GreyAnimate workflow documentation

4. **Code formatting/translation** started for all 7 plugins
   - 4 plugins fully processed
   - 3 plugins partially processed (stopped mid-task)

### Build Verification Needed

After completing the formatting task:
```bash
cd KHKs_microCT && ant build
cd ../KHKs_Utilities && ant build
cd ../KHKs_QuantiGap && ant build
```

---

## Files Reference

### Key Configuration Files
- Each plugin has: `build.xml`, `ivy.xml`, `src/plugins.config`

### External Dependencies
- `external/ij-plugins_toolkit-1.5.2.jar` (for KHKs_StackSRG)
- `lib/ij-1.54f.jar` (ImageJ core)

### Session Notes
- `CLAUDE_NOTES.md` - Development history and context
