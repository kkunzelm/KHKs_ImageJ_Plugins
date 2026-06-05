/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.microct;

import java.io.*;

/**
 * Little-endian data input stream for reading binary data in Intel byte order.
 *
 * @author kkunzelm
 */
public final class LEDataInputStream implements DataInput {

    /**
     * Embedded copyright notice.
     *
     * @noinspection UnusedDeclaration
     */
    private static final String EMBEDDED_COPYRIGHT =
            "copyright (c) 1999-2008 Roedy Green, Canadian Mind Products, http://mindprod.com";

    /**
     * Underlying DataInputStream for big-endian methods.
     *
     * @noinspection WeakerAccess
     */
    protected final DataInputStream dis;

    /**
     * Underlying InputStream for basic read operations.
     *
     * @noinspection WeakerAccess
     */
    protected final InputStream is;

    /**
     * Work array for buffering input.
     *
     * @noinspection WeakerAccess
     */
    protected final byte[] work;

    /**
     * Reads a UTF string from the input stream (static method).
     *
     * @param in stream to read UTF chars from (endian irrelevant)
     * @return string from stream
     * @throws IOException if read fails
     */
    public String readUTF(DataInput in) throws IOException {
        return DataInputStream.readUTF(in);
    }

    /**
     * Constructor.
     *
     * @param in binary input stream of little-endian data
     */
    public LEDataInputStream(InputStream in) {
        this.is = in;
        this.dis = new DataInputStream(in);
        work = new byte[8];
    }

    /**
     * Closes the stream.
     *
     * @throws IOException if close fails
     */
    public final void close() throws IOException {
        dis.close();
    }

    /**
     * Reads bytes into the specified array.
     * Note: read may return fewer bytes than requested.
     *
     * @param ba  destination byte array
     * @param off offset in buffer, not offset in file
     * @param len count of bytes to read
     * @return number of bytes actually read
     * @throws IOException if read fails
     */
    public final int read(byte ba[], int off, int len) throws IOException {
        // For efficiency, avoid one layer of wrapper
        return is.read(ba, off, len);
    }

    /**
     * Reads a one-byte boolean value.
     *
     * @return true or false
     * @throws IOException if read fails
     * @see java.io.DataInput#readBoolean()
     */
    public final boolean readBoolean() throws IOException {
        return dis.readBoolean();
    }

    /**
     * Reads a single byte.
     *
     * @return the byte read
     * @throws IOException if read fails
     * @see java.io.DataInput#readByte()
     */
    public final byte readByte() throws IOException {
        return dis.readByte();
    }

    /**
     * Reads one char in little-endian format.
     *
     * @return little-endian 16-bit unicode char from the stream
     * @throws IOException if read fails
     */
    public final char readChar() throws IOException {
        dis.readFully(work, 0, 2);
        return (char) ((work[1] & 0xff) << 8 | (work[0] & 0xff));
    }

    /**
     * Reads a double in little-endian format.
     *
     * @return little-endian IEEE double from the datastream
     * @throws IOException if read fails
     */
    public final double readDouble() throws IOException {
        return Double.longBitsToDouble(readLong());
    }

    /**
     * Reads one float in little-endian format.
     *
     * @return little-endian IEEE float from the datastream
     * @throws IOException if read fails
     */
    public final float readFloat() throws IOException {
        return Float.intBitsToFloat(readInt());
    }

    /**
     * Reads bytes until the array is filled.
     *
     * @param ba destination byte array
     * @throws IOException if read fails
     * @see java.io.DataInput#readFully(byte[])
     */
    public final void readFully(byte ba[]) throws IOException {
        dis.readFully(ba, 0, ba.length);
    }

    /**
     * Reads bytes until the specified count is satisfied.
     *
     * @param ba  destination byte array
     * @param off offset in array
     * @param len number of bytes to read
     * @throws IOException if read fails
     * @see java.io.DataInput#readFully(byte[], int, int)
     */
    public final void readFully(byte ba[], int off, int len) throws IOException {
        dis.readFully(ba, off, len);
    }

    /**
     * Reads a 32-bit int in little-endian format.
     *
     * @return little-endian binary int from the datastream
     * @throws IOException if read fails
     */
    public final int readInt() throws IOException {
        dis.readFully(work, 0, 4);
        return (work[3]) << 24
               | (work[2] & 0xff) << 16
               | (work[1] & 0xff) << 8
               | (work[0] & 0xff);
    }

    /**
     * Reads a line of text.
     *
     * @return approximate representation of the 8-bit stream as a 16-bit unicode string
     * @throws IOException if read fails
     * @noinspection deprecation
     * @deprecated This method does not properly convert bytes to characters.
     *             Use a Reader instead with a little-endian encoding.
     */
    public final String readLine() throws IOException {
        return dis.readLine();
    }

    /**
     * Reads a 64-bit long in little-endian format.
     *
     * @return little-endian binary long from the datastream
     * @throws IOException if read fails
     */
    public final long readLong() throws IOException {
        dis.readFully(work, 0, 8);
        return (long) (work[7]) << 56
               | (long) (work[6] & 0xff) << 48
               | (long) (work[5] & 0xff) << 40
               | (long) (work[4] & 0xff) << 32
               | (long) (work[3] & 0xff) << 24
               | (long) (work[2] & 0xff) << 16
               | (long) (work[1] & 0xff) << 8
               | (long) (work[0] & 0xff);
    }

    /**
     * Reads a 16-bit short in little-endian format.
     *
     * @return little-endian binary short from stream
     * @throws IOException if read fails
     */
    public final short readShort() throws IOException {
        dis.readFully(work, 0, 2);
        return (short) ((work[1] & 0xff) << 8 | (work[0] & 0xff));
    }

    /**
     * Reads a UTF counted string.
     *
     * @return string read from stream
     * @throws IOException if read fails
     */
    public final String readUTF() throws IOException {
        return dis.readUTF();
    }

    /**
     * Reads an unsigned byte.
     * Note: returns an int even though it reads a byte.
     *
     * @return unsigned byte value as int
     * @throws IOException if read fails
     * @see java.io.DataInput#readUnsignedByte()
     */
    public final int readUnsignedByte() throws IOException {
        return dis.readUnsignedByte();
    }

    /**
     * Reads an unsigned 16-bit short in little-endian format.
     * Note: returns int even though it reads a short.
     *
     * @return little-endian unsigned short as int
     * @throws IOException if read fails
     */
    public final int readUnsignedShort() throws IOException {
        dis.readFully(work, 0, 2);
        return ((work[1] & 0xff) << 8 | (work[0] & 0xff));
    }

    /**
     * Skips over bytes in the stream.
     *
     * @param n the number of bytes to be skipped
     * @return the actual number of bytes skipped
     * @throws IOException if an I/O error occurs
     */
    public final int skipBytes(int n) throws IOException {
        return dis.skipBytes(n);
    }
}
