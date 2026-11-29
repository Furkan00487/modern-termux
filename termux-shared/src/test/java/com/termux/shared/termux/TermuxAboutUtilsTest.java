package com.termux.shared.termux;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TermuxAboutUtilsTest {

    @Test
    public void testTermuxAboutInfoFieldsAndEquality() {
        TermuxAboutInfo info = new TermuxAboutInfo(
            "Modern Termux",
            "0.125.5",
            "146",
            "com.termux",
            "apt-android-7",
            "apt",
            "10234",
            "28",
            true,
            "GitHub",
            "ABCDEF",
            "u:r:untrusted_app:s0",
            "Samsung SM-A256E",
            "Android 14 (API 34)",
            "2026-11-01",
            "arm64-v8a, armeabi-v7a",
            "arm64-v8a",
            null,
            "## Report"
        );

        assertEquals("Modern Termux", info.variantName);
        assertEquals("0.125.5", info.versionName);
        assertEquals("146", info.versionCode);
        assertEquals("com.termux", info.packageName);
        assertEquals("apt-android-7", info.packageVariant);
        assertEquals("apt", info.packageManager);
        assertEquals("10234", info.uid);
        assertEquals("28", info.targetSdk);
        assertTrue(info.debuggable);
        assertEquals("GitHub", info.apkRelease);
        assertEquals("ABCDEF", info.signingSha256);
        assertEquals("u:r:untrusted_app:s0", info.seContext);
        assertEquals("Samsung SM-A256E", info.deviceModel);
        assertEquals("Android 14 (API 34)", info.androidVersion);
        assertEquals("2026-11-01", info.securityPatch);
        assertEquals("arm64-v8a, armeabi-v7a", info.abiList);
        assertEquals("arm64-v8a", info.primaryAbi);
        assertNull(info.filesDirWarning);
        assertEquals("## Report", info.markdownReport);

        TermuxAboutInfo equalCopy = new TermuxAboutInfo(
            "Modern Termux",
            "0.125.5",
            "146",
            "com.termux",
            "apt-android-7",
            "apt",
            "10234",
            "28",
            true,
            "GitHub",
            "ABCDEF",
            "u:r:untrusted_app:s0",
            "Samsung SM-A256E",
            "Android 14 (API 34)",
            "2026-11-01",
            "arm64-v8a, armeabi-v7a",
            "arm64-v8a",
            null,
            "## Report"
        );
        TermuxAboutInfo different = new TermuxAboutInfo(
            "Modern Termux",
            "0.125.5",
            "146",
            "com.termux",
            "apt-android-7",
            "apt",
            "10234",
            "28",
            false,
            "GitHub",
            "ABCDEF",
            "u:r:untrusted_app:s0",
            "Samsung SM-A256E",
            "Android 14 (API 34)",
            null,
            "arm64-v8a, armeabi-v7a",
            "arm64-v8a",
            "not accessible",
            "## Report"
        );

        assertEquals(info, equalCopy);
        assertEquals(info.hashCode(), equalCopy.hashCode());
        assertNotEquals(info, different);
        assertFalse(different.debuggable);
        assertNull(different.securityPatch);
        assertEquals("not accessible", different.filesDirWarning);
        assertTrue(info.toString().contains("Modern Termux"));
    }

    @Test
    public void testFormatDeviceModelHandlesManufacturerPrefixAndFallbacks() {
        assertEquals(
            "Samsung SM-A256E",
            TermuxUtils.formatDeviceModel("samsung", "Samsung SM-A256E", "a25x", "Android")
        );
        assertEquals(
            "Google Pixel 9",
            TermuxUtils.formatDeviceModel("Google", "Pixel 9", "tokay", "Android")
        );
        assertEquals(
            "Smart TV Pro",
            TermuxUtils.formatDeviceModel("", "  Smart TV Pro  ", "g10", "Android TV")
        );
        assertEquals(
            "g10",
            TermuxUtils.formatDeviceModel(null, "   ", "g10", "Android TV")
        );
        assertEquals(
            "Android TV",
            TermuxUtils.formatDeviceModel(null, "", "  ", "Android TV")
        );
        assertEquals(
            "Android",
            TermuxUtils.formatDeviceModel("", null, null, "Android")
        );
    }

    @Test
    public void testBuildAboutMarkdownReportCombinesSectionsAndHandlesAllNullFallback() {
        String combined = TermuxUtils.buildAboutMarkdownReport(
            "## App",
            "## Device",
            "## Links",
            "0.125.5",
            "146"
        );
        assertEquals("## App\n\n## Device\n\n## Links", combined);

        String fallback = TermuxUtils.buildAboutMarkdownReport(null, null, null, "0.125.5", "146");
        assertEquals(TermuxConstants.MODERN_TERMUX_VARIANT_NAME + " v0.125.5 (146)", fallback);
    }

    @Test
    public void testJoinStrings() {
        assertEquals("", TermuxUtils.joinStrings(", ", Collections.emptyList()));
        assertEquals("arm64-v8a", TermuxUtils.joinStrings(", ", Collections.singletonList("arm64-v8a")));
        assertEquals("arm64-v8a, armeabi-v7a, armeabi", TermuxUtils.joinStrings(", ", Arrays.asList("arm64-v8a", "armeabi-v7a", "armeabi")));
    }
}
