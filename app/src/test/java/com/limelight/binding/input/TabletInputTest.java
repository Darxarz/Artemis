package com.limelight.binding.input;

import android.app.Application;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.limelight.binding.input.touch.TouchCamera;
import com.limelight.nvstream.NvConnection;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, application = Application.class)
public class TabletInputTest {
    private NvConnection connection;
    private TouchCamera camera;

    @Before
    public void setUp() {
        connection = mock(NvConnection.class);
        View view = new View(ApplicationProvider.getApplicationContext());
        view.layout(0, 0, 1280, 720);
        camera = new TouchCamera(connection, view, 1280, 720, 100, 100);
    }

    @Test
    public void touchCameraStartsEachSwipeFromItsOwnOrigin() {
        touch(MotionEvent.ACTION_DOWN, 900, 500);
        touch(MotionEvent.ACTION_MOVE, 901, 500);
        touch(MotionEvent.ACTION_UP, 901, 500);
        touch(MotionEvent.ACTION_DOWN, 100, 200);
        touch(MotionEvent.ACTION_MOVE, 112, 215);
        touch(MotionEvent.ACTION_CANCEL, 112, 215);
        touch(MotionEvent.ACTION_MOVE, 700, 500);
        touch(MotionEvent.ACTION_DOWN, 800, 600);
        touch(MotionEvent.ACTION_MOVE, 780, 590);
        touch(MotionEvent.ACTION_UP, 780, 590);

        verify(connection).sendMouseMove((short) 12, (short) 15);
        verify(connection).sendMouseMove((short) -20, (short) -10);
        verifyNoMoreInteractions(connection);
    }

    @Test
    public void shortcutsUseWindowsKeysAndPutModifiersFirst() {
        assertArrayEquals(new short[]{0x51}, SPenAirActions.parseShortcut("Q"));
        assertArrayEquals(new short[]{0xa2, 0xa0, 0x52}, SPenAirActions.parseShortcut("R+Ctrl+Shift"));
        assertArrayEquals(new short[]{0x71}, SPenAirActions.parseShortcut("F2"));
        assertArrayEquals(new short[0], SPenAirActions.parseShortcut(" "));
        assertNull(SPenAirActions.parseShortcut("Ctrl+"));
        assertNull(SPenAirActions.parseShortcut("NoSuchKey"));
    }

    @Test
    public void circleDirectionsAreDistinctAndGamepadEventsAreIgnored() {
        assertSame(SPenAirActions.CIRCLE_CW, SPenAirActions.fromKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_7)));
        assertSame(SPenAirActions.CIRCLE_CCW, SPenAirActions.fromKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_8)));
        KeyEvent gamepad = new KeyEvent(0, 0, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_7,
                0, 0, 1, 0, 0, InputDevice.SOURCE_GAMEPAD);
        assertNull(SPenAirActions.fromKeyEvent(gamepad));
    }

    private void touch(int action, float x, float y) {
        MotionEvent.PointerProperties pointer = new MotionEvent.PointerProperties();
        pointer.id = 0;
        pointer.toolType = MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        coords.x = x;
        coords.y = y;
        MotionEvent event = MotionEvent.obtain(0, 10, action, 1,
                new MotionEvent.PointerProperties[]{pointer}, new MotionEvent.PointerCoords[]{coords},
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        camera.onTouchEvent(event);
        event.recycle();
    }
}
