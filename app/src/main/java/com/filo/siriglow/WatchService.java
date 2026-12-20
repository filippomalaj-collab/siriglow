package com.filo.siriglow;

import android.accessibilityservice.AccessibilityService;
import android.graphics.PixelFormat;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

public class WatchService extends AccessibilityService {
    private WindowManager wm;
    private GlowService.GlowView glow;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString();
        String cls = e.getClassName() == null ? "" : e.getClassName().toString();
        if (pkg.equals("ai.perplexity.app.android")) {
            if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                if (cls.contains("AssistantActivity")) show(); else hide();
            }
        } else if (!pkg.equals("com.android.systemui")
                && !pkg.equals("com.filo.siriglow")) {
            hide();
        }
    }

    private void show() {
        if (glow != null) return;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        glow = new GlowService.GlowView(this);
        glow.setAlpha(0f);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                -1, -1,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        wm.addView(glow, p);
      glow.post(() -> glow.animate().alpha(1f).setDuration(800).start());
    }

    private void hide() {
        if (glow == null) return;
        final GlowService.GlowView v = glow;
        glow = null;
        v.animate().alpha(0f).setDuration(400).withEndAction(() -> {
            try { wm.removeView(v); } catch (Exception ignored) {}
        }).start();
    }

    @Override
    public void onInterrupt() {
        hide();
    }
}
