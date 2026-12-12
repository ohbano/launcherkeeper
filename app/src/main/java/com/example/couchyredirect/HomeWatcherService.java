package com.example.couchyredirect;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * Watches which app comes to the foreground. When the stock Android TV home
 * screen appears, it opens the app chosen in the picker instead.
 */
public class HomeWatcherService extends AccessibilityService {

    private static final String[] KNOWN_HOMES = {
            "com.google.android.tvlauncher",
            "com.google.android.leanbacklauncher",
            "com.google.android.tvrecommendations",
            "com.amazon.tv.launcher"
    };

    private long lastLaunch = 0;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        CharSequence cs = event.getPackageName();
        if (cs == null) return;
        String pkg = cs.toString();

        String target = Launch.getTarget(this);
        if (target == null) return;
        if (pkg.equals(target) || pkg.equals(getPackageName())) return;
        if (!homePackages().contains(pkg)) return;

        long now = SystemClock.uptimeMillis();
        if (now - lastLaunch < 1500) return; // avoid loops / double events
        lastLaunch = now;

        Launch.open(this, target);
    }

    private Set<String> homePackages() {
        Set<String> set = new HashSet<>();
        for (String k : KNOWN_HOMES) set.add(k);
        PackageManager pm = getPackageManager();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : pm.queryIntentActivities(home, 0)) {
            set.add(ri.activityInfo.packageName);
        }
        return set;
    }

    @Override
    public void onInterrupt() { }
}
