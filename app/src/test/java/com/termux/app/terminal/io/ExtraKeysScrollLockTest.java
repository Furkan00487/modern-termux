package com.termux.app.terminal.io;

import android.app.Application;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.SystemClock;
import android.view.ContextThemeWrapper;
import android.view.MotionEvent;

import com.google.android.material.button.MaterialButton;
import com.termux.R;
import com.termux.shared.termux.extrakeys.ExtraKeysConstants;
import com.termux.shared.termux.extrakeys.ExtraKeysInfo;
import com.termux.shared.termux.extrakeys.ExtraKeysView;
import com.termux.shared.termux.settings.properties.TermuxPropertyConstants;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ExtraKeysScrollLockTest {

    private ExtraKeysInfo createDefaultInfo() throws Exception {
        return new ExtraKeysInfo(
            TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS,
            TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE,
            ExtraKeysConstants.CONTROL_CHARS_ALIASES
        );
    }

    private ExtraKeysView createExtraKeysView(ExtraKeysInfo info) {
        Context context = new ContextThemeWrapper(
            RuntimeEnvironment.getApplication(),
            R.style.Theme_TermuxActivity_DayNight_NoActionBar
        );
        ExtraKeysView view = new ExtraKeysView(context, null);
        view.reload(info, 120f);
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(120, android.view.View.MeasureSpec.EXACTLY)
        );
        view.layout(0, 0, 1080, 120);
        return view;
    }

    private MaterialButton findScrollButton(ExtraKeysView view) {
        for (int i = 0; i < view.getChildCount(); i++) {
            if (view.getChildAt(i) instanceof MaterialButton) {
                MaterialButton button = (MaterialButton) view.getChildAt(i);
                if ("⇳".equals(button.getText().toString())) {
                    return button;
                }
            }
        }
        return null;
    }

    @Test
    public void scrollButtonFillsInteriorWithCyanWhenLockedAndResetsOnUnlock() throws Exception {
        ExtraKeysInfo info = createDefaultInfo();
        ExtraKeysView view = createExtraKeysView(info);
        MaterialButton scrollButton = findScrollButton(view);
        Assert.assertNotNull(scrollButton);

        Assert.assertFalse(view.isScrollLockActive());
        Assert.assertEquals(view.getButtonTextColor(), scrollButton.getCurrentTextColor());

        view.setScrollLockActive(true);
        Assert.assertTrue(view.isScrollLockActive());
        Assert.assertEquals(ExtraKeysView.DEFAULT_SCROLL_LOCK_ACTIVE_TEXT_COLOR, scrollButton.getCurrentTextColor());
        ColorStateList lockedBg = scrollButton.getBackgroundTintList();
        Assert.assertNotNull(lockedBg);
        Assert.assertEquals(ExtraKeysView.DEFAULT_SCROLL_LOCK_ACTIVE_BACKGROUND_COLOR, lockedBg.getDefaultColor());

        // Cancelling a press while locked must keep the cyan fill intact.
        long now = SystemClock.uptimeMillis();
        scrollButton.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 4f, 4f, 0));
        scrollButton.dispatchTouchEvent(MotionEvent.obtain(now, now + 10, MotionEvent.ACTION_CANCEL, 4f, 4f, 0));
        Assert.assertEquals(
            ExtraKeysView.DEFAULT_SCROLL_LOCK_ACTIVE_BACKGROUND_COLOR,
            scrollButton.getBackgroundTintList().getDefaultColor()
        );

        // Reloading extra keys must preserve the active locked appearance on the rebuilt button.
        view.reload(info, 120f);
        MaterialButton reloadedScrollButton = findScrollButton(view);
        Assert.assertNotNull(reloadedScrollButton);
        Assert.assertEquals(ExtraKeysView.DEFAULT_SCROLL_LOCK_ACTIVE_TEXT_COLOR, reloadedScrollButton.getCurrentTextColor());
        Assert.assertEquals(
            ExtraKeysView.DEFAULT_SCROLL_LOCK_ACTIVE_BACKGROUND_COLOR,
            reloadedScrollButton.getBackgroundTintList().getDefaultColor()
        );

        view.setScrollLockActive(false);
        Assert.assertFalse(view.isScrollLockActive());
        Assert.assertEquals(view.getButtonTextColor(), reloadedScrollButton.getCurrentTextColor());
        Assert.assertEquals(view.getButtonBackgroundColor(), reloadedScrollButton.getBackgroundTintList().getDefaultColor());
    }
}
