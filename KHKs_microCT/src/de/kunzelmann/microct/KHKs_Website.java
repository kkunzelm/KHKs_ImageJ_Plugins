/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

import ij.plugin.BrowserLauncher;
import ij.plugin.PlugIn;

/**
 * Plugin that opens the author's website in the default browser.
 */
public class KHKs_Website implements PlugIn {

    public void run(String arg) {
        try {
            BrowserLauncher.openURL("http://www.dent.med.uni-muenchen.de/~kkunzelm/exponent-0.96.3/index.php?section=31");
        } catch (Throwable e) {
            System.out.println("Could not open default internet browser");
        }
    }
}
