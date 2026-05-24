# KHKs jQuantiGap - Quantitative Margin Analysis

An ImageJ plugin for performing Quantitative Margin Analysis (QMA) of dental restorations using SEM, light microscopy, or CLSM images.

## Description

jQuantiGap facilitates the evaluation of restoration margins according to the method described by Roulet et al. (1989). It allows users to classify margin segments interactively, measuring the length of different margin qualities (perfect margin, gap, overhang, etc.).

The name "jQuantiGap" derives from the original C program "QuantiGap" by Stefan Kuppers, with "j" indicating the Java implementation.

## Features

- Interactive margin classification with keyboard shortcuts
- Support for up to 9 different margin criteria
- Color-coded visualization of classified segments
- Results output compatible with spreadsheet applications
- Works with stitched images from any imaging source (SEM, light microscope, CLSM)

## Installation

1. Extract `KHKs_QuantiGap.jar` from the distribution archive
2. Copy to ImageJ/Fiji plugins directory
3. Restart ImageJ/Fiji

## Usage

### Image Acquisition Requirements

- Magnification should allow identification of 1 µm structures
- Minimum 3 pixels per micrometer (e.g., 10 µm bar = 30 pixels)
- Use lossless compression (PNG or TIFF)
- Keep magnification constant throughout evaluation

### Image Stitching

Before evaluation, stitch overlapping images using:
- ImageJ Stitching 2D/3D plugin
- [MosaicJ plugin](http://bigwww.epfl.ch/thevenaz/mosaicj/)

### Evaluation Workflow

1. Open the stitched margin image
2. Run `Plugins > KHKs jQuantiGap`
3. Enter project descriptors:
   - Group number (integer)
   - Sample number (integer)
   - Description1 (text)
   - Description2 (text)
4. Classify margin segments using keyboard shortcuts
5. Press `q` to finish and view results
6. Copy results to clipboard for spreadsheet import

### Keyboard Shortcuts

The following keys are used to classify margin segments:

**Enamel Criteria (red shades):**
- `f` - Perfect margin (enamel) - most common, index finger position
- Other keys for gap, overhang, etc.

**Dentin Criteria (blue/green shades):**
- `t` - Perfect margin (dentin) - easily accessible with index finger

**Control Keys:**
- `q` - Finish evaluation and show results
- `ESC` - Discard current measurement

> **Warning:** Avoid pressing `w` - this closes ImageJ without saving!

### Results Output

After pressing `q`:
1. Results table appears with all measurements
2. Click "Copy to Clipboard" to copy data
3. Paste into spreadsheet (Excel, OpenOffice Calc, etc.)
4. Use "Copy Header to Clipboard" for column labels

Results are expressed as:
- Absolute lengths (pixels, or metric if calibrated)
- Percentages (each criterion as % of total margin length)

## Margin Criteria

Nine criteria are available (currently hard-coded):
1. Perfect margin
2. Marginal gap
3. Overhang of restorative material
4. Underfilling
5. Artifact (pores, impression defects)
6. And more...

The criteria are color-coded during evaluation:
- Yellow: User-selected segments
- Red: Auto-interpolated segments

## Technical Notes

- Results in pixels by default; calibrate image for metric units
- Quantitative margin analysis is relative (total margin = 100%)
- The plugin interpolates between user-defined key slices

## References

- ImageJ: http://rsb.info.nih.gov/nih-imageJ (Wayne Rasband, NIH)
- Fiji: http://fiji.sc
- Preibisch, S., Saalfeld, S., Tomancak, P.: "Globally optimal stitching of tiled 3D microscopic image acquisitions", Bioinformatics 25(11):1463-1465, 2009
- Roulet, J.F., Reich, T., Blunck, U., Noack, M.: "Quantitative margin analysis in the scanning electron microscope", Scanning Microscopy 3:147-159, 1989
- Amin Parsa, M.: Dissertation, Ludwig-Maximilians-Universitat Munchen, 2000

## History

- 2010-06-21: First version
- 2011-11-10: Added MosaicJ plugin reference

## Author

Karl-Heinz Kunzelmann
LMU Munich, Department of Operative Dentistry

## License

GPL License

## Citation

When using this plugin, please cite:
> jQuantiGap developed by Karl-Heinz Kunzelmann, Dept. Operative Dentistry, LMU Munich, Germany.
