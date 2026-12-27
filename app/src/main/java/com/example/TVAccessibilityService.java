package com.example;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.util.SparseArray;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.List;

/**
 * AccessibilityService providing gesture dispatch, navigation actions,
 * and text injection targeting a connected secondary (TV/Miracast) display.
 * Written in pure Java 7/8-safe syntax with zero external dependencies.
 */
public class TVAccessibilityService extends AccessibilityService {

    private static final String TAG = "TVAccessibilityService";
    private static volatile TVAccessibilityService sInstance;

    public interface ServiceStateListener {
        void onServiceStateChanged(boolean connected);
    }

    private static volatile ServiceStateListener sStateListener;

    public static TVAccessibilityService getInstance() {
        return sInstance;
    }

    public static void setStateListener(ServiceStateListener listener) {
        sStateListener = listener;
    }

    public static boolean isServiceEnabled(Context context) {
        if (context == null) {
            return false;
        }
        try {
            String enabled = Settings.Secure.getString(
                    context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            );
            if (TextUtils.isEmpty(enabled)) {
                return false;
            }
            ComponentName expected = new ComponentName(context, TVAccessibilityService.class);
            String fullFlat = expected.flattenToString();
            String shortFlat = expected.flattenToShortString();
            TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
            splitter.setString(enabled);
            while (splitter.hasNext()) {
                String item = splitter.next();
                if (item.equalsIgnoreCase(fullFlat) || item.equalsIgnoreCase(shortFlat)) {
                    return true;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to inspect enabled accessibility services", e);
        }
        return false;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        sInstance = this;
        Log.i(TAG, "TVAccessibilityService connected");
        ServiceStateListener listener = sStateListener;
        if (listener != null) {
            listener.onServiceStateChanged(true);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Events are observed implicitly through window queries when commands arrive.
    }

    @Override
    public void onInterrupt() {
        Log.w(TAG, "TVAccessibilityService interrupted");
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        sInstance = null;
        ServiceStateListener listener = sStateListener;
        if (listener != null) {
            listener.onServiceStateChanged(false);
        }
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        sInstance = null;
        ServiceStateListener listener = sStateListener;
        if (listener != null) {
            listener.onServiceStateChanged(false);
        }
        super.onDestroy();
    }

    /**
     * Dispatches a single tap gesture at (x, y) on the requested displayId.
     */
    public boolean performClickOnDisplay(int displayId, float x, float y) {
        float safeX = Math.max(0f, x);
        float safeY = Math.max(0f, y);

        Path path = new Path();
        path.moveTo(safeX, safeY);
        path.lineTo(safeX + 0.5f, safeY + 0.5f);

        try {
            GestureDescription.StrokeDescription stroke =
                    new GestureDescription.StrokeDescription(path, 0L, 60L);
            GestureDescription.Builder builder = new GestureDescription.Builder();
            if (Build.VERSION.SDK_INT >= 30) {
                builder.setDisplayId(displayId);
            }
            builder.addStroke(stroke);

            return dispatchGesture(builder.build(), new GestureResultCallback() {
                @Override
                public void onCancelled(GestureDescription gestureDescription) {
                    Log.w(TAG, "Tap gesture cancelled");
                }
            }, null);
        } catch (Exception e) {
            Log.e(TAG, "Failed to dispatch tap on display " + displayId, e);
            return false;
        }
    }

    /**
     * Dispatches a swipe / scroll / drag gesture from (startX, startY) to (endX, endY).
     */
    public boolean performSwipeOnDisplay(
            int displayId,
            float startX,
            float startY,
            float endX,
            float endY,
            long durationMs
    ) {
        float sx = Math.max(0f, startX);
        float sy = Math.max(0f, startY);
        float ex = Math.max(0f, endX);
        float ey = Math.max(0f, endY);
        long safeDuration = Math.max(50L, Math.min(durationMs, 10000L));

        Path path = new Path();
        path.moveTo(sx, sy);
        path.lineTo(ex, ey);

        try {
            GestureDescription.StrokeDescription stroke =
                    new GestureDescription.StrokeDescription(path, 0L, safeDuration);
            GestureDescription.Builder builder = new GestureDescription.Builder();
            if (Build.VERSION.SDK_INT >= 30) {
                builder.setDisplayId(displayId);
            }
            builder.addStroke(stroke);

            return dispatchGesture(builder.build(), new GestureResultCallback() {
                @Override
                public void onCancelled(GestureDescription gestureDescription) {
                    Log.w(TAG, "Swipe gesture cancelled");
                }
            }, null);
        } catch (Exception e) {
            Log.e(TAG, "Failed to dispatch swipe on display " + displayId, e);
            return false;
        }
    }

    /**
     * Dispatches a press-and-hold followed by a smooth drag to (endX, endY) on displayId.
     */
    public boolean performLongPressDragOnDisplay(
            final int displayId,
            float startX,
            float startY,
            float endX,
            float endY,
            long holdDurationMs,
            final long dragDurationMs
    ) {
        final float sx = Math.max(0f, startX);
        final float sy = Math.max(0f, startY);
        final float ex = Math.max(0f, endX);
        final float ey = Math.max(0f, endY);
        long safeHold = Math.max(250L, Math.min(holdDurationMs, 2000L));
        final long safeDrag = Math.max(100L, Math.min(dragDurationMs, 5000L));

        try {
            Path holdPath = new Path();
            holdPath.moveTo(sx, sy);
            holdPath.lineTo(sx + 0.5f, sy + 0.5f);

            final GestureDescription.StrokeDescription holdStroke =
                    new GestureDescription.StrokeDescription(holdPath, 0L, safeHold, true);
            GestureDescription.Builder holdBuilder = new GestureDescription.Builder();
            if (Build.VERSION.SDK_INT >= 30) {
                holdBuilder.setDisplayId(displayId);
            }
            holdBuilder.addStroke(holdStroke);

            return dispatchGesture(holdBuilder.build(), new GestureResultCallback() {
                @Override
                public void onCompleted(GestureDescription gestureDescription) {
                    try {
                        Path dragPath = new Path();
                        dragPath.moveTo(sx, sy);
                        dragPath.lineTo(ex, ey);

                        GestureDescription.StrokeDescription dragStroke =
                                holdStroke.continueStroke(dragPath, 0L, safeDrag, false);
                        GestureDescription.Builder dragBuilder = new GestureDescription.Builder();
                        if (Build.VERSION.SDK_INT >= 30) {
                            dragBuilder.setDisplayId(displayId);
                        }
                        dragBuilder.addStroke(dragStroke);
                        dispatchGesture(dragBuilder.build(), null, null);
                    } catch (Exception e) {
                        Log.e(TAG, "Failed to dispatch drag continuation", e);
                    }
                }

                @Override
                public void onCancelled(GestureDescription gestureDescription) {
                    Log.w(TAG, "Long-press hold cancelled");
                }
            }, null);
        } catch (Exception e) {
            Log.e(TAG, "Failed to dispatch long-press drag on display " + displayId, e);
            return false;
        }
    }

    /**
     * Injects text into the focused editable node on the specified display using
     * ACTION_SET_TEXT, with a ClipboardManager + ACTION_PASTE fallback.
     */
    public boolean injectTextToFocusedNode(int displayId, String text) {
        if (text == null) {
            return false;
        }
        AccessibilityNodeInfo target = findEditableNodeOnDisplay(displayId);
        if (target == null) {
            copyToClipboard(text);
            Log.w(TAG, "No focused input node on display " + displayId + "; copied text to clipboard");
            return false;
        }

        try {
            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            boolean setSuccess = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
            if (setSuccess) {
                return true;
            }

            // Clipboard paste fallback for custom text fields that reject ACTION_SET_TEXT
            copyToClipboard(text);
            target.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            return target.performAction(AccessibilityNodeInfo.ACTION_PASTE);
        } catch (Exception e) {
            Log.e(TAG, "Text injection failed", e);
            copyToClipboard(text);
            return false;
        } finally {
            safeRecycle(target);
        }
    }

    /**
     * Deletes one character before the cursor (or the selected range) in the focused
     * editable node on the requested display.
     */
    public boolean sendBackspaceOnDisplay(int displayId) {
        AccessibilityNodeInfo target = findEditableNodeOnDisplay(displayId);
        if (target == null) {
            return false;
        }
        try {
            CharSequence current = target.getText();
            if (current == null || current.length() == 0) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= 26 && target.isShowingHintText()) {
                return false;
            }
            String str = current.toString();
            int selStart = target.getTextSelectionStart();
            int selEnd = target.getTextSelectionEnd();
            String updated;
            int newCursor;

            if (selStart >= 0 && selEnd > selStart && selEnd <= str.length()) {
                updated = str.substring(0, selStart) + str.substring(selEnd);
                newCursor = selStart;
            } else if (selStart > 0 && selStart <= str.length()) {
                updated = str.substring(0, selStart - 1) + str.substring(selStart);
                newCursor = selStart - 1;
            } else {
                updated = str.substring(0, str.length() - 1);
                newCursor = updated.length();
            }

            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated);
            boolean ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
            if (ok) {
                Bundle selArgs = new Bundle();
                selArgs.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, newCursor);
                selArgs.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, newCursor);
                target.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selArgs);
            }
            return ok;
        } catch (Exception e) {
            Log.e(TAG, "Backspace injection failed", e);
            return false;
        } finally {
            safeRecycle(target);
        }
    }

    /**
     * Triggers the IME Enter/Search/Go action on the focused node (Android 11 / API 30+).
     */
    public boolean sendEnterOnDisplay(int displayId) {
        AccessibilityNodeInfo target = findEditableNodeOnDisplay(displayId);
        if (target == null) {
            return false;
        }
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                return target.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId());
            }
            return target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        } catch (Exception e) {
            Log.e(TAG, "Enter action failed", e);
            return false;
        } finally {
            safeRecycle(target);
        }
    }

    public boolean performBackAction() {
        return performGlobalAction(GLOBAL_ACTION_BACK);
    }

    public boolean performHomeAction() {
        return performGlobalAction(GLOBAL_ACTION_HOME);
    }

    private void copyToClipboard(String text) {
        try {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText("CastDeck Input", text);
                clipboard.setPrimaryClip(clip);
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to copy text to clipboard", e);
        }
    }

    private AccessibilityNodeInfo findEditableNodeOnDisplay(int displayId) {
        // Prefer per-display windows on Android 11 (API 30+)
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                SparseArray<List<AccessibilityWindowInfo>> allWindows = getWindowsOnAllDisplays();
                if (allWindows != null) {
                    List<AccessibilityWindowInfo> displayWindows = allWindows.get(displayId);
                    AccessibilityNodeInfo found = searchWindowsForEditable(displayWindows);
                    if (found != null) {
                        return found;
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "getWindowsOnAllDisplays lookup failed", e);
            }
        }

        // Fallback: scan flat windows list filtered by displayId when available
        try {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                if (Build.VERSION.SDK_INT >= 30) {
                    for (int i = 0; i < windows.size(); i++) {
                        AccessibilityWindowInfo win = windows.get(i);
                        if (win != null && win.getDisplayId() == displayId) {
                            AccessibilityNodeInfo root = win.getRoot();
                            AccessibilityNodeInfo match = findFocusedOrEditable(root);
                            if (match != null) {
                                return match;
                            }
                            safeRecycle(root);
                        }
                    }
                } else {
                    AccessibilityNodeInfo found = searchWindowsForEditable(windows);
                    if (found != null) {
                        return found;
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "getWindows lookup failed", e);
        }

        // Last-resort fallback: active window root
        try {
            AccessibilityNodeInfo activeRoot = getRootInActiveWindow();
            if (activeRoot != null) {
                AccessibilityNodeInfo match = findFocusedOrEditable(activeRoot);
                if (match != null) {
                    return match;
                }
                safeRecycle(activeRoot);
            }
        } catch (Exception e) {
            Log.w(TAG, "Active window root lookup failed", e);
        }
        return null;
    }

    private AccessibilityNodeInfo searchWindowsForEditable(List<AccessibilityWindowInfo> windows) {
        if (windows == null) {
            return null;
        }
        for (int i = 0; i < windows.size(); i++) {
            AccessibilityWindowInfo window = windows.get(i);
            if (window == null) {
                continue;
            }
            AccessibilityNodeInfo root = window.getRoot();
            if (root == null) {
                continue;
            }
            AccessibilityNodeInfo focused = findFocusedOrEditable(root);
            if (focused != null) {
                return focused;
            }
            safeRecycle(root);
        }
        return null;
    }

    private AccessibilityNodeInfo findFocusedOrEditable(AccessibilityNodeInfo root) {
        if (root == null) {
            return null;
        }
        AccessibilityNodeInfo inputFocus = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (inputFocus != null && inputFocus.isEditable()) {
            return inputFocus;
        }
        if (inputFocus != null && inputFocus != root) {
            safeRecycle(inputFocus);
        }

        AccessibilityNodeInfo anyFocused = findEditableRecursive(root, true);
        if (anyFocused != null) {
            return anyFocused;
        }
        return findEditableRecursive(root, false);
    }

    private AccessibilityNodeInfo findEditableRecursive(AccessibilityNodeInfo node, boolean requireFocused) {
        if (node == null) {
            return null;
        }
        if (node.isEditable() && (!requireFocused || node.isFocused() || node.isAccessibilityFocused())) {
            return node;
        }
        int childCount = node.getChildCount();
        for (int i = 0; i < childCount; i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) {
                continue;
            }
            AccessibilityNodeInfo result = findEditableRecursive(child, requireFocused);
            if (result != null) {
                if (result != child) {
                    safeRecycle(child);
                }
                return result;
            }
            safeRecycle(child);
        }
        return null;
    }

    private void safeRecycle(AccessibilityNodeInfo node) {
        if (node != null && Build.VERSION.SDK_INT < 33) {
            try {
                node.recycle();
            } catch (Exception ignored) {
            }
        }
    }
}
