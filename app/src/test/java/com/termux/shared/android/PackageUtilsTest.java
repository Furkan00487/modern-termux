package com.termux.shared.android;

import android.app.Application;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;

import com.termux.shared.data.DataUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;
import org.robolectric.shadows.ShadowSigningInfo;

import java.security.MessageDigest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = Build.VERSION_CODES.P, application = Application.class)
public class PackageUtilsTest {

    private static PackageInfo buildPackageInfo(String packageName) {
        PackageInfo packageInfo = new PackageInfo();
        packageInfo.packageName = packageName;
        ApplicationInfo applicationInfo = new ApplicationInfo();
        applicationInfo.packageName = packageName;
        packageInfo.applicationInfo = applicationInfo;
        return packageInfo;
    }

    private static String expectedSha256(Signature signature) throws Exception {
        return DataUtils.bytesToHex(MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()));
    }

    @Test
    public void whenApi28Plus_singleSignerViaSigningInfo_returnsSha256() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ShadowPackageManager shadowPm = Shadows.shadowOf(context.getPackageManager());

        String pkg = "com.termux.test.single";
        Signature sig = new Signature(new byte[]{0x01, 0x02, 0x03, 0x04});

        SigningInfo signingInfo = new SigningInfo();
        ShadowSigningInfo shadowSigningInfo = Shadows.shadowOf(signingInfo);
        shadowSigningInfo.setSignatures(new Signature[]{sig});

        PackageInfo packageInfo = buildPackageInfo(pkg);
        packageInfo.signingInfo = signingInfo;
        shadowPm.installPackage(packageInfo);

        assertEquals(expectedSha256(sig), PackageUtils.getSigningCertificateSHA256DigestForPackage(context, pkg));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void whenApi28Plus_keyRotationHistory_returnsNewestCertificateSha256() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ShadowPackageManager shadowPm = Shadows.shadowOf(context.getPackageManager());

        String pkg = "com.termux.test.rotated";
        Signature oldSig = new Signature(new byte[]{0x10, 0x20, 0x30});
        Signature rotatedSig = new Signature(new byte[]{0x40, 0x50, 0x60});

        SigningInfo signingInfo = new SigningInfo();
        ShadowSigningInfo shadowSigningInfo = Shadows.shadowOf(signingInfo);
        shadowSigningInfo.setSignatures(new Signature[]{rotatedSig});
        shadowSigningInfo.setPastSigningCertificates(new Signature[]{oldSig, rotatedSig});

        PackageInfo packageInfo = buildPackageInfo(pkg);
        // Keep legacy signatures at oldSig to verify API 28+ reads SigningInfo rotation history instead.
        packageInfo.signatures = new Signature[]{oldSig};
        packageInfo.signingInfo = signingInfo;
        shadowPm.installPackage(packageInfo);

        assertEquals(expectedSha256(rotatedSig), PackageUtils.getSigningCertificateSHA256DigestForPackage(context, pkg));
    }

    @Test
    public void whenApi28Plus_multipleSigners_returnsApkContentsSignerSha256() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ShadowPackageManager shadowPm = Shadows.shadowOf(context.getPackageManager());

        String pkg = "com.termux.test.multi";
        Signature classicalSig = new Signature(new byte[]{0x0A, 0x0B});
        Signature pqcSig = new Signature(new byte[]{0x0C, 0x0D});

        SigningInfo signingInfo = new SigningInfo();
        ShadowSigningInfo shadowSigningInfo = Shadows.shadowOf(signingInfo);
        shadowSigningInfo.setSignatures(new Signature[]{classicalSig, pqcSig});

        PackageInfo packageInfo = buildPackageInfo(pkg);
        packageInfo.signingInfo = signingInfo;
        shadowPm.installPackage(packageInfo);

        assertEquals(expectedSha256(pqcSig), PackageUtils.getSigningCertificateSHA256DigestForPackage(context, pkg));
    }

    @Test
    @SuppressWarnings("deprecation")
    @Config(sdk = Build.VERSION_CODES.O_MR1, application = Application.class)
    public void whenApi27Legacy_usesGetSignaturesFallback() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ShadowPackageManager shadowPm = Shadows.shadowOf(context.getPackageManager());

        String pkg = "com.termux.test.legacy";
        Signature legacySig = new Signature(new byte[]{0x7A, 0x7B, 0x7C});

        PackageInfo packageInfo = buildPackageInfo(pkg);
        packageInfo.signatures = new Signature[]{legacySig};
        shadowPm.installPackage(packageInfo);

        assertEquals(expectedSha256(legacySig), PackageUtils.getSigningCertificateSHA256DigestForPackage(context, pkg));
    }

    @Test
    public void whenPackageMissing_returnsNull() {
        Context context = RuntimeEnvironment.getApplication();
        assertNull(PackageUtils.getSigningCertificateSHA256DigestForPackage(context, "com.termux.does.not.exist"));
    }
}
