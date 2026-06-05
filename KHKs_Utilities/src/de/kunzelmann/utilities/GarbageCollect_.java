/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

// Based on code from Mark Besonen
// http://osdir.com/ml/java.imagej/2005-06/msg00019.html

import ij.plugin.PlugIn;

/**
 * Plugin to explicitly trigger Java garbage collection.
 */
public class GarbageCollect_ implements PlugIn {

    public void run(String arg) {
        System.gc();
    }
}
