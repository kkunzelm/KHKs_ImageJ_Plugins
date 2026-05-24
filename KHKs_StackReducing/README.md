# KHKs StackReducing - 3D Stack Size Reduction

An ImageJ plugin for reducing the size of image stacks in all three dimensions (x, y, and z) simultaneously.

## Description

This plugin reduces large image stacks by combining multiple voxels into single voxels. It applies the reduction uniformly in x, y, and z directions at the same time, making it useful for creating preview images or reducing memory requirements for large datasets.

## Features

- Simultaneous reduction in x, y, and z dimensions
- Multiple reduction methods:
  - **Average**: New voxel is the mean of combined voxels (recommended for noise reduction)
  - **Median**: New voxel is the median value (may be better for preserving edges)
  - **Min/Max**: Take minimum or maximum value
- Configurable reduction factor

## Installation

1. Extract `KHKs_StackReducing.jar` from the distribution archive
2. Copy to ImageJ/Fiji plugins directory
3. Restart ImageJ/Fiji

## Usage

1. Open your image stack in ImageJ
2. Run `Plugins > KHKs Stack Reducing > [reduction method]`
3. Select reduction factor
4. Click OK

### Example

A stack of 400 x 400 x 400 voxels with reduction factor 2 becomes 200 x 200 x 200 voxels.

## Reduction Methods

| Method | Description | Best For |
|--------|-------------|----------|
| Average | Mean of all combined voxels | General use, noise reduction |
| Median | Median value | Edge preservation, outlier removal |
| Min | Minimum value | Finding darkest features |
| Max | Maximum value | Finding brightest features |

## Technical Notes

- The "average" method acts as a low-pass filter, reducing noise
- Currently optimized for integer (INT) image types
- Inspired by the ImageJ binner.java plugin

## Limitations

- Currently optimized for integer images only
- Effects of different methods on specific analyses have not been extensively evaluated
- Consider median method if "average" produces undesirable smoothing

## History

- 2009-08-16: First version

## Author

Karl-Heinz Kunzelmann

## License

GPL License
