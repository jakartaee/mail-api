/*
 * Copyright (c) 2009, 2026 Oracle and/or its affiliates. All rights reserved.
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

import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * XXX - add more tests
 */
public class ParameterListTest {

    @BeforeClass
    public static void before() {
        System.out.println("ParameterListTests");
        System.clearProperty("mail.mime.windowsfilenames");
        System.clearProperty("mail.mime.applefilenames");
    }

    /**
     * Test that backslashes are properly removed.
     */
    @Test
    public void testBackslash() throws Exception {
        System.clearProperty("mail.mime.windowsfilenames");
        ParameterList pl = new ParameterList("; filename=\"\\a\\b\\c.txt\"");
        assertEquals(pl.get("filename"), "abc.txt");
    }

    /**
     * Test that a long parameter that's been split into segments
     * is parsed correctly.
     */
    @Test
    public void testLongParse() throws Exception {
        String p0 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String p1 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        ParameterList pl = new ParameterList("; p*0=" + p0 + "; p*1=" + p1);
        assertEquals(p0 + p1, pl.get("p"));
    }

    /**
     * Test that encoded continuations without a charset are handled as
     * orphan segments, even when more than one parameter is affected.
     */
    @Test
    public void testEncodedContinuationsWithoutCharset() throws Exception {
        ParameterList parameters = new ParameterList(
                "; filename*0=report; filename*1*=.pdf"
                + "; title*0=meeting; title*1*=notes");
        assertEquals("report", parameters.get("filename"));
        assertEquals(".pdf", parameters.get("filename*1"));
        assertEquals("meeting", parameters.get("title"));
        assertEquals("notes", parameters.get("title*1"));
    }

    /**
     * Test that a long parameter that's set programmatically is split
     * into segments.
     */
    @Test
    public void testLongSet() throws Exception {
        String p0 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String p1 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        ParameterList pl = new ParameterList();
        pl.set("p", p0 + p1);
        assertEquals(p0 + p1, pl.get("p"));
        String pls = pl.toString();
        assertTrue(pls.indexOf("p*0=") >= 0);
        assertTrue(pls.indexOf("p*1=") >= 0);
    }

    /**
     * Test that a line break in a parameter value can't end the header
     * field and start a new one.
     */
    @Test
    public void testValueWithLineBreak() throws Exception {
        ParameterList pl = new ParameterList();
        pl.set("filename", "a.txt\r\nBcc: attacker@example.com");
        String[] lines = pl.toString(21).split("\r\n", -1);
        for (int i = 1; i < lines.length; i++)
            assertTrue("line " + i + " is not a continuation: " + lines[i],
                    lines[i].startsWith(" ") || lines[i].startsWith("\t"));
    }

    /**
     * Test that an RFC 2231 escape can't decode to a line break.
     */
    @Test
    public void testEncodedValueLineBreak() throws Exception {
        ParameterList pl = new ParameterList(
                "; filename*=utf-8''report%0D%0AX-Evil%3A%20yes.txt");
        assertEquals("report%0D%0AX-Evil: yes.txt", pl.get("filename"));
    }

    /**
     * Test that an RFC 2231 escape can't decode to a line break when the
     * value arrives in segments.
     */
    @Test
    public void testEncodedSegmentsLineBreak() throws Exception {
        ParameterList pl = new ParameterList(
                "; boundary*0*=utf-8''zz%0D; boundary*1*=%0A--inner");
        assertEquals("zz%0D%0A--inner", pl.get("boundary"));
    }

    /**
     * Test that the escapes a value does need are still decoded.
     */
    @Test
    public void testEncodedValueDecoded() throws Exception {
        ParameterList pl = new ParameterList("; filename*=utf-8''caf%C3%A9.txt");
        assertEquals("caf\u00e9.txt", pl.get("filename"));
    }
}
