# KHKs Utilities - Stack Measurement and ROI Tools

ImageJ utilities for measuring, filling, and clearing regions of interest (ROIs) in image stacks with varying ROI shapes per slice.

## Description

This plugin collection extends Bob Dougherty's Measure_Stack plugin with additional capabilities for filling and clearing regions in stacks. The key feature is the ability to define different ROI shapes on different slices, with automatic interpolation between "key slices".

## Features

### Measure/Fill/Clear Stacks
- Measure statistics within interpolated ROIs across a stack
- Fill ROI with foreground color, background color, or NaN
- Clear area outside ROI with foreground color, background color, or NaN
- Automatic ROI interpolation between user-defined key slices
- Works with any ROI shape (rectangle, ellipse, polygon, freehand)

### Additional Utilities
- **Set Zero to NaN**: Convert zero values to NaN (not a number)
- **Set NaN to Zero**: Convert NaN values to zero
- **ClearNaNOutside_**: Clear outside ROI with NaN values
- **FillNaN_**: Fill ROI with NaN values

## Installation

Copy `KHKs_Utilities.jar` to the ImageJ/Fiji plugins directory and restart ImageJ.

## Usage

### Basic Workflow

1. Open your image stack
2. Go to `Plugins > KHKs_Utilities > Measure/Fill/Clear_Stacks`
3. Define ROIs on "key slices" (slices where you manually draw the ROI)
4. Navigate through the stack - the plugin interpolates ROI shape between key slices
5. Apply desired operation (Fill, Clear, Measure)

![Plugin dialog](docs/images/Bildschirmfoto-MeasureStack.png)

### Key Slice Concept

- Yellow ROIs: User-defined (key slices)
- Red ROIs: Automatically interpolated

The plugin linearly interpolates ROI shape between your key slices. Only slices between the first and last key slice are processed.

![Key slice 1](docs/images/Bildschirmfoto-Demo-Stack-Slice1.png)
*First key slice with user-defined ROI*

![Key slice 85](docs/images/Bildschirmfoto-Demo-Stack-Slice85.png)
*Another key slice with different ROI shape*

![Interpolated slice](docs/images/Bildschirmfoto-Demo-Stack-slice33.png)
*Interpolated ROI between key slices*

### Available Operations

| Operation | Description |
|-----------|-------------|
| fillWithNan | Fill ROI with NaN values |
| clearOutsideWithNan | Fill area outside ROI with NaN |
| FillWithFgColor | Fill ROI with foreground color |
| ClearOutsideWithFgColor | Fill outside ROI with foreground color |
| FillWithBgColor | Fill ROI with background color |
| ClearOutsideWithBgColor | Fill outside ROI with background color |

Foreground and background colors are set in `Edit > Options > Colors`.

### Example Results

![Fill with background color](docs/images/Bildschirmfoto-Demo-Stack%20rotated-fillbgcolor.png)
*Result after FillWithBgColor (rotated view)*

![Combined operations](docs/images/Bildschirmfoto-Demo-Stack%20rotated-fillbgcolor-clearfgcolor.png)
*Result after FillWithBgColor + ClearOutsideWithFgColor*

### Working with NaN Values

NaN (Not a Number) is useful for excluding pixels from statistical calculations:
- Use `clearOutsideWithNan` to exclude pixels outside ROI from analysis
- NaN pixels are ignored in ImageJ's statistical functions
- When converting between 32-bit and 8-bit images, use the Zero/NaN conversion tools

### Use Cases

1. **Isolate tissue for analysis**: Clear outside with NaN, then compute statistics only on the ROI
2. **Create masks**: Fill/clear regions to create binary masks
3. **Data cleanup**: Remove artifacts by setting unwanted regions to NaN
4. **Volume segmentation**: Define varying boundaries through a 3D stack

## Technical Notes

- Works best with 32-bit (float) images for NaN support
- ROI interpolation works with any shape (rectangles, polygons, ellipses)
- The original code base is from Bob Dougherty (Optinav)

## History

- 2011-02-12: Uploaded for public use
- Original development: Based on Measure_Stack by Bob Dougherty

## Author

Karl-Heinz Kunzelmann (modifications)
Original Measure_Stack: Bob Dougherty

## License

GPL License

## See Also

- [Measure_Stack by Bob Dougherty](http://www.optinav.info/Measure-Stack.htm)
- [TransformJ](https://imagescience.org/meijering/software/transformj/) - For 3D rotations shown in examples
