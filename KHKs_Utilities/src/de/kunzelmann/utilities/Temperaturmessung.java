/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * Temperature measurement demonstration class.
 * Generates random temperature values for 365 days.
 *
 * @author kkunzelm
 */

import java.util.Random;

public class Temperaturmessung {

    private int[] temperatur;
    Random random = new Random();

    public Temperaturmessung() {
        int i;
        temperatur = new int[365];

        /*
         * For loop syntax:
         * for (initialization; condition; increment) {
         *     statement
         * }
         *
         * Example:
         * - initialization: i = 0
         * - condition: i < 365
         * - increment: i++ (equivalent to i = i + 1)
         */

        for (i = 0; i < 365; i++) {
            temperatur[i] = getmesswert();
            printmesswert(i, temperatur[i]);
        }
    }

    public int getmesswert() {
        int messwert;
        // Generate random temperature value using type casting
        messwert = random.nextInt(60) - 20;  // Range: -20 to 39
        return messwert;
    }

    public void printmesswert(int tag, int mw) {
        tag++;
        System.out.println("The temp. on day " + tag + " is " + mw + " degrees Celsius");
    }
}
