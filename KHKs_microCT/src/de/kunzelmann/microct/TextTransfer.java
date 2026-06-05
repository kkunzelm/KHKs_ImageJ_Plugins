/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.ClipboardOwner;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.Toolkit;
import java.io.*;

/**
 * Utility class for clipboard text operations.
 * Implements ClipboardOwner to manage clipboard content ownership.
 */
public final class TextTransfer implements ClipboardOwner {

    /**
     * Main method demonstrating clipboard operations.
     *
     * @param aArguments command line arguments (not used)
     */
    public static void main(String... aArguments) {
        TextTransfer textTransfer = new TextTransfer();

        // Display current clipboard contents
        System.out.println("Clipboard contains:" + textTransfer.getClipboardContents());

        // Change the contents and then re-display
        textTransfer.setClipboardContents("blah, blah, blah");
        System.out.println("Clipboard contains:" + textTransfer.getClipboardContents());
    }

    /**
     * Empty implementation of the ClipboardOwner interface.
     *
     * @param aClipboard the clipboard that is no longer owned
     * @param aContents  the contents which this owner had placed on the clipboard
     */
    public void lostOwnership(Clipboard aClipboard, Transferable aContents) {
        // No action required
    }

    /**
     * Places a String on the clipboard and makes this class the owner of the clipboard contents.
     *
     * @param aString the string to place on the clipboard
     */
    public void setClipboardContents(String aString) {
        StringSelection stringSelection = new StringSelection(aString);
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(stringSelection, this);
    }

    /**
     * Gets the String residing on the clipboard.
     *
     * @return any text found on the clipboard; if none found, returns an empty String
     */
    public String getClipboardContents() {
        String result = "";
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        // Note: the Object parameter of getContents is not currently used
        Transferable contents = clipboard.getContents(null);
        boolean hasTransferableText =
            (contents != null) &&
            contents.isDataFlavorSupported(DataFlavor.stringFlavor);
        if (hasTransferableText) {
            try {
                result = (String) contents.getTransferData(DataFlavor.stringFlavor);
            } catch (UnsupportedFlavorException ex) {
                // Highly unlikely since we are using a standard DataFlavor
                System.out.println(ex);
                ex.printStackTrace();
            } catch (IOException ex) {
                System.out.println(ex);
                ex.printStackTrace();
            }
        }
        return result;
    }
}
