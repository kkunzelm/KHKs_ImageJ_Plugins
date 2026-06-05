/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * Simple plugin to display the ImageJ home directory path.
 *
 * @author kkunzelm
 */

import ij.Prefs;
import ij.plugin.*;

public class SendSystemPrintLine_Message implements PlugIn {

    public void run(String arg) {
        String path = Prefs.getHomeDir();
        ij.IJ.showMessage("Path to ImageJ directory: " + path);
    }
}
