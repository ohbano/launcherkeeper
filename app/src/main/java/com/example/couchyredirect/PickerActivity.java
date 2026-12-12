package com.example.couchyredirect;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Choose which app opens when the Android TV home screen appears. */
public class PickerActivity extends Activity {

    private static class Entry {
        String pkg;
        String label;
        Drawable icon;
    }

    private final List<Entry> apps = new ArrayList<>();
    private TextView sub;
    private BaseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadApps();

        int pad = dp(24);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#101418"));
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Choose the app to open instead of the Android TV home");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setPadding(0, 0, 0, dp(8));
        root.addView(title);

        sub = new TextView(this);
        sub.setTextColor(Color.LTGRAY);
        sub.setTextSize(16);
        sub.setPadding(0, 0, 0, dp(16));
        root.addView(sub);

        ListView list = new ListView(this);
        adapter = new Adapter();
        list.setAdapter(adapter);
        list.setDivider(null);
        list.setSelector(new ColorDrawable(Color.parseColor("#33FFFFFF")));
        list.setOnItemClickListener((parent, view, position, id) -> {
            if (position == 0) {
                openAccessibilitySettings();
                return;
            }
            Entry e = apps.get(position - 1);
            Launch.setTarget(this, e.pkg);
            Toast.makeText(this, e.label + " will open when the TV home appears",
                    Toast.LENGTH_LONG).show();
            refresh();
        });
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        list.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String current = Launch.getTarget(this);
        String chosen = current == null ? "No app chosen yet" : "Chosen app: " + labelFor(current);
        String svc = isServiceEnabled() ? "Service is ON" : "Service is OFF - select the first item to turn it on";
        sub.setText(chosen + "\n" + svc);
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        String me = new ComponentName(this, HomeWatcherService.class).flattenToString();
        String meShort = new ComponentName(this, HomeWatcherService.class).flattenToShortString();
        TextUtils.SimpleStringSplitter sp = new TextUtils.SimpleStringSplitter(':');
        sp.setString(enabled);
        while (sp.hasNext()) {
            String s = sp.next();
            if (s.equalsIgnoreCase(me) || s.equalsIgnoreCase(meShort)) return true;
        }
        return false;
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(this,
                    "Open Settings > Device Preferences > Accessibility and turn on Home Redirect",
                    Toast.LENGTH_LONG).show();
        }
    }

    private String labelFor(String pkg) {
        for (Entry e : apps) if (e.pkg.equals(pkg)) return e.label;
        return pkg;
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Map<String, Entry> map = new LinkedHashMap<>();
        String[] cats = {
                Intent.CATEGORY_LEANBACK_LAUNCHER,
                Intent.CATEGORY_LAUNCHER,
                Intent.CATEGORY_HOME
        };
        for (String cat : cats) {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo ri : pm.queryIntentActivities(i, 0)) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || map.containsKey(pkg)) continue;
                Entry e = new Entry();
                e.pkg = pkg;
                e.label = String.valueOf(ri.loadLabel(pm));
                e.icon = ri.loadIcon(pm);
                map.put(pkg, e);
            }
        }
        apps.addAll(map.values());
        Collections.sort(apps, new Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return apps.size() + 1; }
        @Override public Object getItem(int p) { return p == 0 ? null : apps.get(p - 1); }
        @Override public long getItemId(int p) { return p; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            ImageView icon;
            TextView text;
            if (convertView == null) {
                row = new LinearLayout(PickerActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(12), dp(16), dp(12));
                icon = new ImageView(PickerActivity.this);
                icon.setId(1);
                row.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));
                text = new TextView(PickerActivity.this);
                text.setId(2);
                text.setTextSize(20);
                text.setPadding(dp(16), 0, 0, 0);
                row.addView(text);
            } else {
                row = (LinearLayout) convertView;
                icon = row.findViewById(1);
                text = row.findViewById(2);
            }
            if (position == 0) {
                icon.setVisibility(View.GONE);
                text.setPadding(0, 0, 0, 0);
                text.setTypeface(null, Typeface.BOLD);
                text.setTextColor(Color.parseColor("#7CC4FF"));
                text.setText(isServiceEnabled()
                        ? "Accessibility service: ON (select to open settings)"
                        : "Turn on the accessibility service (select here)");
            } else {
                Entry e = apps.get(position - 1);
                icon.setVisibility(View.VISIBLE);
                icon.setImageDrawable(e.icon);
                text.setPadding(dp(16), 0, 0, 0);
                text.setTypeface(null, Typeface.NORMAL);
                boolean chosen = e.pkg.equals(Launch.getTarget(PickerActivity.this));
                text.setTextColor(chosen ? Color.parseColor("#8BE28B") : Color.WHITE);
                text.setText(chosen ? e.label + "  (chosen)" : e.label);
            }
            return row;
        }
    }
}
