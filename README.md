# KHKs ImageJ Plugins

A collection of ImageJ plugins developed by Prof. Dr. Karl-Heinz Kunzelmann for dental research and image analysis.

You can compile the plugins using the latest version of ImageJ (last tested in June 2026). The resulting *.jar files can then be copied into the ImageJ or Fiji plugins directory; they will be detected automatically upon startup and can be accessed directly from the application menus. Although I developed these plugins some time ago and did my best to document their use, I have not thoroughly tested them under all current conditions. If something does not work as expected, I am happy to help troubleshoot, though please bear in mind that my time is limited.

I actually learned programming while writing these plugins, and ImageJ made me truly realize the importance of open source software. Without it, my knowledge would be limited strictly to my formal education—ImageJ broadened my perspective tremendously. Thank you, Wayne Rasband, for creating ImageJ.

## Plugins Overview

| Plugin | Description |
|--------|-------------|
| [KHKs_match3d_2](KHKs_match3d_2/) | 3D surface registration and wear analysis using ICP algorithm |
| [KHKs_microCT](KHKs_microCT/) | Import/export tools for microCT data (Scanco ISQ, Shimadzu, Werth) |
| [KHKs_QLF](KHKs_QLF/) | Quantitative Light-induced Fluorescence analysis |
| [KHKs_QuantiGap](KHKs_QuantiGap/) | Gap measurement and quantification tools |
| [KHKs_StackReducing](KHKs_StackReducing/) | Stack binning and reduction utilities |
| [KHKs_StackSRG](KHKs_StackSRG/) | Seeded Region Growing for image stacks |
| [KHKs_Utilities](KHKs_Utilities/) | General utility plugins (NaN handling, measurements, etc.) |

## Quick Start

### Prerequisites

- Java 8 or higher
- Apache Ant
- Apache Ivy (for dependency management)

### Building a Plugin

```bash
# Navigate to a plugin directory
cd KHKs_match3d_2

# Download dependencies (first time only)
ant resolve

# Compile and create JAR
ant build

# The JAR file is created in dist/
```

### Installing a Plugin

Copy the generated JAR file from `dist/` to your ImageJ `plugins/` folder:

```bash
cp dist/KHKs_match3d_2_.jar /path/to/ImageJ/plugins/
```

## Repository Structure

```
imagej-plugins/
├── README.md              # This file
├── ij.jar                 # ImageJ core (download separately)
├── external/              # Shared dependencies (auto-downloaded)
├── KHKs_match3d_2/        # Plugin directories
│   ├── build.xml          # Ant build file
│   ├── ivy.xml            # Dependencies
│   ├── src/               # Source code
│   └── README.md          # Plugin documentation
├── KHKs_microCT/
├── KHKs_QLF/
├── KHKs_QuantiGap/
├── KHKs_StackReducing/
├── KHKs_StackSRG/
└── KHKs_Utilities/
```

## Build Commands

Each plugin supports these Ant targets:

| Command | Description |
|---------|-------------|
| `ant resolve` | Download dependencies (run once) |
| `ant compile` | Compile Java sources |
| `ant build` | Create plugin JAR (default) |
| `ant clean` | Remove build artifacts |
| `ant rebuild` | Clean and rebuild |

## Author

**Prof. Dr. Karl-Heinz Kunzelmann**
- Email: karl-heinz@kunzelmann.de
- Web: [www.kunzelmann.de](https://www.kunzelmann.de)

## License

This project is licensed under the **GNU General Public License v2.0 or later (GPL-2.0-or-later)**.

See the [LICENSE](LICENSE) file for the full license text.

## Acknowledgments

Documentation and code improvements assisted by [Claude Code](https://claude.ai/claude-code).
