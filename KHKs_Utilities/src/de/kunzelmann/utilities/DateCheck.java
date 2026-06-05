/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * Preliminary version: Superseded by DateAndMacAddrCheck.java (21.08.2009)
 *
 * Simple check whether the current date is before a hard-coded expiration date.
 * Can be used for a very simple copy protection mechanism.
 *
 * @author Prof. Dr. Karl-Heinz Kunzelmann
 */

import java.util.*;
import java.text.*;

public class DateCheck {

    /**
     * Compares the current date with a hard-coded expiration date.
     * The expiration date must be adjusted manually in the code.
     */
    public void compareCurrentDateWithExpirationDate() {
        // This date must be adjusted
        String expiration_date = "01-12-09";
        DateFormat formatter = new SimpleDateFormat("dd-MM-yy");
        Calendar currentDateAndTime = Calendar.getInstance();
        Calendar expirationDateAndTime = Calendar.getInstance();

        Date date;

        try {
            date = (Date) formatter.parse(expiration_date);
            expirationDateAndTime.setTime(date);
        } catch (ParseException e) {
            System.out.println("Exception: " + e);
        }

        boolean flag = currentDateAndTime.after(expirationDateAndTime);
        if (flag == true) {
            System.out.println("Please renew your license");
        } else {
            // Actual code can be placed here
        }
    }
}
