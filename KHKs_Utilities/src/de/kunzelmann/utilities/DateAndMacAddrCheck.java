/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.utilities;

/**
 * DateAndMacAddrCheck.java
 * Version: 21.8.09
 *
 * This class provides a simple license protection mechanism for plugins.
 *
 * The principle is as follows:
 * 1. It checks whether a file "KHKdata.txt" exists.
 * 2. This file contains an expiration date and the MAC address of the computer.
 * 3. If the file does not exist, it will be created with a default runtime of 3 months.
 * 4. If the file exists, it verifies that the expiration date has not passed
 *    and that the MAC address matches eth0.
 *
 * Usage:
 * 1. Execute from the terminal to create a custom "KHKdata.txt" file.
 * 2. Call from ImageJ plugins for license validation.
 *
 * Command line usage:
 * - A custom date can be passed as the first parameter
 * - MAC address bytes can be passed as additional parameters
 *
 * Note: The date is stored twice in the expiration data file - once as ASCII text
 * and once as milliseconds in long format. This provides additional protection
 * against manipulation.
 *
 * TODO: Currently only works on systems with eth0. Need to handle cases where
 * eth0 does not exist.
 *
 * @author Prof. Dr. Karl-Heinz Kunzelmann
 */

import java.util.*;
import java.text.*;
import java.io.*;

import ij.Prefs;
import java.net.*;

public class DateAndMacAddrCheck {

    static boolean debug = false;
    static boolean expirDataFileExists = false;
    static boolean valideExpirData = false;
    static boolean valideExpirDate = false;
    static boolean valideMacAddress = false;
    static boolean allowUseOfPlugin = false;
    static boolean manuallySetExpDateFlag = false;
    static boolean manuallySetMacAddressFlag = false;

    static String expirDateFromExpirDataFile = null;
    static String macAddressFromExpirDataFile = null;
    static String manuallySetExpirationDate = null;
    static String[] manuallySetMacAddress = new String[6];

    static long dateInDays;

    public static void main(String args[]) {
        if (args.length == 1) {
            if (args[0].equals("-help") || args[0].equals("--help") || args[0].equals("/?")) {
                // Call from the dist directory of KHKs_Utilities:
                System.out.println("\nTo generate expiration date file, use:\n" +
                        "\njava -cp KHKs_Utilities.jar DateAndMacAddrCheck <dd-mm-yy> <MacAddresEth0-1.Byte> <... up to 6th byte>");
                System.out.println("\nResulting KHKdata.txt file is located in user-home-directory\n");
                System.exit(1);
            } else {
                manuallySetExpirationDate = args[0];
                manuallySetExpDateFlag = true;
            }
        } else if (args.length > 1) {
            manuallySetExpirationDate = args[0];
            manuallySetExpDateFlag = true;

            // Parse MAC address bytes from command line arguments
            // Could also accept a single string and split it, but this approach works
            manuallySetMacAddress[0] = args[1];
            manuallySetMacAddress[1] = args[2];
            manuallySetMacAddress[2] = args[3];
            manuallySetMacAddress[3] = args[4];
            manuallySetMacAddress[4] = args[5];
            manuallySetMacAddress[5] = args[6];
            manuallySetMacAddressFlag = true;
        }

        // Generate new expiration data file if date or MAC address was manually set
        if ((manuallySetExpDateFlag == true) || (manuallySetMacAddressFlag == true)) {
            try {
                System.out.println("Will generate a new ExpirationDataFile!");
                generateNewExpirDataFile();
                System.out.println("Existing expirDataFile successfully updated.");
                System.exit(1);
            } catch (IOException e2) {
                System.out.println("Could not update existing expirDataFile because of IOException: " + e2);
            }
        }

        // Main routine - same call applies to plugins as well
        if (mainOfKHKsCopyProctection()) {
            System.out.println("Heureka ... it works");
        } else {
            System.out.println("I am so sorry... I cannot allow you to use this plugin.");
        }
    }

    /**
     * Main entry point for license protection check.
     *
     * Example usage from plugin:
     * <pre>
     * if (DateAndMacAddrCheck.mainOfKHKsCopyProctection()) {
     *     // Execute plugin code
     * } else {
     *     // License invalid
     * }
     * </pre>
     *
     * @return true if license is valid, false otherwise
     */
    public static boolean mainOfKHKsCopyProctection() {
        // Two scenarios to handle:
        // 1. ExpirDataFile exists but has expired
        // 2. ExpirDataFile does not exist and needs to be created

        // First check: does ExpirDataFile exist?
        try {
            readExpirDataFile();
        } catch (IOException e) {
            System.out.println("readExpirDataFile caused an IOException: " + e);
        }

        // Create new KHKdata.txt file if it does not exist
        if (expirDataFileExists == false) {
            try {
                generateNewExpirDataFile();
                System.out.println("Have to generate a new ExpirationDataFile!");
                // When the file is newly created, allow the plugin to continue
                // Note: If users repeatedly delete the file, they could bypass
                // the protection. This needs further consideration.
                allowUseOfPlugin = true;
            } catch (IOException e2) {
                System.out.println("Could not generate expirDataFile because of IOException: " + e2);
                allowUseOfPlugin = false;
            }
        }

        // ExpirDataFile exists - verify date and MAC address
        if (expirDataFileExists == true) {
            compareCurrentDateWithExpirationDate();
            compareCurrentMacWithMacFromExpirDataFile();

            if (expirCheck()) {
                allowUseOfPlugin = true;
            } else {
                allowUseOfPlugin = false;
            }
        }
        return allowUseOfPlugin;
    }

    private static boolean readExpirDataFile() throws IOException {
        String expirDataPathAndFile = null;
        if (ij.Prefs.getHomeDir() == null) {
            // When running from console without ImageJ classpath, Prefs.getHomeDir() is null
            // Use alternative directory as workaround
            // System.getProperty() can retrieve various system variable values:
            // - "java.io.tmpdir" includes file.separator at the end
            // - "user.home" does not include file.separator at the end
            // - "file.separator" for platform-specific path separator
            expirDataPathAndFile = System.getProperty("user.home") + System.getProperty("file.separator") + "KHKdata.txt";
        } else {
            expirDataPathAndFile = Prefs.getHomeDir() + Prefs.getFileSeparator() + "KHKdata.txt";
        }

        if (debug) System.out.println("DataFile incl. path: " + expirDataPathAndFile);

        DataInputStream in = null;
        try {
            in = new DataInputStream(new BufferedInputStream(new FileInputStream(expirDataPathAndFile)));

            expirDateFromExpirDataFile = in.readUTF();
            dateInDays = in.readLong();

            // Read MAC address (6 bytes) directly into a string
            macAddressFromExpirDataFile = Byte.toString(in.readByte());
            macAddressFromExpirDataFile += Byte.toString(in.readByte());
            macAddressFromExpirDataFile += Byte.toString(in.readByte());
            macAddressFromExpirDataFile += Byte.toString(in.readByte());
            macAddressFromExpirDataFile += Byte.toString(in.readByte());
            macAddressFromExpirDataFile += Byte.toString(in.readByte());

            in.close();

            if (debug) {
                System.out.println("readExpirDataFile: ExpirDate: " + expirDateFromExpirDataFile + " MacAdr.: " + macAddressFromExpirDataFile);
            }

            expirDataFileExists = true;

        } catch (IOException ex) {
            System.out.println("Could not open data input stream for expirDateFile: " + ex);
            expirDataFileExists = false;
        }

        return expirDataFileExists;
    }

    /**
     * Creates a new expiration data file if it does not exist.
     */
    private static void generateNewExpirDataFile() throws IOException {
        String expirDateString = null;
        String expirDataPathAndFile = Prefs.getHomeDir() + Prefs.getFileSeparator() + "KHKdata.txt";
        if (Prefs.getHomeDir() == null) {
            expirDataPathAndFile = System.getProperty("user.home") + System.getProperty("file.separator") + "KHKdata.txt";
        }

        // Convert calendar date to string
        DateFormat formatter = new SimpleDateFormat("dd-MM-yy");
        Calendar currentDateAndTime = Calendar.getInstance();
        currentDateAndTime.add(Calendar.MONTH, 4);  // Add 4 months to current date
        if (manuallySetExpDateFlag) {
            expirDateString = manuallySetExpirationDate;
        } else {
            expirDateString = formatter.format(currentDateAndTime.getTime());
        }
        if (debug) System.out.println("Date..Formatter: " + formatter.format(currentDateAndTime.getTime()));

        // Get MAC address of eth0
        NetworkInterface networkInterface = NetworkInterface.getByName("eth0");

        byte[] b1 = new byte[6];

        // Check if MAC address was manually entered
        if (manuallySetMacAddressFlag) {
            for (int n = 0; n < 6; n++) {
                b1[n] = Byte.parseByte(manuallySetMacAddress[n]);
            }
        } else {
            b1 = networkInterface.getHardwareAddress();
        }

        if (debug) {
            System.out.print("generateNewExpirDataFile: Hardware Address = ");
            for (int i = 0; i < b1.length; i++) {
                System.out.print(b1[i] + " ");
            }
            System.out.println(" ");

            // Extract byte array of MAC address and convert to hex format: 08-00-27-DC-4A-9E
            for (int i = 0; i < b1.length; i++) {
                // %02 = 2 digits, X = Hexadecimal uppercase, %s = String with condition
                System.out.format("%02X%s", b1[i], (i < b1.length - 1) ? "-" : "");
            }
        }

        DataOutputStream out = null;
        try {
            out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(expirDataPathAndFile)));

            // Write expiration date as UTF string
            out.writeUTF(expirDateString);
            if (debug) System.out.println("generateNewExpirDataFile: writeUTF: " + expirDateString);

            // Write expiration date as long in days
            // Converted from milliseconds: days = ms / (1000*60*60*24)
            if (manuallySetExpDateFlag) {
                Calendar manuallySetExpirationDateAndTime = Calendar.getInstance();
                Date date;

                try {
                    date = (Date) formatter.parse(manuallySetExpirationDate);
                    manuallySetExpirationDateAndTime.setTime(date);
                } catch (ParseException e) {
                    System.out.println("Exception: " + e);
                }

                dateInDays = manuallySetExpirationDateAndTime.getTimeInMillis() / (1000 * 60 * 60 * 24);
            } else {
                // Convert string date to calendar date
                Calendar automaticallySetExpirationDateAndTime = Calendar.getInstance();
                Date date;

                try {
                    date = (Date) formatter.parse(expirDateString);
                    automaticallySetExpirationDateAndTime.setTime(date);
                } catch (ParseException e) {
                    System.out.println("Exception: " + e);
                }

                dateInDays = automaticallySetExpirationDateAndTime.getTimeInMillis() / (1000 * 60 * 60 * 24);
            }

            out.writeLong(dateInDays);
            if (debug) System.out.println("generateNewExpirDataFile: date [days] as long: " + Long.toString(dateInDays));

            // Write MAC address bytes
            for (int i = 0; i < b1.length; i++) {
                if (debug) System.out.println("i" + i + " <" + b1[i] + ">");
                out.writeByte(b1[i]);
            }
        } finally {
            out.close();
        }
    }

    private static boolean compareCurrentDateWithExpirationDate() {
        // Convert string date to calendar date
        DateFormat formatter = new SimpleDateFormat("dd-MM-yy");

        Calendar currentDateAndTime = Calendar.getInstance();
        Calendar expirationDateAndTime = Calendar.getInstance();

        Date date;

        try {
            date = (Date) formatter.parse(expirDateFromExpirDataFile);
            expirationDateAndTime.setTime(date);
        } catch (ParseException e) {
            System.out.println("Exception: " + e);
        }

        long temp = expirationDateAndTime.getTimeInMillis() / (1000 * 60 * 60 * 24);
        if (debug) System.out.println("temp [days]: " + temp + "\n" + "dateInDays: " + dateInDays);
        if (dateInDays != temp) {
            System.out.println("Expiration date has been manipulated. Licence invalid.");
            ij.IJ.showMessage("Expiration date has been manipulated. Licence invalid.");
            valideExpirDate = false;
            return valideExpirDate;
        }

        valideExpirDate = currentDateAndTime.before(expirationDateAndTime);
        if (debug) System.out.println("Value of validExpireDate (after Compare): " + valideExpirDate);

        return valideExpirDate;
    }

    private static boolean compareCurrentMacWithMacFromExpirDataFile() {
        if (debug) System.out.println("Compare: macAddressFromExpirDataFile: " + macAddressFromExpirDataFile);
        if (debug) System.out.println("Compare: Result of getMacAdressEth0: " + getMacAdressEth0());

        // Compare strings using equals() method
        if (macAddressFromExpirDataFile.equals(getMacAdressEth0())) {
            valideMacAddress = true;
        }

        if (debug) System.out.println("Compare: valideMacAddress: " + valideMacAddress);
        return valideMacAddress;
    }

    /**
     * Performs the license validation check.
     */
    private static boolean expirCheck() {
        if ((valideExpirDate) && (valideMacAddress)) {
            valideExpirData = true;
        }

        // Provide specific feedback for different failure scenarios
        if (!valideExpirData) {
            if (valideMacAddress) {
                System.out.println("Licence expired. Contact the author of this plugin to update the licence.");
            }
            if (valideExpirDate) {
                System.out.println("Unauthorized Copy. Contact the author of this plugin for an individual licence.");
            }

            System.out.println("Send an email with the name of the plugin and this information to the author: " + getFormatedMacAdressEth0());

            if (valideMacAddress) {
                ij.IJ.showMessage("Licence expired. Contact the author of this plugin to update the licence.\n" +
                        "Send an email with the name of the plugin and this information to the author:\n" +
                        "\"" + getFormatedMacAdressEth0() + "\"");
            }
            if (valideExpirDate) {
                ij.IJ.showMessage("Unauthorized Copy. Contact the author of this plugin for an individual licence.\n" +
                        "Send an email with the name of the plugin and this information to the author:\n" +
                        "\"" + getFormatedMacAdressEth0() + "\"");
            }
        } else {
            if (debug) System.out.println("ExpirCheck: everything ok!");
        }

        return valideExpirData;
    }

    private static String getMacAdressEth0() {
        String macAddressFromEth0 = "";
        byte[] b1 = null;

        try {
            NetworkInterface networkInterface = NetworkInterface.getByName("eth0");
            b1 = networkInterface.getHardwareAddress();
        } catch (IOException exNet) {
            System.out.println("Exception - Ethernet card not found: " + exNet);
        }

        // MAC address has 6 bytes - concatenate as string
        macAddressFromEth0 = Byte.toString(b1[0]);
        macAddressFromEth0 += Byte.toString(b1[1]);
        macAddressFromEth0 += Byte.toString(b1[2]);
        macAddressFromEth0 += Byte.toString(b1[3]);
        macAddressFromEth0 += Byte.toString(b1[4]);
        macAddressFromEth0 += Byte.toString(b1[5]);

        if (debug) System.out.println("getMacAdressEth0: MacAddress: " + macAddressFromEth0);

        return macAddressFromEth0;
    }

    private static String getFormatedMacAdressEth0() {
        String macAddressFromEth0 = "";
        byte[] b1 = null;

        try {
            NetworkInterface networkInterface = NetworkInterface.getByName("eth0");
            b1 = networkInterface.getHardwareAddress();
        } catch (IOException exNet) {
            System.out.println("Exception - Ethernet card not found: " + exNet);
        }

        // MAC address has 6 bytes - format with spaces
        macAddressFromEth0 = Byte.toString(b1[0]) + " ";
        macAddressFromEth0 += Byte.toString(b1[1]) + " ";
        macAddressFromEth0 += Byte.toString(b1[2]) + " ";
        macAddressFromEth0 += Byte.toString(b1[3]) + " ";
        macAddressFromEth0 += Byte.toString(b1[4]) + " ";
        macAddressFromEth0 += Byte.toString(b1[5]) + " ";

        if (debug) System.out.println("getMacAdressEth0: MacAddress: " + macAddressFromEth0);

        return macAddressFromEth0;
    }
}

/*
 * Note on String Comparison in Java:
 *
 * A common error is using == for String comparison. The == operator only checks
 * if two objects are the same instance, not if they hold the same contents.
 *
 * Incorrect:
 *   if (string1 == string2) { ... }
 *
 * Correct:
 *   if (string1.equals(string2)) { ... }
 *
 * The .equals() method compares the actual string contents.
 * Use .equalsIgnoreCase() for case-insensitive comparison.
 */
