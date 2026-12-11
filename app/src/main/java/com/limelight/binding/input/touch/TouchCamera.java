package com.limelight.binding.input.touch;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.limelight.nvstream.NvConnection;

/** Tracks one finger and sends only relative mouse movement for camera look. */
public final class TouchCamera {
    public static final int MOUSE_MODE = 6;

    private final NvConnection connection;
    private final View streamView;
    private final float horizontalScale;
    private final float verticalScale;
    private final float touchSlopSquared;
    private int pointerId = -1;
    private boolean dragging;
    private float lastX;
    private float lastY;
    private float remainderX;
    private float remainderY;

    public TouchCamera(NvConnection connection, View streamView, int referenceWidth,
                       int referenceHeight, int sensitivityX, int sensitivityY) {
        this.connection = connection;
        this.streamView = streamView;
        horizontalScale = referenceWidth * sensitivityX / 100f;
        verticalScale = referenceHeight * sensitivityY / 100f;
        float touchSlop = ViewConfiguration.get(streamView.getContext()).getScaledTouchSlop() / 2f;
        touchSlopSquared = touchSlop * touchSlop;
    }

    public void onTouchEvent(MotionEvent event) {
        int index = event.getActionIndex();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                reset();
                start(event, index);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (pointerId == -1) {
                    start(event, index);
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (pointerId == -1) {
                    return;
                }
                int activeIndex = event.findPointerIndex(pointerId);
                if (activeIndex == -1) {
                    reset();
                    return;
                }
                for (int history = 0; history < event.getHistorySize(); history++) {
                    move(event.getHistoricalX(activeIndex, history), event.getHistoricalY(activeIndex, history));
                }
                move(event.getX(activeIndex), event.getY(activeIndex));
                break;
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(index) == pointerId) {
                    reset();
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                reset();
                break;
        }
    }

    public void reset() {
        pointerId = -1;
        dragging = false;
        remainderX = 0;
        remainderY = 0;
    }

    private void start(MotionEvent event, int index) {
        if (event.getToolType(index) == MotionEvent.TOOL_TYPE_FINGER) {
            pointerId = event.getPointerId(index);
            lastX = event.getX(index);
            lastY = event.getY(index);
        }
    }

    private void move(float x, float y) {
        float deltaX = x - lastX;
        float deltaY = y - lastY;
        if (!dragging && deltaX * deltaX + deltaY * deltaY < touchSlopSquared) {
            return;
        }
        dragging = true;
        lastX = x;
        lastY = y;

        int width = streamView.getWidth();
        int height = streamView.getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        float preciseX = deltaX * horizontalScale / width + remainderX;
        float preciseY = deltaY * verticalScale / height + remainderY;
        int relativeX = (int) preciseX;
        int relativeY = (int) preciseY;
        remainderX = preciseX - relativeX;
        remainderY = preciseY - relativeY;
        if (relativeX != 0 || relativeY != 0) {
            connection.sendMouseMove((short) relativeX, (short) relativeY);
        }
    }
}
