# Building ImageJ Plugins with Ant and Ivy

A simple, IDE-free approach to compile ImageJ plugins - similar to CMake/make for C++ projects.

**Author:** Karl-Heinz Kunzelmann
**Date:** May 2026

---

## Table of Contents

1. [Overview](#1-overview)
2. [Prerequisites](#2-prerequisites)
3. [Directory Structure](#3-directory-structure)
4. [Step-by-Step: Building KHKs_match3d_2](#4-step-by-step-building-khks_match3d_2)
5. [Understanding the Build Files](#5-understanding-the-build-files)
6. [Using Ivy for Dependencies](#6-using-ivy-for-dependencies)
7. [The plugins.config File](#7-the-pluginsconfig-file)
8. [Installing and Running Your Plugin](#8-installing-and-running-your-plugin)
9. [Creating a New Plugin Project](#9-creating-a-new-plugin-project)
10. [Troubleshooting](#10-troubleshooting)

---

## 1. Overview

This tutorial shows how to compile ImageJ plugins using **Apache Ant** (the build tool) and **Apache Ivy** (the dependency manager). This approach is:

- **Simple**: No IDE required, just command-line tools
- **Reproducible**: Dependencies are automatically downloaded
- **Portable**: Works on Linux, macOS, and Windows
- **Similar to CMake/make**: If you know C++ build systems, this will feel familiar

### Comparison with C++ Build Systems

| C++ | Java (this tutorial) |
|-----|---------------------|
| CMakeLists.txt | build.xml |
| conan/vcpkg | ivy.xml |
| make | ant |
| .o files | .class files |
| executable/library | .jar file |

---

## 2. Prerequisites

Install these tools (if not already installed):

```bash
# Debian/Ubuntu
sudo apt install ant ivy default-jdk

# Verify installation
ant -version
java -version
```

You need:
- **Java JDK 8 or higher** (JDK 8 recommended for ImageJ compatibility)
- **Apache Ant** (build tool)
- **Apache Ivy** (dependency manager, usually at `/usr/share/java/ivy.jar`)

---

## 3. Directory Structure

```
imagej-plugins/                     # Your workspace root
│
├── ij.jar                          # ImageJ core library
│
├── external/                       # Shared dependencies (downloaded by Ivy)
│   ├── jama-1.0.3.jar             #   - Java Matrix library
│   ├── vecmath-1.5.2.jar          #   - 3D vector math
│   ├── imagescience-3.0.0.jar     #   - ImageScience library
│   ├── TransformJ_-4.0.0.jar      #   - TransformJ plugin
│   └── ...                        #   - other transitive dependencies
│
├── KHKs_match3d_2/                 # Your plugin project
│   ├── build.xml                  #   - Ant build script (like CMakeLists.txt)
│   ├── ivy.xml                    #   - Dependency list (like conanfile.txt)
│   ├── ivysettings.xml            #   - Maven repository configuration
│   ├── src/                       #   - Java source files
│   │   ├── *.java                 #     - Your plugin code
│   │   └── plugins.config         #     - ImageJ menu configuration
│   ├── build/                     #   - Compiled classes (generated)
│   └── dist/                      #   - Output JAR file (generated)
│       └── KHKs_match3d_2_.jar    #     - Your plugin!
│
├── KHKs_another_plugin/            # Another plugin (same structure)
│   ├── build.xml
│   ├── ivy.xml
│   └── src/
│
└── ImageJ/                         # Optional: ImageJ source code reference
```

**Key points:**
- Each plugin is in its own directory
- The `external/` folder is **shared** across all plugins
- The `ij.jar` in the root is used for compilation
- Generated files go to `build/` and `dist/`

---

## 4. Step-by-Step: Building KHKs_match3d_2

### Step 1: Navigate to the plugin directory

```bash
cd /home/kkunzelm/claude-code/imagej-plugins/KHKs_match3d_2
```

### Step 2: Download dependencies (first time only)

```bash
ant resolve
```

This downloads all required JARs to `../external/`. You only need to run this once, or when you change `ivy.xml`.

**Expected output:**
```
[ivy:retrieve] :: resolving dependencies :: de.kunzelmann#KHKs_match3d_2
[ivy:retrieve]     found gov.nist.math#jama;1.0.3 in central
[ivy:retrieve]     found javax.vecmath#vecmath;1.5.2 in central
[ivy:retrieve]     found sc.fiji#imagescience;3.0.0 in scijava
[ivy:retrieve]     found sc.fiji#TransformJ_;4.0.0 in scijava
...
BUILD SUCCESSFUL
```

### Step 3: Compile and build the JAR

```bash
ant build
```

**Expected output:**
```
compile:
    [javac] Compiling 30 source files...
     [echo] Compilation successful

build:
      [jar] Building jar: .../dist/KHKs_match3d_2_.jar
     [echo] Created: dist/KHKs_match3d_2_.jar

BUILD SUCCESSFUL
```

### Step 4: Verify the result

```bash
ls -la dist/
```

You should see `KHKs_match3d_2_.jar` (note the underscore before `.jar`).

### Available Ant Commands

```bash
ant help      # Show all available commands
ant resolve   # Download dependencies
ant compile   # Compile sources only
ant build     # Compile and create JAR (default)
ant clean     # Remove build artifacts
ant rebuild   # Clean and rebuild
```

---

## 5. Understanding the Build Files

### build.xml - The Ant Build Script

This is equivalent to CMakeLists.txt. Key sections:

```xml
<!-- Plugin name and version - CHANGE THIS FOR NEW PLUGINS -->
<property name="plugin.name"    value="KHKs_match3d_2"/>
<property name="plugin.version" value="1.0"/>

<!-- Directory layout -->
<property name="src.dir"        value="src"/>
<property name="build.dir"      value="build"/>
<property name="dist.dir"       value="dist"/>

<!-- Dependencies -->
<property name="imagej.jar"     value="../ij.jar"/>
<property name="lib.dir"        value="../external"/>
```

The `compile` target compiles Java files:
```xml
<javac srcdir="${src.dir}" destdir="${build.dir}" .../>
```

The `build` target creates the JAR:
```xml
<jar destfile="${dist.dir}/${plugin.name}_.jar" basedir="${build.dir}"/>
```

### ivy.xml - Dependency List

Lists external libraries your plugin needs:

```xml
<dependencies>
    <!-- Java Matrix library -->
    <dependency org="gov.nist.math" name="jama" rev="1.0.3"/>

    <!-- Java3D vecmath -->
    <dependency org="javax.vecmath" name="vecmath" rev="1.5.2"/>

    <!-- ImageScience library (from SciJava repository) -->
    <dependency org="sc.fiji" name="imagescience" rev="3.0.0"/>

    <!-- TransformJ plugin -->
    <dependency org="sc.fiji" name="TransformJ_" rev="4.0.0"/>
</dependencies>
```

### ivysettings.xml - Repository Configuration

Tells Ivy where to find libraries:

```xml
<resolvers>
    <chain name="chain">
        <!-- Maven Central (standard Java libraries) -->
        <ibiblio name="central" m2compatible="true"/>

        <!-- SciJava repository (ImageJ/Fiji libraries) -->
        <ibiblio name="scijava" m2compatible="true"
                 root="https://maven.scijava.org/content/groups/public/"/>
    </chain>
</resolvers>
```

---

## 6. Using Ivy for Dependencies

### Finding Dependencies

When you get a compilation error like:
```
error: package javax.vecmath does not exist
```

You need to add the dependency to `ivy.xml`. To find the correct coordinates:

1. **Search Maven Central**: https://search.maven.org
2. **Search SciJava**: https://maven.scijava.org

For example, searching "vecmath" on Maven Central shows:
- Group ID: `javax.vecmath`
- Artifact ID: `vecmath`
- Version: `1.5.2`

Add to ivy.xml:
```xml
<dependency org="javax.vecmath" name="vecmath" rev="1.5.2"/>
```

Then run:
```bash
ant resolve
```

### Common ImageJ Dependencies

| Library | ivy.xml entry |
|---------|---------------|
| ImageJ core | `<dependency org="net.imagej" name="ij" rev="1.54f"/>` |
| JAMA (matrices) | `<dependency org="gov.nist.math" name="jama" rev="1.0.3"/>` |
| vecmath (3D) | `<dependency org="javax.vecmath" name="vecmath" rev="1.5.2"/>` |
| ImageScience | `<dependency org="sc.fiji" name="imagescience" rev="3.0.0"/>` |
| TransformJ | `<dependency org="sc.fiji" name="TransformJ_" rev="4.0.0"/>` |
| ImgLib2 | `<dependency org="net.imglib2" name="imglib2" rev="6.1.0"/>` |

---

## 7. The plugins.config File

The `plugins.config` file tells ImageJ how to organize your plugins in the menu. Place it in `src/` alongside your Java files.

### Format

```
# Comment lines start with #
Menu>Submenu, "Menu Entry Name", ClassName
```

### Example (KHKs_match3d_2)

```properties
# Author: KHK
# Name: Match3d_Plugin

Plugins>KHKs Match3D 2.0, "SimpleSTL_WriterVec3Based", SimpleSTL_WriterVec3Based
Plugins>KHKs Match3D 2.0, "KHKs_SimpleSTLWriter", SimpleSTL_Writer
Plugins>KHKs Match3D 2.0, "KHKs Transform 2.5D", KHKs_RangeDataTransformJ
Plugins>KHKs Match3D 2.0, "Message Test", Message_Test
Plugins>KHKs Match3D 2.0, "Match3d_withFiducialMarkersICP 2.0", Match3d_withFiducialMarkersAndICPv2
Plugins>KHKs Match3D 2.0, "Match3d_withFiducialMarkersICP 2.1", Match3d_withFiducialMarkersAndICPv2_1
```

This creates a submenu **Plugins > KHKs Match3D 2.0** with six entries.

### Menu Locations

You can install plugins in various menus:
- `Plugins>Submenu, "Name", Class` - Plugins menu with submenu
- `File>Import, "Name", Class` - File > Import menu
- `File>Save As, "Name", Class` - File > Save As menu
- `Analyze>Tools, "Name", Class` - Analyze > Tools menu

---

## 8. Installing and Running Your Plugin

### Option A: Copy to Fiji/ImageJ plugins folder

```bash
# Copy the JAR
cp dist/KHKs_match3d_2_.jar /home/kkunzelm/Downloads/Fiji.app/plugins/

# Start Fiji
/home/kkunzelm/Downloads/Fiji.app/ImageJ-linux64
```

Your plugin appears under **Plugins > KHKs Match3D 2.0**.

### Option B: Configure automatic installation

Edit `build.xml` and set these properties:

```xml
<property name="imagej.plugins.dir" value="/home/kkunzelm/Downloads/Fiji.app/plugins"/>
<property name="imagej.dir" value="/home/kkunzelm/Downloads/Fiji.app"/>
```

Then use:

```bash
ant install   # Build and copy to Fiji
ant run       # Build, install, and launch Fiji
```

### Option C: Run standalone ImageJ

```bash
java -jar ../ij.jar -ijpath dist/
```

---

## 9. Creating a New Plugin Project

### Step 1: Create the directory structure

```bash
cd /home/kkunzelm/claude-code/imagej-plugins

# Create new plugin directory
mkdir -p KHKs_my_new_plugin/src

# Copy template files from existing plugin
cp KHKs_match3d_2/build.xml KHKs_my_new_plugin/
cp KHKs_match3d_2/ivy.xml KHKs_my_new_plugin/
cp KHKs_match3d_2/ivysettings.xml KHKs_my_new_plugin/
```

### Step 2: Edit build.xml

Change the plugin name at the top:

```xml
<property name="plugin.name"    value="KHKs_my_new_plugin"/>
<property name="plugin.version" value="1.0"/>
```

### Step 3: Edit ivy.xml

Update the module name and adjust dependencies:

```xml
<info organisation="de.kunzelmann" module="KHKs_my_new_plugin"/>

<dependencies>
    <!-- Keep only what you need -->
    <dependency org="gov.nist.math" name="jama" rev="1.0.3"/>
</dependencies>
```

### Step 4: Create your Java file

Create `src/KHKs_My_New_Plugin.java`:

```java
import ij.IJ;
import ij.plugin.PlugIn;

public class KHKs_My_New_Plugin implements PlugIn {
    @Override
    public void run(String arg) {
        IJ.showMessage("Hello from KHKs_My_New_Plugin!");
    }
}
```

### Step 5: Create plugins.config

Create `src/plugins.config`:

```properties
# My new plugin
Plugins>KHKs Plugins, "My New Plugin", KHKs_My_New_Plugin
```

### Step 6: Build

```bash
cd KHKs_my_new_plugin
ant resolve   # Download dependencies (once)
ant build     # Compile and create JAR
```

### Minimal Template Files

For a minimal plugin that only needs ImageJ core (no external dependencies), you can simplify `ivy.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<ivy-module version="2.0">
    <info organisation="de.kunzelmann" module="KHKs_my_simple_plugin"/>
    <dependencies>
        <!-- No external dependencies needed -->
    </dependencies>
</ivy-module>
```

---

## 10. Troubleshooting

### Error: "package ij does not exist"

The `ij.jar` file is missing or in wrong location.

```bash
# Check if ij.jar exists
ls -la ../ij.jar

# If missing, download from ImageJ website or copy from Fiji
cp /home/kkunzelm/Downloads/Fiji.app/jars/ij-*.jar ../ij.jar
```

### Error: "package javax.vecmath does not exist"

Missing dependency. Add to `ivy.xml`:

```xml
<dependency org="javax.vecmath" name="vecmath" rev="1.5.2"/>
```

Then run `ant resolve`.

### Error: "Ivy task not found"

Ivy is not installed or not in the right location. Check:

```bash
ls -la /usr/share/java/ivy.jar
```

If missing, install: `sudo apt install ivy`

### Error: "source/target 8 is obsolete"

This is just a warning, not an error. Your code still compiles. To suppress:

```xml
<javac ...>
    <compilerarg value="-Xlint:-options"/>
</javac>
```

### Plugin doesn't appear in ImageJ menu

1. Check JAR name ends with underscore: `KHKs_match3d_2_.jar`
2. Check `plugins.config` is inside the JAR:
   ```bash
   unzip -l dist/KHKs_match3d_2_.jar | grep plugins.config
   ```
3. Restart ImageJ after copying the JAR

### How to find which library contains a class

Search on Maven Central or use:

```bash
# In your Fiji installation
find /home/kkunzelm/Downloads/Fiji.app -name "*.jar" -exec sh -c 'unzip -l "$1" 2>/dev/null | grep -l "javax/vecmath/Point3d"' _ {} \;
```

---

## Quick Reference Card

```bash
# First time setup
cd KHKs_match3d_2
ant resolve              # Download dependencies

# Daily workflow
ant build                # Compile and create JAR
ant clean build          # Full rebuild

# Install to Fiji
cp dist/KHKs_match3d_2_.jar /path/to/Fiji.app/plugins/

# Check what's in the JAR
unzip -l dist/KHKs_match3d_2_.jar

# Add new dependency
# 1. Edit ivy.xml
# 2. Run: ant resolve
# 3. Run: ant build
```

---

## Files Summary

| File | Purpose | When to edit |
|------|---------|--------------|
| `build.xml` | Build instructions | Change plugin name/version |
| `ivy.xml` | Dependency list | Add/remove libraries |
| `ivysettings.xml` | Repository URLs | Rarely (add custom repos) |
| `src/*.java` | Your code | Always |
| `src/plugins.config` | Menu structure | When adding new plugins |

---

*This tutorial was created for building ImageJ plugins without IDE overhead, using the same philosophy as CMake/make for C++ projects.*
