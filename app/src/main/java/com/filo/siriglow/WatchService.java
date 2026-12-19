package com.filo.siriglow;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public class WatchService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString();
        if (pkg.contains("perplexity")) {
            Toast.makeText(this, pkg + " / " + e.getClassName(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onInterrupt() {}
}
