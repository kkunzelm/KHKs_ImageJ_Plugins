# KHKs microCT - MicroCT File Import and Analysis Tools

ImageJ plugins for importing and analyzing microCT data from various scanner manufacturers, plus specialized tools for dental research.

## Description

This plugin collection provides file readers for proprietary microCT formats and analysis tools for dental tissue evaluation. It was developed for research at LMU Munich's Department of Operative Dentistry.

## Features

### File Import
- **Scanco ISQ FileReader**: Import ISQ files from Scanco microCT scanners
- **Shimadzu microCT FileReader**: Import data from Shimadzu microCT systems
- **VIFF Reader/Writer**: Support for KHOROS VIFF file format (.xv)

### Analysis Tools
- **MicroCT goes MicroRadiography**: Simulate microradiography evaluation using microCT data
- **ISQ Header Reader**: Display metadata from Scanco ISQ files
- **Crop ISQ**: Extract regions of interest from large ISQ files

## Installation

Copy `KHKs_microCT.jar` to the ImageJ/Fiji plugins directory and restart ImageJ.

## Usage

### Scanco ISQ FileReader

Access via: `File > Import > KHKs Scanco microCT ISQ FileReader...`

Features:
- **ROI Selection**: Import only a rectangular region by specifying coordinates
- **Slice Range**: Select which slices to import (start slice and count)
- **Scaling Options**:
  - Scale for Linear Attenuation Coefficient (LAC) - divides values by 4096
  - Downsample by factor 2 in x, y, z (averaging 8 voxels to 1)
  - Metric or pixel units
  - 8-bit import for reduced memory usage

The ISQ format stores signed short integers. For quantitative analysis, enable LAC scaling to get meaningful linear attenuation coefficients.

### Shimadzu microCT FileReader

Access via: `File > Import > KHKs Shimadzu microCT FileReader`

1. Import TIFF sequence via `File > Import > Image Sequence`
2. Run `Plugins > KHKs Shimadzu microCT HeaderfileReader`
3. The plugin reads scaling info from accompanying .inf files

Note: Keep .inf header files in the same directory as .tif data files.

### MicroCT goes MicroRadiography

Access via: `Plugins > KHKs MicroCT Tools > MicroCT_goes_MicroRadiography_3`

This tool simulates traditional microradiography (TMR) evaluation using microCT data, calculating:
- Lesion depth
- Delta Z (integrated mineral loss)
- Average mineral loss

#### Workflow

1. Select the slice to evaluate
2. Draw a line perpendicular to the de/remineralized surface
3. Run the plugin
4. Click to define reference area (sound tissue)
5. Click to define lesion boundaries
6. Results can be copied to clipboard

![Draw measurement line](docs/images/Howto-use-ImageJ-Microct-goes-microradiography_html_76730559.png)

![Plugin interface](docs/images/Howto-use-ImageJ-Microct-goes-microradiography_html_470c74e6.png)

![Define reference area](docs/images/Howto-use-ImageJ-Microct-goes-microradiography_html_4db2134.png)

![Results display](docs/images/Howto-use-ImageJ-Microct-goes-microradiography_html_ma543c85.png)

### VIFF File Reader/Writer

Access via:
- `File > Import > KHKs ViffReader (*.xv)`
- `Plugins > KHKs Match3d > KHKs ViffWriter`

The VIFF format is used by Match3D software for wear evaluation in dental research.

## Technical Details

### ISQ File Format
- Header: 512 bytes
- Data: Signed 16-bit integers
- Scaling: Divide by 4096 for LAC values
- Supports files larger than 2 GB

### Output Units
For Scanco microCT with bone calibration:
- Hydroxyapatite density [mg HA/ccm]
- Linear attenuation coefficient [1/cm]
- Hounsfield units [HU]
- Native file numbers [1]

## History

- 2012-09-02: Major rewrite with new features
- 2011-01-13: MicroRadiography tool public release
- 2008-02-16: Bugfix for files > 2 GB
- 2006-06-29: Added metric scaling from ISQ headers

## Author

Karl-Heinz Kunzelmann
LMU Munich, Department of Operative Dentistry

## License

GPL License

## Citation

When using this plugin, please cite:
> KHKs MicroCT plugins developed by Karl-Heinz Kunzelmann, Dept. Operative Dentistry, LMU Munich, Germany.

## See Also

- [ITK-SNAP](http://www.itksnap.org) - Another tool with excellent SRG implementation
- [ij-plugins 3D IO](http://sourceforge.net/projects/ij-plugins/) - For MetaImage export
