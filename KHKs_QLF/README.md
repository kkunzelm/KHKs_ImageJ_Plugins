# KHKs QLF - Quantitative Light-induced Fluorescence Tools

ImageJ plugins for analyzing Quantitative Light-induced Fluorescence (QLF) images, commonly used in dental caries research.

## Scientific Background

### What is QLF?

Quantitative Light-induced Fluorescence (QLF) is a non-destructive optical method for detecting and quantifying early (incipient) enamel caries lesions. The method was first described by Bjelkhagen et al. (1982) and has been extensively validated for dental research.

### How QLF Works

1. **Excitation**: Blue/violet light (around 405 nm wavelength) illuminates the tooth surface
2. **Fluorescence**: The tooth emits yellow-orange fluorescence at wavelengths above 520 nm
3. **Detection**: Carious lesions appear as dark spots because demineralized enamel has reduced fluorescence

### Why Caries Lesions Appear Dark

The decreased fluorescence in caries lesions is primarily caused by:
- **Increased light scattering**: Demineralized enamel scatters light more strongly, shortening the light path and reducing fluorescence intensity
- **Barrier effect**: Scattering prevents excitation light from reaching fluorescing dentine and blocks fluorescence from reaching the surface

### Key QLF Parameters

The method quantifies lesions using three main parameters:

| Parameter | Description |
|-----------|-------------|
| **ΔL(x,y)** | Fluorescence loss at each pixel position, expressed as percentage of sound tissue |
| **ΔLmax** | Maximum fluorescence loss within the lesion |
| **ΔLmean** | Mean fluorescence loss averaged over the lesion area |
| **Area** | Lesion area where fluorescence loss exceeds 5% of sound tissue |

The fluorescence loss is calculated as:

```
ΔL(x,y) = [L_sound(x,y) - L_carious(x,y)] / L_sound(x,y) × 100
```

### Sound Fluorescence Reconstruction

A critical step in QLF analysis is reconstructing what the fluorescence would have been if the tissue were sound. This is done using **two-dimensional linear interpolation** from the sound enamel surrounding the lesion - the method implemented by the triangle subtraction plugins in this collection.

### Correlation with Mineral Loss

Validation studies have established that:
- **10% fluorescence loss ≈ 0.15 kg·m⁻² mineral loss** (for larger lesions)
- Correlation coefficients of 0.64 < r < 0.86 between QLF and microradiography measurements
- Excellent reproducibility with interclass correlation coefficients of 0.93-0.99

### Reference

Angmar-Månsson B, ten Bosch JJ. *Quantitative light-induced fluorescence (QLF): a method for assessment of incipient caries lesions.* Dentomaxillofacial Radiology 2001; 30: 298-307.

## Plugins Overview

| Plugin | Description |
|--------|-------------|
| **QlfStatistics_** | Calculate quantile statistics for single images |
| **QlfStatistics_Stack** | Calculate quantile statistics across image stacks |
| **QlfUpdateLUT_** | Update lookup tables for QLF visualization |
| **SubtractTrianglePerc_** | Triangle subtraction with percentage-based fluorescence loss |
| **Subtract_Triangle** | Triangle subtraction for absolute fluorescence difference |

## Installation

Copy `KHKs_QLF_.jar` to the ImageJ/Fiji plugins directory and restart ImageJ.

## Usage

All plugins are accessible via: `Plugins > KHKs_QLF`

### Workflow for QLF Analysis

1. **Load the QLF image** (typically a fluorescence image of a tooth)
2. **Define a polygon ROI** around the area of interest, ensuring the polygon vertices are placed on sound enamel
3. **Run Subtract_Triangle or SubtractTrianglePerc_** to reconstruct sound fluorescence and calculate the difference image
4. **Run QlfStatistics_** on the resulting difference image to obtain quantitative measurements

### Subtract_Triangle

Performs linear interpolation within a polygon ROI and calculates the **absolute difference** between actual and reconstructed fluorescence values:

```
diff = currentValue - interpolatedValue
```

**Output**: A 32-bit float image where:
- **Negative values** (shown in red) indicate fluorescence loss (demineralization)
- **Positive values** (shown in grey) indicate higher fluorescence than expected
- **NaN values** (shown in black) are outside the ROI

### SubtractTrianglePerc_

Similar to Subtract_Triangle but calculates **percentage fluorescence loss**:

```
diff = (currentValue / interpolatedValue × 100) - 100
```

This corresponds directly to the ΔL parameter used in QLF literature, making results comparable to published studies.

### QlfStatistics_

Calculates comprehensive statistics for 32-bit float images:
- Min, max, mean, and standard deviation
- Number of positive, negative, and zero pixels
- Quantile values at: 1%, 2%, 5%, 10%, 20%, 25%, 50%, 75%, 80%, 90%, 95%, 98%, 99%

Results can be saved as tab-delimited text for further analysis.

### QlfStatistics_Stack

Same as QlfStatistics_ but processes entire image stacks, useful for:
- Time-series QLF data (monitoring lesion progression/regression)
- Multiple sample analysis
- Batch processing of study datasets

## Technical Notes

- **Image format**: Designed for 32-bit float images; 8-bit images are automatically converted
- **ROI requirement**: Triangle subtraction requires a closed polygon ROI
- **NaN handling**: Background pixels are set to NaN and excluded from statistics
- **Algorithm**: Uses divide-and-conquer triangulation with Gaussian elimination for barycentric interpolation
- **LUT**: Custom lookup table shows negative values (fluorescence loss) in red, positive in grey

## Applications

- **Caries detection**: Early identification of demineralization before cavitation
- **Remineralization monitoring**: Tracking lesion regression during preventive treatment
- **Clinical trials**: Quantitative comparison of preventive treatments (validated to detect changes in 6 months)
- **Orthodontic research**: Monitoring white spot lesions around brackets
- **Fluoride studies**: Evaluating remineralization efficacy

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
