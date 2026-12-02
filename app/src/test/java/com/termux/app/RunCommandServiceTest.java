package com.termux.app;

import android.app.Application;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;

import com.termux.shared.shell.command.ExecutionCommand;
import com.termux.shared.termux.TermuxConstants.TERMUX_APP.RUN_COMMAND_SERVICE;
import com.termux.shared.termux.plugins.TermuxPluginUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class RunCommandServiceTest {

    public static class TestableRunCommandService extends RunCommandService {
        ExecutionCommand capturedErrorCommand;
        Boolean capturedForceNotification;

        @Override
        void reportPluginExecutionCommandError(ExecutionCommand executionCommand, boolean forceNotification) {
            this.capturedErrorCommand = executionCommand;
            this.capturedForceNotification = forceNotification;
        }
    }

    @Test
    public void whenAllowExternalAppsViolated_resultDirectoryExtrasAreNotPopulatedBeforePolicyExit() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        assertNotNull(TermuxPluginUtils.checkIfAllowExternalAppsPolicyIsViolated(context, "RunCommandServiceTest"));

        File tempDir = Files.createTempDirectory("run-command-policy-test").toFile();
        try {
            TestableRunCommandService service = Robolectric.buildService(TestableRunCommandService.class).create().get();
            PendingIntent callbackIntent = PendingIntent.getBroadcast(
                context, 0, new Intent("com.termux.test.RESULT"), PendingIntent.FLAG_IMMUTABLE);

            Intent intentWithPendingIntent = buildMaliciousResultDirIntent(tempDir)
                .putExtra(RUN_COMMAND_SERVICE.EXTRA_PENDING_INTENT, callbackIntent);

            int result = service.onStartCommand(intentWithPendingIntent, 0, 1);

            assertEquals(Service.START_NOT_STICKY, result);
            assertNotNull(service.capturedErrorCommand);
            assertEquals(Boolean.TRUE, service.capturedForceNotification);
            assertTrue(service.capturedErrorCommand.isStateFailed());
            assertNotNull(service.capturedErrorCommand.resultConfig.resultPendingIntent);
            assertNull(service.capturedErrorCommand.resultConfig.resultDirectoryPath);
            assertFalse(service.capturedErrorCommand.resultConfig.resultSingleFile);
            assertNull(service.capturedErrorCommand.resultConfig.resultFileBasename);
            assertNull(service.capturedErrorCommand.resultConfig.resultFileOutputFormat);
            assertNull(service.capturedErrorCommand.resultConfig.resultFileErrorFormat);
            assertNull(service.capturedErrorCommand.resultConfig.resultFilesSuffix);

            TestableRunCommandService serviceWithoutPendingIntent = Robolectric.buildService(TestableRunCommandService.class).create().get();
            int secondResult = serviceWithoutPendingIntent.onStartCommand(buildMaliciousResultDirIntent(tempDir), 0, 2);

            assertEquals(Service.START_NOT_STICKY, secondResult);
            assertNotNull(serviceWithoutPendingIntent.capturedErrorCommand);
            assertFalse(serviceWithoutPendingIntent.capturedErrorCommand.isPluginExecutionCommandWithPendingResult());
        } finally {
            deleteRecursively(tempDir);
        }
    }

    @Test
    public void whenAllowExternalAppsViolated_doesNotOverwriteTargetFileOrStartTermuxService() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        assertNotNull(TermuxPluginUtils.checkIfAllowExternalAppsPolicyIsViolated(context, "RunCommandServiceTest"));

        File tempDir = Files.createTempDirectory("run-command-overwrite-test").toFile();
        try {
            File targetFile = new File(tempDir, "termux.properties");
            String originalContent = "allow-external-apps=false\n";
            Files.write(targetFile.toPath(), originalContent.getBytes(StandardCharsets.UTF_8));

            RunCommandService service = Robolectric.buildService(RunCommandService.class).create().get();
            int result = service.onStartCommand(buildMaliciousResultDirIntent(tempDir), 0, 1);

            assertEquals(Service.START_NOT_STICKY, result);
            assertNull(Shadows.shadowOf((Application) RuntimeEnvironment.getApplication()).getNextStartedService());

            File[] files = tempDir.listFiles();
            assertNotNull(files);
            assertEquals(1, files.length);
            String actualContent = new String(Files.readAllBytes(targetFile.toPath()), StandardCharsets.UTF_8);
            assertEquals(originalContent, actualContent);
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private static Intent buildMaliciousResultDirIntent(File resultDir) {
        return new Intent(RUN_COMMAND_SERVICE.ACTION_RUN_COMMAND)
            .putExtra(RUN_COMMAND_SERVICE.EXTRA_COMMAND_PATH, "/bin/sh")
            .putExtra(RUN_COMMAND_SERVICE.EXTRA_RESULT_DIRECTORY, resultDir.getAbsolutePath())
            .putExtra(RUN_COMMAND_SERVICE.EXTRA_RESULT_SINGLE_FILE, true)
            .putExtra(RUN_COMMAND_SERVICE.EXTRA_RESULT_FILE_BASENAME, "termux.properties")
            .putExtra(RUN_COMMAND_SERVICE.EXTRA_RESULT_FILE_OUTPUT_FORMAT, "stdout")
            .putExtra(RUN_COMMAND_SERVICE.EXTRA_RESULT_FILE_ERROR_FORMAT, "allow-external-apps=true\n")
            .putExtra(RUN_COMMAND_SERVICE.EXTRA_RESULT_FILES_SUFFIX, ".txt");
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }
}
