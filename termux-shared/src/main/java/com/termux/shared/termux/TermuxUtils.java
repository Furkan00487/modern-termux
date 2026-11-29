package com.termux.shared.termux;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.termux.shared.R;
import com.termux.shared.android.AndroidUtils;
import com.termux.shared.android.SELinuxUtils;
import com.termux.shared.data.DataUtils;
import com.termux.shared.file.FileUtils;
import com.termux.shared.reflection.ReflectionUtils;
import com.termux.shared.shell.command.runner.app.AppShell;
import com.termux.shared.termux.file.TermuxFileUtils;
import com.termux.shared.logger.Logger;
import com.termux.shared.markdown.MarkdownUtils;
import com.termux.shared.shell.command.ExecutionCommand;
import com.termux.shared.errors.Error;
import com.termux.shared.android.PackageUtils;
import com.termux.shared.termux.TermuxConstants.TERMUX_APP;
import com.termux.shared.termux.shell.command.environment.TermuxShellEnvironment;

import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public class TermuxUtils {

    /**
     * Immutable representation of a public Modern Termux repository entry.
     */
    public static final class ModernTermuxRepo {
        @NonNull
        public final String name;
        @NonNull
        public final String url;

        public ModernTermuxRepo(@NonNull String name, @NonNull String url) {
            this.name = Objects.requireNonNull(name, "name");
            this.url = Objects.requireNonNull(url, "url");
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModernTermuxRepo)) return false;
            ModernTermuxRepo that = (ModernTermuxRepo) o;
            return name.equals(that.name) && url.equals(that.url);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, url);
        }

        @NonNull
        @Override
        public String toString() {
            return "ModernTermuxRepo{name='" + name + "', url='" + url + "'}";
        }
    }

    private static final List<ModernTermuxRepo> PUBLIC_MODERN_TERMUX_REPOS = Collections.unmodifiableList(Arrays.asList(
        new ModernTermuxRepo(TermuxConstants.MODERN_TERMUX_STANDARD_APP_NAME, TermuxConstants.MODERN_TERMUX_STANDARD_GITHUB_REPO_URL),
        new ModernTermuxRepo(TermuxConstants.MODERN_TERMUX_ADVANCED_APP_NAME, TermuxConstants.MODERN_TERMUX_ADVANCED_GITHUB_REPO_URL),
        new ModernTermuxRepo(TermuxConstants.MODERN_TERMUX_TV_APP_NAME, TermuxConstants.MODERN_TERMUX_TV_GITHUB_REPO_URL),
        new ModernTermuxRepo(TermuxConstants.MODERN_TERMUX_MOTD_APP_NAME, TermuxConstants.MODERN_TERMUX_MOTD_GITHUB_REPO_URL)
    ));

    /** The modes used by {@link #getAppInfoMarkdownString(Context, AppInfoMode, String)}. */
    public enum AppInfoMode {
        /** Get info for Termux app only. */
        TERMUX_PACKAGE,
        /** Get info for Termux app and plugin app if context is of plugin app. */
        TERMUX_AND_PLUGIN_PACKAGE,
        /** Get info for Termux app and its plugins listed in {@link TermuxConstants#TERMUX_PLUGIN_APP_PACKAGE_NAMES_LIST}. */
        TERMUX_AND_PLUGIN_PACKAGES,
        /* Get info for all the Termux app plugins listed in {@link TermuxConstants#TERMUX_PLUGIN_APP_PACKAGE_NAMES_LIST}. */
        TERMUX_PLUGIN_PACKAGES,
        /* Get info for Termux app and the calling package that called a Termux API. */
        TERMUX_AND_CALLING_PACKAGE,
    }

    private static final String LOG_TAG = "TermuxUtils";

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_PACKAGE_NAME} package with the
     * {@link Context#CONTEXT_RESTRICTED} flag.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxPackageContext(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_PACKAGE_NAME);
    }

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_PACKAGE_NAME} package with the
     * {@link Context#CONTEXT_INCLUDE_CODE} flag.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxPackageContextWithCode(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_PACKAGE_NAME, Context.CONTEXT_INCLUDE_CODE);
    }

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_API_PACKAGE_NAME} package.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxAPIPackageContext(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_API_PACKAGE_NAME);
    }

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_BOOT_PACKAGE_NAME} package.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxBootPackageContext(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_BOOT_PACKAGE_NAME);
    }

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_FLOAT_PACKAGE_NAME} package.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxFloatPackageContext(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_FLOAT_PACKAGE_NAME);
    }

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_STYLING_PACKAGE_NAME} package.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxStylingPackageContext(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_STYLING_PACKAGE_NAME);
    }

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_TASKER_PACKAGE_NAME} package.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxTaskerPackageContext(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_TASKER_PACKAGE_NAME);
    }

    /**
     * Get the {@link Context} for {@link TermuxConstants#TERMUX_WIDGET_PACKAGE_NAME} package.
     *
     * @param context The {@link Context} to use to get the {@link Context} of the package.
     * @return Returns the {@link Context}. This will {@code null} if an exception is raised.
     */
    public static Context getTermuxWidgetPackageContext(@NonNull Context context) {
        return PackageUtils.getContextForPackage(context, TermuxConstants.TERMUX_WIDGET_PACKAGE_NAME);
    }

    /** Wrapper for {@link PackageUtils#getContextForPackageOrExitApp(Context, String, boolean, String)}. */
    public static Context getContextForPackageOrExitApp(@NonNull Context context, String packageName,
                                                        final boolean exitAppOnError) {
        return PackageUtils.getContextForPackageOrExitApp(context, packageName, exitAppOnError, TermuxConstants.TERMUX_GITHUB_REPO_URL);
    }

    /**
     * Check if Termux app is installed and enabled. This can be used by external apps that don't
     * share `sharedUserId` with the Termux app.
     *
     * If your third-party app is targeting sdk `30` (android `11`), then it needs to add `com.termux`
     * package to the `queries` element or request `QUERY_ALL_PACKAGES` permission in its
     * `AndroidManifest.xml`. Otherwise it will get `PackageSetting{...... com.termux/......} BLOCKED`
     * errors in `logcat` and `RUN_COMMAND` won't work.
     * Check [package-visibility](https://developer.android.com/training/basics/intents/package-visibility#package-name),
     * `QUERY_ALL_PACKAGES` [googleplay policy](https://support.google.com/googleplay/android-developer/answer/10158779
     * and this [article](https://medium.com/androiddevelopers/working-with-package-visibility-dc252829de2d) for more info.
     *
     * {@code
     * <manifest
     *     <queries>
     *         <package android:name="com.termux" />
     *    </queries>
     * </manifest>
     * }
     *
     * @param context The context for operations.
     * @return Returns {@code errmsg} if {@link TermuxConstants#TERMUX_PACKAGE_NAME} is not installed
     * or disabled, otherwise {@code null}.
     */
    public static String isTermuxAppInstalled(@NonNull final Context context) {
        return PackageUtils.isAppInstalled(context, TermuxConstants.TERMUX_APP_NAME, TermuxConstants.TERMUX_PACKAGE_NAME);
    }

    /**
     * Check if Termux:API app is installed and enabled. This can be used by external apps that don't
     * share `sharedUserId` with the Termux:API app.
     *
     * @param context The context for operations.
     * @return Returns {@code errmsg} if {@link TermuxConstants#TERMUX_API_PACKAGE_NAME} is not installed
     * or disabled, otherwise {@code null}.
     */
    public static String isTermuxAPIAppInstalled(@NonNull final Context context) {
        return PackageUtils.isAppInstalled(context, TermuxConstants.TERMUX_API_APP_NAME, TermuxConstants.TERMUX_API_PACKAGE_NAME);
    }

    /**
     * Check if Termux app is installed and accessible. This can only be used by apps that share
     * `sharedUserId` with the Termux app.
     *
     * This is done by checking if first checking if app is installed and enabled and then if
     * {@code currentPackageContext} can be used to get the {@link Context} of the app with
     * {@link TermuxConstants#TERMUX_PACKAGE_NAME} and then if
     * {@link TermuxConstants#TERMUX_PREFIX_DIR_PATH} exists and has
     * {@link FileUtils#APP_WORKING_DIRECTORY_PERMISSIONS} permissions. The directory will not
     * be automatically created and neither the missing permissions automatically set.
     *
     * @param currentPackageContext The context of current package.
     * @return Returns {@code errmsg} if failed to get termux package {@link Context} or
     * {@link TermuxConstants#TERMUX_PREFIX_DIR_PATH} is accessible, otherwise {@code null}.
     */
    public static String isTermuxAppAccessible(@NonNull final Context currentPackageContext) {
        String errmsg = isTermuxAppInstalled(currentPackageContext);
        if (errmsg == null) {
            Context termuxPackageContext = TermuxUtils.getTermuxPackageContext(currentPackageContext);
            // If failed to get Termux app package context
            if (termuxPackageContext == null)
                errmsg = currentPackageContext.getString(R.string.error_termux_app_package_context_not_accessible);

            if (errmsg == null) {
                // If TermuxConstants.TERMUX_PREFIX_DIR_PATH is not a directory or does not have required permissions
                Error error = TermuxFileUtils.isTermuxPrefixDirectoryAccessible(false, false);
                if (error != null)
                    errmsg = currentPackageContext.getString(R.string.error_termux_prefix_dir_path_not_accessible,
                        PackageUtils.getAppNameForPackage(currentPackageContext));
            }
        }

        if (errmsg != null)
            return errmsg + " " + currentPackageContext.getString(R.string.msg_termux_app_required_by_app,
                PackageUtils.getAppNameForPackage(currentPackageContext));
        else
            return null;
    }



    /**
     * Get a field value from the {@link TERMUX_APP#BUILD_CONFIG_CLASS_NAME} class of the Termux app
     * APK installed on the device.
     * This can only be used by apps that share `sharedUserId` with the Termux app.
     *
     * This is a wrapper for {@link #getTermuxAppAPKClassField(Context, String, String)}.
     *
     * @param currentPackageContext The context of current package.
     * @param fieldName The name of the field to get.
     * @return Returns the field value, otherwise {@code null} if an exception was raised or failed
     * to get termux app package context.
     */
    public static Object getTermuxAppAPKBuildConfigClassField(@NonNull Context currentPackageContext,
                                                              @NonNull String fieldName) {
        return getTermuxAppAPKClassField(currentPackageContext, TERMUX_APP.BUILD_CONFIG_CLASS_NAME, fieldName);
    }

    /**
     * Get a field value from a class of the Termux app APK installed on the device.
     * This can only be used by apps that share `sharedUserId` with the Termux app.
     *
     * This is done by getting first getting termux app package context and then getting in class
     * loader (instead of current app's) that contains termux app class info, and then using that to
     * load the required class and then getting required field from it.
     *
     * Note that the value returned is from the APK file and not the current value loaded in Termux
     * app process, so only default values will be returned.
     *
     * Trying to access {@code null} fields will result in {@link NoSuchFieldException}.
     *
     * @param currentPackageContext The context of current package.
     * @param clazzName The name of the class from which to get the field.
     * @param fieldName The name of the field to get.
     * @return Returns the field value, otherwise {@code null} if an exception was raised or failed
     * to get termux app package context.
     */
    public static Object getTermuxAppAPKClassField(@NonNull Context currentPackageContext,
                                                   @NonNull String clazzName, @NonNull String fieldName) {
        try {
            Context termuxPackageContext = TermuxUtils.getTermuxPackageContextWithCode(currentPackageContext);
            if (termuxPackageContext == null)
                return null;

            Class<?> clazz = termuxPackageContext.getClassLoader().loadClass(clazzName);
            return ReflectionUtils.invokeField(clazz, fieldName, null).value;
        } catch (Exception e) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Failed to get \"" + fieldName + "\" value from \"" + clazzName + "\" class", e);
            return null;
        }
    }



    /** Returns {@code true} if {@link Uri} has `package:` scheme for {@link TermuxConstants#TERMUX_PACKAGE_NAME} or its sub plugin package. */
    public static boolean isUriDataForTermuxOrPluginPackage(@NonNull Uri data) {
        return data.toString().equals("package:" + TermuxConstants.TERMUX_PACKAGE_NAME) ||
            data.toString().startsWith("package:" + TermuxConstants.TERMUX_PACKAGE_NAME + ".");
    }

    /** Returns {@code true} if {@link Uri} has `package:` scheme for {@link TermuxConstants#TERMUX_PACKAGE_NAME} sub plugin package. */
    public static boolean isUriDataForTermuxPluginPackage(@NonNull Uri data) {
        return data.toString().startsWith("package:" + TermuxConstants.TERMUX_PACKAGE_NAME + ".");
    }

    /**
     * Send the {@link TermuxConstants#BROADCAST_TERMUX_OPENED} broadcast to notify apps that Termux
     * app has been opened.
     *
     * @param context The Context to send the broadcast.
     */
    public static void sendTermuxOpenedBroadcast(@NonNull Context context) {
        Intent broadcast = new Intent(TermuxConstants.BROADCAST_TERMUX_OPENED);
        List<ResolveInfo> matches = context.getPackageManager().queryBroadcastReceivers(broadcast, 0);

        // send broadcast to registered Termux receivers
        // this technique is needed to work around broadcast changes that Oreo introduced
        for (ResolveInfo info : matches) {
            Intent explicitBroadcast = new Intent(broadcast);
            ComponentName cname = new ComponentName(info.activityInfo.applicationInfo.packageName,
                info.activityInfo.name);
            explicitBroadcast.setComponent(cname);
            context.sendBroadcast(explicitBroadcast);
        }
    }



    /**
     * Wrapper for {@link #getAppInfoMarkdownString(Context, AppInfoMode, String)}.
     *
     * @param currentPackageContext The context of current package.
     * @param appInfoMode The {@link AppInfoMode} to decide the app info required.
     * @return Returns the markdown {@link String}.
     */
    public static String getAppInfoMarkdownString(final Context currentPackageContext, final AppInfoMode appInfoMode) {
        return getAppInfoMarkdownString(currentPackageContext, appInfoMode, null);
    }

    /**
     * Get a markdown {@link String} for the apps info of termux app, its installed plugin apps or
     * external apps that called a Termux API depending on {@link AppInfoMode} passed.
     *
     * Also check {@link PackageUtils#isAppInstalled(Context, String, String) if targetting targeting
     * sdk `30` (android `11`) since {@link PackageManager.NameNotFoundException} may be thrown while
     * getting info of {@code callingPackageName} app.
     *
     * @param currentPackageContext The context of current package.
     * @param appInfoMode The {@link AppInfoMode} to decide the app info required.
     * @param callingPackageName The optional package name for a plugin or external app.
     * @return Returns the markdown {@link String}.
     */
    public static String getAppInfoMarkdownString(final Context currentPackageContext, final AppInfoMode appInfoMode, @Nullable String callingPackageName) {
        if (appInfoMode == null) return null;

        StringBuilder appInfo = new StringBuilder();
        switch (appInfoMode) {
            case TERMUX_PACKAGE:
                return getAppInfoMarkdownString(currentPackageContext, false);

            case TERMUX_AND_PLUGIN_PACKAGE:
                return getAppInfoMarkdownString(currentPackageContext, true);

            case TERMUX_AND_PLUGIN_PACKAGES:
                appInfo.append(TermuxUtils.getAppInfoMarkdownString(currentPackageContext, false));

                String termuxPluginAppsInfo =  TermuxUtils.getTermuxPluginAppsInfoMarkdownString(currentPackageContext);
                if (termuxPluginAppsInfo != null)
                    appInfo.append("\n\n").append(termuxPluginAppsInfo);
                return appInfo.toString();

            case TERMUX_PLUGIN_PACKAGES:
                return TermuxUtils.getTermuxPluginAppsInfoMarkdownString(currentPackageContext);

            case TERMUX_AND_CALLING_PACKAGE:
                appInfo.append(TermuxUtils.getAppInfoMarkdownString(currentPackageContext, false));
                if (!DataUtils.isNullOrEmpty(callingPackageName)) {
                    String callingPackageAppInfo = null;
                    if (TermuxConstants.TERMUX_PLUGIN_APP_PACKAGE_NAMES_LIST.contains(callingPackageName)) {
                        Context termuxPluginAppContext = PackageUtils.getContextForPackage(currentPackageContext, callingPackageName);
                        if (termuxPluginAppContext != null)
                            appInfo.append(getAppInfoMarkdownString(termuxPluginAppContext, false));
                        else
                            callingPackageAppInfo = AndroidUtils.getAppInfoMarkdownString(currentPackageContext, callingPackageName);
                    } else {
                        callingPackageAppInfo = AndroidUtils.getAppInfoMarkdownString(currentPackageContext, callingPackageName);
                    }

                    if (callingPackageAppInfo != null) {
                        ApplicationInfo applicationInfo = PackageUtils.getApplicationInfoForPackage(currentPackageContext, callingPackageName);
                        if (applicationInfo != null) {
                            appInfo.append("\n\n## ").append(PackageUtils.getAppNameForPackage(currentPackageContext, applicationInfo)).append(" App Info\n");
                            appInfo.append(callingPackageAppInfo);
                            appInfo.append("\n##\n");
                        }
                    }
                }
                return appInfo.toString();

            default:
                return null;
        }

    }

    /**
     * Get a markdown {@link String} for the apps info of all/any termux plugin apps installed.
     *
     * @param currentPackageContext The context of current package.
     * @return Returns the markdown {@link String}.
     */
    public static String getTermuxPluginAppsInfoMarkdownString(final Context currentPackageContext) {
        if (currentPackageContext == null) return "null";

        StringBuilder markdownString = new StringBuilder();

        List<String> termuxPluginAppPackageNamesList = TermuxConstants.TERMUX_PLUGIN_APP_PACKAGE_NAMES_LIST;

        if (termuxPluginAppPackageNamesList != null) {
            for (int i = 0; i < termuxPluginAppPackageNamesList.size(); i++) {
                String termuxPluginAppPackageName = termuxPluginAppPackageNamesList.get(i);
                Context termuxPluginAppContext = PackageUtils.getContextForPackage(currentPackageContext, termuxPluginAppPackageName);
                // If the package context for the plugin app is not null, then assume its installed and get its info
                if (termuxPluginAppContext != null) {
                    if (i != 0)
                        markdownString.append("\n\n");
                    markdownString.append(getAppInfoMarkdownString(termuxPluginAppContext, false));
                }
            }
        }

        if (markdownString.toString().isEmpty())
            return null;

        return markdownString.toString();
    }

    /**
     * Get a markdown {@link String} for the app info. If the {@code context} passed is different
     * from the {@link TermuxConstants#TERMUX_PACKAGE_NAME} package context, then this function
     * must have been called by a different package like a plugin, so we return info for both packages
     * if {@code returnTermuxPackageInfoToo} is {@code true}.
     *
     * @param currentPackageContext The context of current package.
     * @param returnTermuxPackageInfoToo If set to {@code true}, then will return info of the
     * {@link TermuxConstants#TERMUX_PACKAGE_NAME} package as well if its different from current package.
     * @return Returns the markdown {@link String}.
     */
    public static String getAppInfoMarkdownString(final Context currentPackageContext, final boolean returnTermuxPackageInfoToo) {
        if (currentPackageContext == null) return "null";

        StringBuilder markdownString = new StringBuilder();

        Context termuxPackageContext = getTermuxPackageContext(currentPackageContext);

        String termuxPackageName = null;
        String termuxAppName = null;
        if (termuxPackageContext != null) {
            termuxPackageName = PackageUtils.getPackageNameForPackage(termuxPackageContext);
            termuxAppName = PackageUtils.getAppNameForPackage(termuxPackageContext);
        }

        String currentPackageName = PackageUtils.getPackageNameForPackage(currentPackageContext);
        String currentAppName = PackageUtils.getAppNameForPackage(currentPackageContext);

        boolean isTermuxPackage = (termuxPackageName != null && termuxPackageName.equals(currentPackageName));


        if (returnTermuxPackageInfoToo && !isTermuxPackage)
            markdownString.append("## ").append(currentAppName).append(" App Info (Current)\n");
        else
            markdownString.append("## ").append(currentAppName).append(" App Info\n");
        markdownString.append(getAppInfoMarkdownStringInner(currentPackageContext));
        markdownString.append("\n##\n");

        if (returnTermuxPackageInfoToo && termuxPackageContext != null && !isTermuxPackage) {
            markdownString.append("\n\n## ").append(termuxAppName).append(" App Info\n");
            markdownString.append(getAppInfoMarkdownStringInner(termuxPackageContext));
            markdownString.append("\n##\n");
        }


        return markdownString.toString();
    }

    /**
     * Get a markdown {@link String} for the app info for the package associated with the {@code context}.
     *
     * @param context The context for operations for the package.
     * @return Returns the markdown {@link String}.
     */
    public static String getAppInfoMarkdownStringInner(@NonNull final Context context) {
        StringBuilder markdownString = new StringBuilder();

        markdownString.append((AndroidUtils.getAppInfoMarkdownString(context)));

        if (context.getPackageName().equals(TermuxConstants.TERMUX_PACKAGE_NAME)) {
            AndroidUtils.appendPropertyToMarkdown(markdownString, "TERMUX_APP_PACKAGE_MANAGER", TermuxBootstrap.TERMUX_APP_PACKAGE_MANAGER);
            AndroidUtils.appendPropertyToMarkdown(markdownString, "TERMUX_APP_PACKAGE_VARIANT", TermuxBootstrap.TERMUX_APP_PACKAGE_VARIANT);
        }

        Error error;
        error = TermuxFileUtils.isTermuxFilesDirectoryAccessible(context, true, true);
        if (error != null) {
            AndroidUtils.appendPropertyToMarkdown(markdownString, "TERMUX_FILES_DIR", TermuxConstants.TERMUX_FILES_DIR_PATH);
            AndroidUtils.appendPropertyToMarkdown(markdownString, "IS_TERMUX_FILES_DIR_ACCESSIBLE", "false - " + Error.getMinimalErrorString(error));
        }

        String signingCertificateSHA256Digest = PackageUtils.getSigningCertificateSHA256DigestForPackage(context);
        if (signingCertificateSHA256Digest != null) {
            AndroidUtils.appendPropertyToMarkdown(markdownString,"APK_RELEASE", getAPKRelease(signingCertificateSHA256Digest));
            AndroidUtils.appendPropertyToMarkdown(markdownString,"SIGNING_CERTIFICATE_SHA256_DIGEST", signingCertificateSHA256Digest);
        }

        return markdownString.toString();
    }

    private static void appendMarkdownLink(@NonNull final StringBuilder markdownString,
                                           @NonNull final String label,
                                           @NonNull final String url) {
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(label, url)).append("  ");
    }

    /**
     * Get the public sibling Modern Termux repositories excluding the currently active variant.
     */
    @NonNull
    public static List<ModernTermuxRepo> getSiblingModernTermuxRepos() {
        return getSiblingModernTermuxRepos(TermuxConstants.MODERN_TERMUX_GITHUB_REPO_URL);
    }

    @NonNull
    static List<ModernTermuxRepo> getSiblingModernTermuxRepos(@NonNull final String activeRepoUrl) {
        Objects.requireNonNull(activeRepoUrl, "activeRepoUrl");
        List<ModernTermuxRepo> siblings = new ArrayList<>(PUBLIC_MODERN_TERMUX_REPOS.size());
        for (ModernTermuxRepo repo : PUBLIC_MODERN_TERMUX_REPOS) {
            if (!repo.url.equals(activeRepoUrl)) {
                siblings.add(repo);
            }
        }
        return Collections.unmodifiableList(siblings);
    }

    @NonNull
    private static List<ModernTermuxRepo> getPublicModernTermuxRepos() {
        List<ModernTermuxRepo> siblings = getSiblingModernTermuxRepos();
        List<ModernTermuxRepo> orderedRepos = new ArrayList<>(siblings.size() + 1);
        orderedRepos.add(new ModernTermuxRepo(
            TermuxConstants.MODERN_TERMUX_VARIANT_NAME,
            TermuxConstants.MODERN_TERMUX_GITHUB_REPO_URL
        ));
        orderedRepos.addAll(siblings);
        return Collections.unmodifiableList(orderedRepos);
    }

    private static void appendModernTermuxRepoLinks(@NonNull final StringBuilder markdownString) {
        for (ModernTermuxRepo repo : getPublicModernTermuxRepos()) {
            appendMarkdownLink(markdownString, repo.name, repo.url);
            appendMarkdownLink(markdownString, repo.name + " Issues", repo.url + "/issues");
            appendMarkdownLink(markdownString, repo.name + " Releases", repo.url + "/releases");
        }
    }

    /**
     * Get a markdown {@link String} for reporting an issue.
     *
     * @param context The context for operations.
     * @return Returns the markdown {@link String}.
     */
    public static String getReportIssueMarkdownString(@NonNull final Context context) {
        if (context == null) return "null";

        return buildReportIssueMarkdownString(context.getString(R.string.msg_report_issue, TermuxConstants.TERMUX_DOCS_URL));
    }

    static String buildReportIssueMarkdownString(@NonNull final String reportIssueMessage) {
        StringBuilder markdownString = new StringBuilder();

        markdownString.append("## Where To Report An Issue");

        markdownString.append("\n\n").append(reportIssueMessage).append("\n");

        markdownString.append("\n\n### GitHub Issues for Modern Termux\n");
        for (ModernTermuxRepo repo : getPublicModernTermuxRepos()) {
            appendMarkdownLink(markdownString, repo.name, repo.url + "/issues");
        }

        markdownString.append("\n\n### Email (Upstream Termux)\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_SUPPORT_EMAIL_URL, TermuxConstants.TERMUX_SUPPORT_EMAIL_MAILTO_URL);

        markdownString.append("\n\n### Reddit\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_REDDIT_SUBREDDIT, TermuxConstants.TERMUX_REDDIT_SUBREDDIT_URL);

        markdownString.append("\n\n### GitHub Issues for Upstream Termux apps\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_UPSTREAM_APP_NAME + " (Upstream)", TermuxConstants.TERMUX_GITHUB_ISSUES_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_API_APP_NAME, TermuxConstants.TERMUX_API_GITHUB_ISSUES_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_BOOT_APP_NAME, TermuxConstants.TERMUX_BOOT_GITHUB_ISSUES_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_FLOAT_APP_NAME, TermuxConstants.TERMUX_FLOAT_GITHUB_ISSUES_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_STYLING_APP_NAME, TermuxConstants.TERMUX_STYLING_GITHUB_ISSUES_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_TASKER_APP_NAME, TermuxConstants.TERMUX_TASKER_GITHUB_ISSUES_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_WIDGET_APP_NAME, TermuxConstants.TERMUX_WIDGET_GITHUB_ISSUES_REPO_URL);

        markdownString.append("\n\n### GitHub Issues for Termux packages\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_PACKAGES_GITHUB_REPO_NAME, TermuxConstants.TERMUX_PACKAGES_GITHUB_ISSUES_REPO_URL);

        markdownString.append("\n##\n");

        return markdownString.toString();
    }

    /**
     * Get a markdown {@link String} for important links.
     *
     * @param context The context for operations.
     * @return Returns the markdown {@link String}.
     */
    public static String getImportantLinksMarkdownString(@NonNull final Context context) {
        if (context == null) return "null";

        return getImportantLinksMarkdownString();
    }

    /**
     * Get a markdown {@link String} for important links without requiring an Android {@link Context}.
     *
     * @return Returns the markdown {@link String}.
     */
    public static String getImportantLinksMarkdownString() {
        StringBuilder markdownString = new StringBuilder();

        markdownString.append("## Important Links");

        markdownString.append("\n\n### Modern Termux (GitHub)\n");
        appendModernTermuxRepoLinks(markdownString);

        markdownString.append("\n\n### Upstream Termux (GitHub)\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_UPSTREAM_APP_NAME + " (Upstream)", TermuxConstants.TERMUX_GITHUB_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_API_APP_NAME, TermuxConstants.TERMUX_API_GITHUB_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_BOOT_APP_NAME, TermuxConstants.TERMUX_BOOT_GITHUB_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_FLOAT_APP_NAME, TermuxConstants.TERMUX_FLOAT_GITHUB_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_STYLING_APP_NAME, TermuxConstants.TERMUX_STYLING_GITHUB_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_TASKER_APP_NAME, TermuxConstants.TERMUX_TASKER_GITHUB_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_WIDGET_APP_NAME, TermuxConstants.TERMUX_WIDGET_GITHUB_REPO_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_PACKAGES_GITHUB_REPO_NAME, TermuxConstants.TERMUX_PACKAGES_GITHUB_REPO_URL);

        markdownString.append("\n\n### Email (Upstream Termux)\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_SUPPORT_EMAIL_URL, TermuxConstants.TERMUX_SUPPORT_EMAIL_MAILTO_URL);

        markdownString.append("\n\n### Reddit\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_REDDIT_SUBREDDIT, TermuxConstants.TERMUX_REDDIT_SUBREDDIT_URL);

        markdownString.append("\n\n### Docs & Wiki (Upstream Termux)\n");
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_DOCS + " (termux.dev/docs)", TermuxConstants.TERMUX_DOCS_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_WIKI + " (Deprecated - wiki.termux.com)", TermuxConstants.TERMUX_LEGACY_WIKI_URL);
        appendMarkdownLink(markdownString, TermuxConstants.TERMUX_PACKAGES_GITHUB_REPO_NAME + " (GitHub Wiki)", TermuxConstants.TERMUX_PACKAGES_GITHUB_WIKI_REPO_URL);

        markdownString.append("\n##\n");

        return markdownString.toString();
    }



    /**
     * Get a markdown {@link String} for APT info of the app.
     *
     * This will take a few seconds to run due to running {@code apt update} command.
     *
     * @param context The context for operations.
     * @return Returns the markdown {@link String}.
     */
    public static String geAPTInfoMarkdownString(@NonNull final Context context) {

        String aptInfoScript;
        InputStream inputStream = context.getResources().openRawResource(com.termux.shared.R.raw.apt_info_script);
        try {
            aptInfoScript = IOUtils.toString(inputStream, Charset.defaultCharset());
        } catch (IOException e) {
            Logger.logError(LOG_TAG, "Failed to get APT info script: " + e.getMessage());
            return null;
        }

        IOUtils.closeQuietly(inputStream);

        if (aptInfoScript == null || aptInfoScript.isEmpty()) {
            Logger.logError(LOG_TAG, "The APT info script is null or empty");
            return null;
        }

        aptInfoScript = aptInfoScript.replaceAll(Pattern.quote("@TERMUX_PREFIX@"), TermuxConstants.TERMUX_PREFIX_DIR_PATH);

        ExecutionCommand executionCommand = new ExecutionCommand(-1,
            TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH + "/bash", null, aptInfoScript,
            null, ExecutionCommand.Runner.APP_SHELL.getName(), false);
        executionCommand.commandLabel = "APT Info Command";
        executionCommand.backgroundCustomLogLevel = Logger.LOG_LEVEL_OFF;
        AppShell appShell = AppShell.execute(context, executionCommand, null, new TermuxShellEnvironment(), null, true);
        if (appShell == null || !executionCommand.isSuccessful() || executionCommand.resultData.exitCode != 0) {
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString());
            return null;
        }

        if (!executionCommand.resultData.stderr.toString().isEmpty())
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString());

        StringBuilder markdownString = new StringBuilder();

        markdownString.append("## ").append(TermuxConstants.TERMUX_APP_NAME).append(" APT Info\n\n");
        markdownString.append(executionCommand.resultData.stdout.toString());
        markdownString.append("\n##\n");

        return markdownString.toString();
    }

    /**
     * Get a markdown {@link String} for info for termux debugging.
     *
     * @param context The context for operations.
     * @return Returns the markdown {@link String}.
     */
    public static String getTermuxDebugMarkdownString(@NonNull final Context context) {
        String statInfo = TermuxFileUtils.getTermuxFilesStatMarkdownString(context);
        String logcatInfo = getLogcatDumpMarkdownString(context);

        if (statInfo != null && logcatInfo != null)
            return statInfo + "\n\n" + logcatInfo;
        else if (statInfo != null)
            return statInfo;
        else
            return logcatInfo;

    }

    /**
     * Get a markdown {@link String} for logcat command dump.
     *
     * @param context The context for operations.
     * @return Returns the markdown {@link String}.
     */
    public static String getLogcatDumpMarkdownString(@NonNull final Context context) {
        // Build script
        // We need to prevent OutOfMemoryError since StreamGobbler StringBuilder + StringBuilder.toString()
        // may require lot of memory if dump is too large.
        // Putting a limit at 3000 lines. Assuming average 160 chars/line will result in 500KB usage
        // per object.
        // That many lines should be enough for debugging for recent issues anyways assuming termux
        // has not been granted READ_LOGS permission s.
        String logcatScript = "/system/bin/logcat -d -t 3000 2>&1";

        // Run script
        // Logging must be disabled for output of logcat command itself in StreamGobbler
        ExecutionCommand executionCommand = new ExecutionCommand(-1, "/system/bin/sh",
            null, logcatScript + "\n", "/", ExecutionCommand.Runner.APP_SHELL.getName(), true);
        executionCommand.commandLabel = "Logcat dump command";
        executionCommand.backgroundCustomLogLevel = Logger.LOG_LEVEL_OFF;
        AppShell appShell = AppShell.execute(context, executionCommand, null, new TermuxShellEnvironment(), null, true);
        if (appShell == null || !executionCommand.isSuccessful()) {
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString());
            return null;
        }

        // Build script output
        StringBuilder logcatOutput = new StringBuilder();
        logcatOutput.append("$ ").append(logcatScript);
        logcatOutput.append("\n").append(executionCommand.resultData.stdout.toString());

        boolean stderrSet = !executionCommand.resultData.stderr.toString().isEmpty();
        if (executionCommand.resultData.exitCode != 0 || stderrSet) {
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString());
            if (stderrSet)
                logcatOutput.append("\n").append(executionCommand.resultData.stderr.toString());
            logcatOutput.append("\n").append("exit code: ").append(executionCommand.resultData.exitCode.toString());
        }

        // Build markdown output
        StringBuilder markdownString = new StringBuilder();
        markdownString.append("## Logcat Dump\n\n");
        markdownString.append("\n\n").append(MarkdownUtils.getMarkdownCodeForString(logcatOutput.toString(), true));
        markdownString.append("\n##\n");

        return markdownString.toString();
    }



    public static String getAPKRelease(String signingCertificateSHA256Digest) {
        if (signingCertificateSHA256Digest == null) return "null";

        switch (signingCertificateSHA256Digest.toUpperCase()) {
            case TermuxConstants.APK_RELEASE_FDROID_SIGNING_CERTIFICATE_SHA256_DIGEST:
                return TermuxConstants.APK_RELEASE_FDROID;
            case TermuxConstants.APK_RELEASE_GITHUB_SIGNING_CERTIFICATE_SHA256_DIGEST:
                return TermuxConstants.APK_RELEASE_GITHUB;
            case TermuxConstants.APK_RELEASE_GOOGLE_PLAYSTORE_SIGNING_CERTIFICATE_SHA256_DIGEST:
                return TermuxConstants.APK_RELEASE_GOOGLE_PLAYSTORE;
            case TermuxConstants.APK_RELEASE_TERMUX_DEVS_SIGNING_CERTIFICATE_SHA256_DIGEST:
                return TermuxConstants.APK_RELEASE_TERMUX_DEVS;
            default:
                return "Unknown";
        }
    }


    /**
     * Get a process id of the main app process of the {@link TermuxConstants#TERMUX_PACKAGE_NAME}
     * package.
     *
     * @param context The context for operations.
     * @return Returns the process if found and running, otherwise {@code null}.
     */
    public static String getTermuxAppPID(final Context context) {
        return PackageUtils.getPackagePID(context, TermuxConstants.TERMUX_PACKAGE_NAME);
    }

    /**
     * Load immutable About screen metadata and full Markdown system report for the active Modern Termux app.
     */
    @NonNull
    public static TermuxAboutInfo loadAboutInfo(
        @NonNull final Context context,
        @NonNull final String fallbackVersionName,
        @NonNull final String fallbackVersionCode,
        final boolean fallbackDebuggable,
        @NonNull final String defaultDeviceModel
    ) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(fallbackVersionName, "fallbackVersionName");
        Objects.requireNonNull(fallbackVersionCode, "fallbackVersionCode");
        Objects.requireNonNull(defaultDeviceModel, "defaultDeviceModel");

        String sha256 = null;
        try {
            sha256 = PackageUtils.getSigningCertificateSHA256DigestForPackage(context);
        } catch (Throwable ignored) {
        }
        sha256 = nonBlankOrFallback(sha256, "unknown");

        String versionName = null;
        try {
            versionName = PackageUtils.getVersionNameForPackage(context);
        } catch (Throwable ignored) {
        }
        versionName = nonBlankOrFallback(versionName, fallbackVersionName);

        String versionCode = null;
        try {
            Integer code = PackageUtils.getVersionCodeForPackage(context);
            if (code != null) {
                versionCode = String.valueOf(code);
            }
        } catch (Throwable ignored) {
        }
        versionCode = nonBlankOrFallback(versionCode, fallbackVersionCode);

        String packageName = null;
        try {
            packageName = PackageUtils.getPackageNameForPackage(context);
        } catch (Throwable ignored) {
        }
        if (isBlank(packageName)) {
            try {
                packageName = context.getPackageName();
            } catch (Throwable ignored) {
            }
        }
        packageName = nonBlankOrFallback(packageName, "");

        String uid = null;
        try {
            uid = String.valueOf(PackageUtils.getUidForPackage(context));
        } catch (Throwable ignored) {
        }
        if (uid == null) {
            uid = String.valueOf(android.os.Process.myUid());
        }

        String targetSdk = null;
        try {
            targetSdk = String.valueOf(PackageUtils.getTargetSDKForPackage(context));
        } catch (Throwable ignored) {
        }
        if (targetSdk == null) {
            try {
                ApplicationInfo appInfo = context.getApplicationInfo();
                targetSdk = appInfo != null ? String.valueOf(appInfo.targetSdkVersion) : "";
            } catch (Throwable ignored) {
                targetSdk = "";
            }
        }

        boolean debuggable = fallbackDebuggable;
        try {
            debuggable = PackageUtils.isAppForPackageADebuggableBuild(context);
        } catch (Throwable ignored) {
        }

        String apkRelease = null;
        try {
            apkRelease = getAPKRelease(sha256);
        } catch (Throwable ignored) {
        }
        apkRelease = nonBlankOrFallback(apkRelease, "unknown");

        String seContext = null;
        try {
            seContext = SELinuxUtils.getContext();
        } catch (Throwable ignored) {
        }
        seContext = nonBlankOrFallback(seContext, "unknown");

        List<String> abis = new ArrayList<>();
        if (Build.SUPPORTED_ABIS != null) {
            for (String abi : Build.SUPPORTED_ABIS) {
                if (abi != null) {
                    abis.add(abi);
                }
            }
        }
        String deviceModel = formatDeviceModel(Build.MANUFACTURER, Build.MODEL, Build.DEVICE, defaultDeviceModel);

        String rawRelease = Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE.trim() : "";
        String androidRelease = !rawRelease.isEmpty() ? rawRelease : String.valueOf(Build.VERSION.SDK_INT);
        String androidVersion = "Android " + androidRelease + " (API " + Build.VERSION.SDK_INT + ")";

        String securityPatch = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            String rawPatch = Build.VERSION.SECURITY_PATCH != null ? Build.VERSION.SECURITY_PATCH.trim() : "";
            if (!rawPatch.isEmpty()) {
                securityPatch = rawPatch;
            }
        }

        String filesDirWarning = null;
        try {
            Error error = TermuxFileUtils.isTermuxFilesDirectoryAccessible(context, false, false);
            if (error != null) {
                String message = error.getMessage();
                if (!isBlank(message)) {
                    filesDirWarning = message;
                }
            }
        } catch (Throwable ignored) {
        }

        String markdownReport;
        try {
            String appInfoMarkdown = getAppInfoMarkdownString(context, AppInfoMode.TERMUX_AND_PLUGIN_PACKAGES);
            String deviceInfoMarkdown = AndroidUtils.getDeviceInfoMarkdownString(context, true);
            String importantLinksMarkdown = getImportantLinksMarkdownString(context);
            markdownReport = buildAboutMarkdownReport(
                appInfoMarkdown,
                deviceInfoMarkdown,
                importantLinksMarkdown,
                versionName,
                versionCode
            );
        } catch (Throwable ignored) {
            markdownReport = TermuxConstants.MODERN_TERMUX_VARIANT_NAME + " v" + versionName + " (" + versionCode + ")";
        }

        String packageVariant = TermuxBootstrap.TERMUX_APP_PACKAGE_VARIANT != null
            ? nonBlankOrFallback(TermuxBootstrap.TERMUX_APP_PACKAGE_VARIANT.getName(), "unknown")
            : "unknown";
        String packageManager = TermuxBootstrap.TERMUX_APP_PACKAGE_MANAGER != null
            ? nonBlankOrFallback(TermuxBootstrap.TERMUX_APP_PACKAGE_MANAGER.getName(), "unknown")
            : "unknown";

        String abiList = abis.isEmpty() ? "unknown" : joinStrings(", ", abis);
        String primaryAbi = abis.isEmpty() ? "unknown" : abis.get(0);

        return new TermuxAboutInfo(
            TermuxConstants.MODERN_TERMUX_VARIANT_NAME,
            versionName,
            versionCode,
            packageName,
            packageVariant,
            packageManager,
            uid,
            targetSdk,
            debuggable,
            apkRelease,
            sha256,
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
    static String formatDeviceModel(
        @Nullable final String manufacturer,
        @Nullable final String model,
        @Nullable final String device,
        @NonNull final String defaultDeviceModel
    ) {
        String trimmedManufacturer = manufacturer != null ? manufacturer.trim() : "";
        String trimmedModel = model != null ? model.trim() : "";
        String trimmedDevice = device != null ? device.trim() : "";
        if (!trimmedManufacturer.isEmpty()
            && trimmedModel.length() >= trimmedManufacturer.length()
            && trimmedModel.regionMatches(true, 0, trimmedManufacturer, 0, trimmedManufacturer.length())) {
            return trimmedModel;
        }
        if (!trimmedManufacturer.isEmpty() && !trimmedModel.isEmpty()) {
            return trimmedManufacturer + " " + trimmedModel;
        }
        if (!trimmedModel.isEmpty()) {
            return trimmedModel;
        }
        return !trimmedDevice.isEmpty() ? trimmedDevice : defaultDeviceModel;
    }

    @NonNull
    static String buildAboutMarkdownReport(
        @Nullable final String appInfoMarkdown,
        @Nullable final String deviceInfoMarkdown,
        @Nullable final String importantLinksMarkdown,
        @NonNull final String versionName,
        @NonNull final String versionCode
    ) {
        if (appInfoMarkdown == null && deviceInfoMarkdown == null && importantLinksMarkdown == null) {
            return TermuxConstants.MODERN_TERMUX_VARIANT_NAME + " v" + versionName + " (" + versionCode + ")";
        }
        return String.valueOf(appInfoMarkdown)
            + "\n\n" + deviceInfoMarkdown
            + "\n\n" + importantLinksMarkdown;
    }

    @NonNull
    static String joinStrings(@NonNull final String delimiter, @NonNull final List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append(delimiter);
            }
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private static boolean isBlank(@Nullable final String value) {
        if (value == null || value.isEmpty()) return true;
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isWhitespace(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    @NonNull
    private static String nonBlankOrFallback(@Nullable final String value, @NonNull final String fallback) {
        return isBlank(value) ? fallback : value;
    }

}
