/*
 * Copyright (c) 2026 Oracle and/or its affiliates. All rights reserved.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v. 2.0, which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the
 * Eclipse Public License v. 2.0 are satisfied: GNU General Public License,
 * version 2 with the GNU Classpath Exception, which is available at
 * https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 */

package jakarta.mail.internet;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;

/**
 * Test the CR/LF check that mail.mime.encodeeol.strict turns on, across the
 * buffer boundary of checkAscii(InputStream, int, boolean).
 */
public class EncodeEolStrictTest {

    /** The size of a single read in checkAscii. */
    private static final int BLOCK = 4096;

    private static final int LINE = 30;        // 28 characters plus CRLF

    @BeforeClass
    public static void before() {
        System.setProperty("mail.mime.encodeeol.strict", "true");
    }

    @AfterClass
    public static void after() {
        System.clearProperty("mail.mime.encodeeol.strict");
    }

    /**
     * Short CRLF terminated lines, aligned so that one CR lands exactly on
     * <code>crOffset</code> and its LF on the byte after it.
     */
    private static byte[] lines(int size, int crOffset) {
        byte[] b = new byte[size];
        Arrays.fill(b, (byte) 'a');
        for (int i = crOffset % LINE; i + 1 < size; i += LINE) {
            b[i] = '\r';
            b[i + 1] = '\n';
        }
        return b;
    }

    private static int fromStream(byte[] b) {
        return MimeUtility.checkAscii(
                new ByteArrayInputStream(b), MimeUtility.ALL, true);
    }

    private static int fromOutputStream(byte[] b) throws IOException {
        AsciiOutputStream aos = new AsciiOutputStream(true, true);
        try {
            aos.write(b);
        } catch (EOFException ex) {
            // thrown to stop early once the answer is known
        }
        return aos.getAscii();
    }

    /**
     * A CRLF split over two reads is still a CRLF.
     */
    @Test
    public void testCrLfAcrossBufferBoundary() throws Exception {
        byte[] b = lines(3 * BLOCK, BLOCK - 1);
        assertEquals(MimeUtility.ALL_ASCII, fromStream(b));
    }

    /**
     * A CR at the end of a read with no LF after it is a bad line ending.
     */
    @Test
    public void testBareCrAtBufferBoundary() throws Exception {
        byte[] b = lines(3 * BLOCK, BLOCK - 1);
        b[BLOCK] = 'a';        // drop the LF, leaving a bare CR at BLOCK - 1
        assertEquals(MimeUtility.MOSTLY_NONASCII, fromStream(b));
    }

    /**
     * The same, one buffer further in.
     */
    @Test
    public void testBareCrAtLaterBufferBoundary() throws Exception {
        byte[] b = lines(3 * BLOCK, 2 * BLOCK - 1);
        b[2 * BLOCK] = 'a';
        assertEquals(MimeUtility.MOSTLY_NONASCII, fromStream(b));
    }

    /**
     * Reading the data and writing it must give the same verdict, since
     * getEncoding picks between the two depending on how the content was
     * supplied.
     */
    @Test
    public void testStreamAndOutputStreamAgree() throws Exception {
        byte[] good = lines(3 * BLOCK, BLOCK - 1);
        assertEquals(fromOutputStream(good), fromStream(good));

        byte[] bad = lines(3 * BLOCK, BLOCK - 1);
        bad[BLOCK] = 'a';
        assertEquals(fromOutputStream(bad), fromStream(bad));
    }
}
