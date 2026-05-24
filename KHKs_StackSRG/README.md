# KHKs StackSRG - Seeded Region Growing for Image Stacks

An ImageJ plugin for seeded region growing (SRG) segmentation of image stacks using label masks.

## Description

This plugin provides a front-end for the Seeded Region Growing algorithm by Jarek Sacha (ij-plugins-toolkit). It processes image stacks slice-by-slice, using seed points extracted from a separate "label mask" stack.

The algorithm is based on: Adams, R. and Bischof, L., "Seeded Region Growing", IEEE Transactions on Pattern Analysis and Machine Intelligence, vol. 16, no. 6, June 1994.

## Features

- Process entire image stacks with seeded region growing
- Automatic seed point extraction from label masks
- Support for multiple tissue labels (up to 252 regions)
- Adjustable seed point reduction factor for performance tuning
- Command-line interface for batch processing

## Installation

1. Copy `KHKs_StackSRG_.jar` to the ImageJ/Fiji plugins directory
2. Copy `ij-plugins_toolkit-1.5.2.jar` to the plugins directory (required dependency)
3. Restart ImageJ/Fiji

## Usage

### Creating Label Masks

The label mask is an 8-bit stack where each pixel value represents a region label:
- `0` = Background (not used as seed)
- `1` = Background region (recommended for background seeds)
- `2`, `3`, etc. = Different tissue regions

To create a label mask:

1. Use conservative thresholding to identify distinct tissues
2. Divide thresholded images by 255, then multiply by the label number
3. Combine masks using Image Calculator with XOR operation

![Label mask preparation](docs/images/Howto-Seeded-Region-Growing-Segmentation_html_41dcacfe.png)

### Running the Plugin

1. Open both the grey value stack and the label mask stack in ImageJ
2. Run `Plugins > KHKs Stack SRG > SRG for Stacks with Mask`
3. Select the grey level stack and label mask stack
4. Choose the seed point reduction factor (default: 10)
5. Click OK to start segmentation

![SRG dialog](docs/images/Howto-Seeded-Region-Growing-Segmentation_html_3398a369.png)

### Command Line Usage

```bash
java -Xmx7G -cp KHKs_StackSRG.jar KHKsSRGMain greystack.tif labelstack.tif
```

Arguments:
- `-Xmx7G` - Allocate 7GB memory to JVM (adjust as needed)
- First argument: Path to grey value stack (TIFF format)
- Second argument: Path to label mask stack (TIFF format)

Output: Creates `<greystack>-SRG.tif` with segmentation results

## Example: Dental Tissue Segmentation

This plugin was developed for segmenting microCT data of teeth into:
- Background
- Dentin
- Enamel
- Pulp

![Original vs Segmented](docs/images/Howto-Seeded-Region-Growing-Segmentation_html_m48e458b8.png)
![Segmentation result](docs/images/Howto-Seeded-Region-Growing-Segmentation_html_4678482e.png)

### Tips

- Filter raw data with a median filter (3x3 or 5x5 kernel) before segmentation
- Use binary erosion to remove boundary artifacts from thresholded masks
- For 3D data, ensure sufficient RAM (processing can use several GB)
- Monitor memory usage during first experiments

## Technical Notes

- The seed point reduction factor controls how many seed points are used (higher = fewer points = faster)
- If a slice has fewer than 2 labels, it is filled with the background label (1)
- The plugin uses the minimum number of seed points across all labels to ensure balanced seeding

## Dependencies

- ImageJ 1.x or Fiji
- ij-plugins-toolkit (SRG algorithm implementation)

## Author

Karl-Heinz Kunzelmann
Email: karl-heinz@kunzelmann.de
Website: www.kunzelmann.de

## License

GPL License

## Acknowledgments

- Jarek Sacha for the original SRG implementation in ij-plugins-toolkit
- Based on research at LMU Munich, Department of Operative Dentistry
