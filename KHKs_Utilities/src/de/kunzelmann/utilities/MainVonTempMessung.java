/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * Main class for temperature measurement demonstration.
 *
 * @author kkunzelm
 */
public class MainVonTempMessung {

    public static void main(String[] args) {
        Temperaturmessung alex = new Temperaturmessung();
        alex.getmesswert();
    }
}
