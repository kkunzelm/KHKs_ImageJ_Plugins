/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * Test plugin for DateAndMacAddrCheck license validation.
 *
 * @author kkunzelm
 */

import ij.plugin.PlugIn;

public class Test_DateAndMacAddrCheck implements PlugIn {

    public void run(String arg) {
        if (DateAndMacAddrCheck.mainOfKHKsCopyProctection()) {
            System.out.println("Heureka ...");
        } else {
            System.out.println("I am so sorry...");
        }
    }
}
