package com.filo.siriglow;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public class WatchService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (e.getPackageName() == null) return;
        Toast.makeText(this, e.getPackageName() + " / " + e.getClassName(),
                Toast.LENGTH_LONG).show();
    }

    @Override
    public void onInterrupt() {}
}
