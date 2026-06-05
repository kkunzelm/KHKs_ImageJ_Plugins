/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * This is a preliminary version (21.08.2009)
 *
 * Simple check whether the current date is before a hard-coded expiration date.
 * Can be used for a very simple copy protection mechanism.
 *
 * The class is not yet complete. Everything works except that the path to the
 * file with the expiration date cannot be specified exactly yet.
 * See pattern in ij/Prefs.java -> homeDir for reference implementation.
 *
 * TODO: Pass path to homeDir from calling class to allow consistent file location.
 *
 * @author Prof. Dr. Karl-Heinz Kunzelmann
 */

import ij.Prefs;
import java.util.*;
import java.text.*;
import java.io.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class checkDate {

    public static void main(String args[]) {
        String path = Prefs.getHomeDir();
        System.out.println("Path to ImageJ directory: " + path);

        // Main sets the expiration date and tests the routine
        // Call from other programs: expirationChecks()

        String expirationDate = "01-12-09";  // Default for testing
        if (args.length != 1) {
            System.err.println("Generate expiration date file. Usage: java -jar checkDate <dd-mm-yy>");
        } else {
            expirationDate = args[0];  // Override with command line argument
            try {
                writeDateToFile(expirationDate);
            } catch (IOException ex) {
                Logger.getLogger(checkDate.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

        boolean dateStatusFlag = false;
        String result = null;
        try {
            result = readDateFromFile();
            System.out.println("read: " + result);
        } catch (IOException ex) {
            Logger.getLogger(checkDate.class.getName()).log(Level.SEVERE, null, ex);
        }

        dateStatusFlag = compareDateFromFileWithCurrentDate(result);

        if (dateStatusFlag == true) {
            System.out.println("Please renew your license");
        } else {
            System.out.println("Your license is valid");
        }
    }

    public static boolean compareDateFromFileWithCurrentDate(String expirationDate) {
        DateFormat formatter = new SimpleDateFormat("dd-MM-yy");
        Calendar currentDateAndTime = Calendar.getInstance();
        Calendar expirationDateAndTime = Calendar.getInstance();

        Date date;

        try {
            date = (Date) formatter.parse(expirationDate);
            expirationDateAndTime.setTime(date);
        } catch (ParseException e) {
            System.out.println("Exception: " + e);
        }

        boolean dateStatus = currentDateAndTime.after(expirationDateAndTime);
        return dateStatus;
    }

    public static void writeDateToFile(String expDate) throws IOException {
        String dataFile = "KHKdata.txt";
        String desc = expDate;
        DataOutputStream out = null;

        try {
            out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(dataFile)));
            out.writeUTF(desc);
        } finally {
            out.close();
        }
    }

    public static String readDateFromFile() throws IOException {
        String expirationDateFromFile = "";
        String dataFile = "KHKdata.txt";
        System.out.println(expirationDateFromFile);

        DataInputStream in = null;
        try {
            in = new DataInputStream(new BufferedInputStream(new FileInputStream(dataFile)));
            System.out.println(expirationDateFromFile);
            expirationDateFromFile = in.readUTF();
            System.out.println(expirationDateFromFile);
            return expirationDateFromFile;
        } finally {
            in.close();
        }
    }

    public static boolean expirationCheck() {
        boolean dateStatusFlag = false;
        String result = null;
        try {
            result = readDateFromFile();
            System.out.println("read: " + result);
        } catch (IOException ex) {
            Logger.getLogger(checkDate.class.getName()).log(Level.SEVERE, null, ex);
        }

        dateStatusFlag = compareDateFromFileWithCurrentDate(result);

        if (dateStatusFlag == true) {
            System.out.println("Please renew your license");
            return dateStatusFlag;
        } else {
            System.out.println("Your license is valid");
            return dateStatusFlag;
        }
    }
}
