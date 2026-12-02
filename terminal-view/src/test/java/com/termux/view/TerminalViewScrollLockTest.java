package com.termux.view;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.termux.terminal.TerminalBuffer;
import com.termux.terminal.TerminalEmulator;
import com.termux.terminal.TerminalOutput;
import com.termux.terminal.TerminalRow;
import com.termux.terminal.TerminalSession;
import com.termux.terminal.TerminalSessionClient;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TerminalViewScrollLockTest {

    private static TerminalEmulator createEmulatorWithLines(int cols, int rows, int totalLines) {
        TerminalOutput output = new TerminalOutput() {
            @Override public void write(byte[] data, int offset, int count) {}
            @Override public void titleChanged(String oldTitle, String newTitle) {}
            @Override public void onCopyTextToClipboard(String text) {}
            @Override public void onPasteTextFromClipboard() {}
            @Override public void onBell() {}
            @Override public void onColorsChanged() {}
        };
        TerminalSessionClient client = new TerminalSessionClient() {
            @Override public void onTextChanged(@NonNull TerminalSession changedSession) {}
            @Override public void onTitleChanged(@NonNull TerminalSession changedSession) {}
            @Override public void onSessionFinished(@NonNull TerminalSession finishedSession) {}
            @Override public void onCopyTextToClipboard(@NonNull TerminalSession session, String text) {}
            @Override public void onPasteTextFromClipboard(@Nullable TerminalSession session) {}
            @Override public void onBell(@NonNull TerminalSession session) {}
            @Override public void onColorsChanged(@NonNull TerminalSession session) {}
            @Override public void onTerminalCursorStateChange(boolean state) {}
            @Override public void setTerminalShellPid(@NonNull TerminalSession session, int pid) {}
            @Override public Integer getTerminalCursorStyle() { return 0; }
            @Override public void logError(String tag, String message) {}
            @Override public void logWarn(String tag, String message) {}
            @Override public void logInfo(String tag, String message) {}
            @Override public void logDebug(String tag, String message) {}
            @Override public void logVerbose(String tag, String message) {}
            @Override public void logStackTraceWithMessage(String tag, String message, Exception e) {}
            @Override public void logStackTrace(String tag, Exception e) {}
        };
        TerminalEmulator emulator = new TerminalEmulator(output, cols, rows, 10, 20, 1000, client);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= totalLines; i++) {
            sb.append("line-").append(i);
            if (i < totalLines) sb.append("\r\n");
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        emulator.append(bytes, bytes.length);
        return emulator;
    }

    private static String rowText(TerminalEmulator emulator, int externalRow) {
        TerminalBuffer screen = emulator.getScreen();
        TerminalRow row = screen.allocateFullLineIfNecessary(screen.externalToInternalRow(externalRow));
        return new String(row.mText, 0, row.getSpaceUsed()).trim();
    }

    @Test
    public void imeOpenAndClosePreservesViewedTopLineWhenScrollLockEnabled() {
        TerminalEmulator emulator = createEmulatorWithLines(20, 10, 30);
        emulator.toggleAutoScrollDisabled();
        assertTrue(emulator.isAutoScrollDisabled());

        // User scrolled up 12 rows above the active screen top.
        int topRow = -12;
        String expectedTopLine = rowText(emulator, topRow);
        assertEquals("line-9", expectedTopLine);

        // Simulate IME opening across two layout passes (10 -> 7 -> 5 rows).
        emulator.resize(20, 7, 10, 20);
        topRow = TerminalView.computePreservedTopRowOnResize(
            topRow, emulator.consumeLastResizeRowShift(),
            emulator.getScreen().getActiveTranscriptRows(), true, false);
        assertEquals(expectedTopLine, rowText(emulator, topRow));

        emulator.resize(20, 5, 10, 20);
        topRow = TerminalView.computePreservedTopRowOnResize(
            topRow, emulator.consumeLastResizeRowShift(),
            emulator.getScreen().getActiveTranscriptRows(), true, false);
        assertEquals(expectedTopLine, rowText(emulator, topRow));

        // Simulate IME closing back to full height (5 -> 10 rows).
        emulator.resize(20, 10, 10, 20);
        topRow = TerminalView.computePreservedTopRowOnResize(
            topRow, emulator.consumeLastResizeRowShift(),
            emulator.getScreen().getActiveTranscriptRows(), true, false);
        assertEquals(-12, topRow);
        assertEquals(expectedTopLine, rowText(emulator, topRow));
    }

    @Test
    public void imeOpenWithTrailingBlankLinesStillKeepsViewedLineSteady() {
        TerminalEmulator emulator = createEmulatorWithLines(20, 10, 14);
        byte[] blanks = "\r\n\r\n\033[2A".getBytes(StandardCharsets.UTF_8);
        emulator.append(blanks, blanks.length);
        emulator.toggleAutoScrollDisabled();

        int topRow = -4;
        String expectedTopLine = rowText(emulator, topRow);

        // Shrinking from 10 to 6 rows hits blank-line trimming cleanly.
        emulator.resize(20, 6, 10, 20);
        topRow = TerminalView.computePreservedTopRowOnResize(
            topRow, emulator.consumeLastResizeRowShift(),
            emulator.getScreen().getActiveTranscriptRows(), true, false);
        assertEquals(expectedTopLine, rowText(emulator, topRow));

        // Expanding back to 10 rows restores from transcript cleanly.
        emulator.resize(20, 10, 10, 20);
        topRow = TerminalView.computePreservedTopRowOnResize(
            topRow, emulator.consumeLastResizeRowShift(),
            emulator.getScreen().getActiveTranscriptRows(), true, false);
        assertEquals(expectedTopLine, rowText(emulator, topRow));
    }

    @Test
    public void resetsToBottomWhenScrollLockDisabledOrPromptAtBottomOrAltScreen() {
        // Scroll lock disabled resets to 0.
        assertEquals(0, TerminalView.computePreservedTopRowOnResize(-15, 3, 50, false, false));

        // Scroll lock enabled while already at bottom (0) stays at prompt (0).
        assertEquals(0, TerminalView.computePreservedTopRowOnResize(0, 5, 50, true, false));

        // Clamps within available transcript bounds and handles column reflow / alt screen (0 history).
        assertEquals(-10, TerminalView.computePreservedTopRowOnResize(-20, -2, 10, true, false));
        assertEquals(0, TerminalView.computePreservedTopRowOnResize(-2, -10, 20, true, false));
        assertEquals(-15, TerminalView.computePreservedTopRowOnResize(-15, 0, 25, true, true));
        assertEquals(0, TerminalView.computePreservedTopRowOnResize(-5, 0, 0, true, false));
    }

    @Test
    public void scrollLockAtBottomStaysAtBottomDuringOutputAndResizeBurstRedraw() {
        // When already at bottom (topRow == 0), scroll lock must not drag viewport into negative history.
        assertEquals(0, TerminalView.computeTopRowOnScreenUpdate(0, 45, 200, false, false, true, false));

        // When scrolled up, scroll lock keeps viewed transcript lines anchored unless transcript was cleared.
        assertEquals(-28, TerminalView.computeTopRowOnScreenUpdate(-20, 8, 100, false, false, true, false));
        assertEquals(-100, TerminalView.computeTopRowOnScreenUpdate(-80, 50, 100, false, false, true, false));

        // Active text selection from bottom still tracks scrolled text unless transcript is wiped.
        assertEquals(-5, TerminalView.computeTopRowOnScreenUpdate(0, 5, 50, false, true, false, false));
        assertEquals(0, TerminalView.computeTopRowOnScreenUpdate(-5, 5, 50, false, true, true, true));
    }

    @Test
    public void csi3jAndRisClearTranscriptAndPreventJumpingToTopOfRedraw() {
        TerminalEmulator emulator = createEmulatorWithLines(20, 10, 40);
        emulator.toggleAutoScrollDisabled();
        assertTrue(emulator.isAutoScrollDisabled());

        int topRow = -15;
        // Simulate IME close resize + TUI SIGWINCH redraw starting with CSI 2J CSI 3J CSI H and 40 lines.
        emulator.resize(20, 14, 10, 20);
        topRow = TerminalView.computePreservedTopRowOnResize(
            topRow, emulator.consumeLastResizeRowShift(),
            emulator.getScreen().getActiveTranscriptRows(), true, false);

        StringBuilder redraw = new StringBuilder("\033[2J\033[3J\033[H");
        for (int i = 1; i <= 40; i++) {
            redraw.append("redraw-").append(i);
            if (i < 40) redraw.append("\r\n");
        }
        byte[] redrawBytes = redraw.toString().getBytes(StandardCharsets.UTF_8);
        emulator.append(redrawBytes, redrawBytes.length);

        assertTrue(emulator.consumeTranscriptCleared());
        assertFalse(emulator.consumeTranscriptCleared());

        topRow = TerminalView.computeTopRowOnScreenUpdate(
            topRow, emulator.getScrollCounter(),
            emulator.getScreen().getActiveTranscriptRows(),
            false, false, emulator.isAutoScrollDisabled(), true);
        emulator.clearScrollCounter();
        assertEquals(0, topRow);

        // Subsequent redraw chunk must remain anchored at 0 instead of jumping to top of transcript.
        byte[] moreLines = "\r\nredraw-41\r\nredraw-42\r\nredraw-43".getBytes(StandardCharsets.UTF_8);
        emulator.append(moreLines, moreLines.length);
        assertFalse(emulator.consumeTranscriptCleared());
        topRow = TerminalView.computeTopRowOnScreenUpdate(
            topRow, emulator.getScrollCounter(),
            emulator.getScreen().getActiveTranscriptRows(),
            false, false, emulator.isAutoScrollDisabled(), false);
        assertEquals(0, topRow);

        // RIS (ESC c) must also clear scroll counter and flag transcript reset.
        byte[] ris = "\033c".getBytes(StandardCharsets.UTF_8);
        emulator.append(ris, ris.length);
        assertTrue(emulator.consumeTranscriptCleared());
        assertEquals(0, emulator.getScrollCounter());
    }
}
