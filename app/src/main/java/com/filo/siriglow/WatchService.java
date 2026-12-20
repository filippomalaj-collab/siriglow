package com.filo.siriglow;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

public class WatchService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        startForegroundService(new Intent(this, GlowService.class));
    }

    @Override
    public void onInterrupt() {}
}
