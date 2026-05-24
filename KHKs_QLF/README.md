# KHKs QLF - Quantitative Light-induced Fluorescence Tools

ImageJ plugins for analyzing Quantitative Light-induced Fluorescence (QLF) images, commonly used in dental caries research.

## Description

This plugin collection provides statistical analysis tools for QLF images, particularly for analyzing fluorescence data related to tooth demineralization and remineralization studies. The plugins calculate quantile statistics and support triangle subtraction methods for background correction.

## Features

- **QlfStatistics_**: Calculate quantile statistics for single images
- **QlfStatistics_Stack**: Calculate quantile statistics across image stacks
- **QlfUpdateLUT_**: Update lookup tables for QLF visualization
- **SubtractTrianglePerc_**: Triangle subtraction with percentage-based correction
- **Subtract_Triangle**: Basic triangle subtraction for background correction

## Installation

Copy `KHKs_QLF_.jar` to the ImageJ/Fiji plugins directory and restart ImageJ.

## Usage

All plugins are accessible via: `Plugins > KHKs_QLF`

### QlfStatistics_

Calculates quantile statistics for 32-bit float images:
- Number of positive, negative, and zero pixels
- Histogram-based statistics
- Quantile values at predefined percentiles

### QlfStatistics_Stack

Same as QlfStatistics_ but processes entire image stacks, useful for:
- Time-series QLF data
- Multiple sample analysis
- Batch processing

### Subtract_Triangle / SubtractTrianglePerc_

Implements triangle subtraction methods for:
- Background fluorescence correction
- Isolating lesion-specific fluorescence signals
- Quantitative analysis of fluorescence loss

## Technical Notes

- Designed for 32-bit float images
- Uses sorted arrays for quantile calculations
- NaN values are excluded from statistics
- Gaussian fitting available for histogram analysis

## Applications

- Dental caries detection and monitoring
- De/remineralization studies
- Fluorescence quantification in dental research

## History

- 2013-01-14: Added stack support
- 2006-06-05: Initial corrections (Sarakatsanis)
- 2006-03-02: Original version

## Author

Karl-Heinz Kunzelmann

## License

GPL License

## See Also

- [QLF Technology](https://en.wikipedia.org/wiki/Quantitative_light-induced_fluorescence)
- Inspektor Research Systems (commercial QLF equipment)
