package com.termux.shared.webkit;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TermuxWebViewHelperTest {

    @Test
    public void testIsHttpOrHttpsUrlAcceptsValidSchemes() {
        assertTrue(TermuxWebViewHelper.isHttpOrHttpsUrl("http://example.com"));
        assertTrue(TermuxWebViewHelper.isHttpOrHttpsUrl("https://termux.dev/docs"));
        assertTrue(TermuxWebViewHelper.isHttpOrHttpsUrl("HTTP://EXAMPLE.COM/path?a=1"));
        assertTrue(TermuxWebViewHelper.isHttpOrHttpsUrl("HTTPS://GITHUB.COM/Furkan00487/modern-termux"));
        assertTrue(TermuxWebViewHelper.isHttpOrHttpsUrl("  https://termux.dev/docs  "));
        assertTrue(TermuxWebViewHelper.isHttpOrHttpsUrl("\thttp://localhost:8080\n"));
    }

    @Test
    public void testIsHttpOrHttpsUrlRejectsInvalidEmptyAndUnsafeSchemes() {
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl(null));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl(""));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("   "));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("http://"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("https://"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("  http://   "));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("  https://  "));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("mailto:user@example.com"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("javascript:alert(1)"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("file:///etc/hosts"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("content://com.termux/doc"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("intent://scan/#Intent;end"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("ftp://example.com/archive.tar.gz"));
        assertFalse(TermuxWebViewHelper.isHttpOrHttpsUrl("httpsx://example.com"));
    }

    @Test
    public void testExtractHostLabel() {
        assertEquals("termux.dev", TermuxWebViewHelper.extractHostLabel("https://termux.dev/docs"));
        assertEquals("github.com", TermuxWebViewHelper.extractHostLabel("  https://github.com/Furkan00487/modern-termux  "));
        assertEquals("localhost", TermuxWebViewHelper.extractHostLabel("http://localhost:8080/path"));
        assertEquals("[::1]", TermuxWebViewHelper.extractHostLabel("http://[::1]:8080/"));
        assertEquals("mailto:user@example.com", TermuxWebViewHelper.extractHostLabel("mailto:user@example.com"));
        assertEquals("not a valid uri", TermuxWebViewHelper.extractHostLabel("  not a valid uri  "));
        assertEquals("", TermuxWebViewHelper.extractHostLabel(null));
        assertEquals("", TermuxWebViewHelper.extractHostLabel(""));
        assertEquals("", TermuxWebViewHelper.extractHostLabel("   "));
    }
}
