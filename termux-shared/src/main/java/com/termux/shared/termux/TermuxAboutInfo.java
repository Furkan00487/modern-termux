package com.termux.shared.termux;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Immutable snapshot of Modern Termux application, build, security, and device information
 * displayed in the About screens and included in diagnostic reports.
 */
public final class TermuxAboutInfo {

    @NonNull
    public final String variantName;
    @NonNull
    public final String versionName;
    @NonNull
    public final String versionCode;
    @NonNull
    public final String packageName;
    @NonNull
    public final String packageVariant;
    @NonNull
    public final String packageManager;
    @NonNull
    public final String uid;
    @NonNull
    public final String targetSdk;
    public final boolean debuggable;
    @NonNull
    public final String apkRelease;
    @NonNull
    public final String signingSha256;
    @NonNull
    public final String seContext;
    @NonNull
    public final String deviceModel;
    @NonNull
    public final String androidVersion;
    @Nullable
    public final String securityPatch;
    @NonNull
    public final String abiList;
    @NonNull
    public final String primaryAbi;
    @Nullable
    public final String filesDirWarning;
    @NonNull
    public final String markdownReport;

    public TermuxAboutInfo(
        @NonNull String variantName,
        @NonNull String versionName,
        @NonNull String versionCode,
        @NonNull String packageName,
        @NonNull String packageVariant,
        @NonNull String packageManager,
        @NonNull String uid,
        @NonNull String targetSdk,
        boolean debuggable,
        @NonNull String apkRelease,
        @NonNull String signingSha256,
        @NonNull String seContext,
        @NonNull String deviceModel,
        @NonNull String androidVersion,
        @Nullable String securityPatch,
        @NonNull String abiList,
        @NonNull String primaryAbi,
        @Nullable String filesDirWarning,
        @NonNull String markdownReport
    ) {
        this.variantName = Objects.requireNonNull(variantName, "variantName");
        this.versionName = Objects.requireNonNull(versionName, "versionName");
        this.versionCode = Objects.requireNonNull(versionCode, "versionCode");
        this.packageName = Objects.requireNonNull(packageName, "packageName");
        this.packageVariant = Objects.requireNonNull(packageVariant, "packageVariant");
        this.packageManager = Objects.requireNonNull(packageManager, "packageManager");
        this.uid = Objects.requireNonNull(uid, "uid");
        this.targetSdk = Objects.requireNonNull(targetSdk, "targetSdk");
        this.debuggable = debuggable;
        this.apkRelease = Objects.requireNonNull(apkRelease, "apkRelease");
        this.signingSha256 = Objects.requireNonNull(signingSha256, "signingSha256");
        this.seContext = Objects.requireNonNull(seContext, "seContext");
        this.deviceModel = Objects.requireNonNull(deviceModel, "deviceModel");
        this.androidVersion = Objects.requireNonNull(androidVersion, "androidVersion");
        this.securityPatch = securityPatch;
        this.abiList = Objects.requireNonNull(abiList, "abiList");
        this.primaryAbi = Objects.requireNonNull(primaryAbi, "primaryAbi");
        this.filesDirWarning = filesDirWarning;
        this.markdownReport = Objects.requireNonNull(markdownReport, "markdownReport");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TermuxAboutInfo)) return false;
        TermuxAboutInfo that = (TermuxAboutInfo) o;
        return debuggable == that.debuggable
            && variantName.equals(that.variantName)
            && versionName.equals(that.versionName)
            && versionCode.equals(that.versionCode)
            && packageName.equals(that.packageName)
            && packageVariant.equals(that.packageVariant)
            && packageManager.equals(that.packageManager)
            && uid.equals(that.uid)
            && targetSdk.equals(that.targetSdk)
            && apkRelease.equals(that.apkRelease)
            && signingSha256.equals(that.signingSha256)
            && seContext.equals(that.seContext)
            && deviceModel.equals(that.deviceModel)
            && androidVersion.equals(that.androidVersion)
            && Objects.equals(securityPatch, that.securityPatch)
            && abiList.equals(that.abiList)
            && primaryAbi.equals(that.primaryAbi)
            && Objects.equals(filesDirWarning, that.filesDirWarning)
            && markdownReport.equals(that.markdownReport);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            variantName,
            versionName,
            versionCode,
            packageName,
            packageVariant,
            packageManager,
            uid,
            targetSdk,
            debuggable,
            apkRelease,
            signingSha256,
            seContext,
            deviceModel,
            androidVersion,
            securityPatch,
            abiList,
            primaryAbi,
            filesDirWarning,
            markdownReport
        );
    }

    @NonNull
    @Override
    public String toString() {
        return "TermuxAboutInfo{"
            + "variantName='" + variantName + '\''
            + ", versionName='" + versionName + '\''
            + ", versionCode='" + versionCode + '\''
            + ", packageName='" + packageName + '\''
            + ", packageVariant='" + packageVariant + '\''
            + ", packageManager='" + packageManager + '\''
            + ", uid='" + uid + '\''
            + ", targetSdk='" + targetSdk + '\''
            + ", debuggable=" + debuggable
            + ", apkRelease='" + apkRelease + '\''
            + ", signingSha256='" + signingSha256 + '\''
            + ", seContext='" + seContext + '\''
            + ", deviceModel='" + deviceModel + '\''
            + ", androidVersion='" + androidVersion + '\''
            + ", securityPatch='" + securityPatch + '\''
            + ", abiList='" + abiList + '\''
            + ", primaryAbi='" + primaryAbi + '\''
            + ", filesDirWarning='" + filesDirWarning + '\''
            + ", markdownReportLength=" + markdownReport.length()
            + '}';
    }
}
