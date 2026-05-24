# KHKs ImageJ Plugins

A collection of ImageJ plugins developed by Prof. Dr. Karl-Heinz Kunzelmann for dental research and image analysis.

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

MIT License - See individual plugin directories for details.

## Acknowledgments

Documentation and code improvements assisted by [Claude Code](https://claude.ai/claude-code).
