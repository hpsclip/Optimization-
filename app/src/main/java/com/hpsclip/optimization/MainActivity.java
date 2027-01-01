package com.hpsclip.optimization;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView ram, storage, battery, result;
    private final Runnable updater = new Runnable() {
        public void run() { refresh(); handler.postDelayed(this, 5000); }
    };
    private final int cyan = Color.rgb(131,232,255);
    private final int muted = Color.rgb(176,184,216);

    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8,10,28));
        getWindow().setNavigationBarColor(Color.rgb(8,10,28));
        buildUi();
        refresh();
    }
    protected void onResume() { super.onResume(); handler.removeCallbacks(updater); handler.post(updater); }
    protected void onPause() { handler.removeCallbacks(updater); super.onPause(); }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(22),dp(18),dp(30));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(24,20,68),Color.rgb(7,9,27),Color.rgb(8,28,48)}));
        scroll.addView(root);
        setContentView(scroll);

        TextView title = text("OPTIMIZATION",25,Color.WHITE,true);
        title.setLetterSpacing(.10f); root.addView(title);
        root.addView(text("DEVICE TOOLS",11,cyan,true));
        space(root,20);

        LinearLayout overview = panel(root);
        overview.addView(text("YOUR DEVICE",11,muted,true));
        overview.addView(text(Build.MANUFACTURER + " " + Build.MODEL,19,Color.WHITE,true));
        overview.addView(text("Android " + Build.VERSION.RELEASE,12,muted,false));
        space(overview,12);
        ram = text("Memory: reading…",15,cyan,true); overview.addView(ram);
        storage = text("Storage: reading…",15,cyan,true); overview.addView(storage);
        battery = text("Battery: reading…",15,cyan,true); overview.addView(battery);

        space(root,16);
        heading(root,"QUICK ACTIONS");
        tool(root,"Free up storage","Open Android's storage cleanup screen",()->open("android.os.storage.action.MANAGE_STORAGE"));
        tool(root,"Battery settings","Check battery use and turn on Battery Saver",()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        tool(root,"Installed apps","Uninstall apps or review app storage",()->open(Settings.ACTION_APPLICATION_SETTINGS));
        tool(root,"This app's settings","Open Optimization's Android app settings",()->open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:"+getPackageName()));

        space(root,8);
        heading(root,"DEVICE CHECK");
        LinearLayout output = panel(root);
        result = text("Tap CHECK DEVICE to see whether storage, memory or battery needs attention.",14,Color.WHITE,false);
        output.addView(result);
        Button scan = new Button(this);
        scan.setText("CHECK DEVICE");
        scan.setTextColor(Color.rgb(8,16,32));
        scan.setTextSize(12);
        scan.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        scan.setBackground(shape(cyan,dp(12)));
        scan.setOnClickListener(v->scan());
        output.addView(scan,new LinearLayout.LayoutParams(-1,dp(48)));

        space(root,10);
        root.addView(text("Stats refresh every 5 seconds.",11,muted,false));
        root.addView(text("Android controls what apps can change. This app won't claim to clear other apps' memory or boost hardware speed.",11,muted,false));
    }

    private void refresh() {
        ActivityManager am = (ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        StatFs fs = new StatFs(android.os.Environment.getDataDirectory().getPath());
        BatteryManager bm = (BatteryManager)getSystemService(BATTERY_SERVICE);
        int level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        if (ram != null) ram.setText("Memory in use: " + percent(mi.totalMem-mi.availMem,mi.totalMem) + "  ·  " + bytes(mi.availMem) + " available");
        if (storage != null) storage.setText("Storage used: " + percent(fs.getTotalBytes()-fs.getAvailableBytes(),fs.getTotalBytes()) + "  ·  " + bytes(fs.getAvailableBytes()) + " free");
        if (battery != null) battery.setText("Battery: " + (level < 0 ? "Unavailable" : level + "%"));
    }

    private void scan() {
        ActivityManager am = (ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        StatFs fs = new StatFs(android.os.Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes(), available = fs.getAvailableBytes();
        int level = ((BatteryManager)getSystemService(BATTERY_SERVICE)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        int storageFree = total <= 0 ? 100 : (int)(available*100/total);
        int memoryFree = mi.totalMem <= 0 ? 100 : (int)(mi.availMem*100/mi.totalMem);
        StringBuilder advice = new StringBuilder();
        if (storageFree < 12) advice.append("Storage is running low. Open Free up storage and remove files or apps you no longer need. ");
        else advice.append("Storage has room available. ");
        if (memoryFree < 12) advice.append("Available memory is low. Close apps you're not using; Android manages background memory automatically. ");
        else advice.append("Memory looks okay. ");
        if (level >= 0 && level < 20) advice.append("Battery is low. Turn on Battery Saver in Battery settings.");
        else advice.append("No low-battery warning.");
        result.setText(advice.toString());
        refresh();
    }

    private void open(String action) {
        try { startActivity(new Intent(action)); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }
    private void open(String action,String data) {
        try { startActivity(new Intent(action, android.net.Uri.parse(data))); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }
    private void heading(LinearLayout root,String name) {
        TextView t=text(name,11,cyan,true); t.setLetterSpacing(.15f); root.addView(t); space(root,7);
    }
    private void tool(LinearLayout root,String name,String detail,Runnable action) {
        LinearLayout card=panel(root); card.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout words=new LinearLayout(this); words.setOrientation(LinearLayout.VERTICAL);
        words.setGravity(Gravity.CENTER_VERTICAL);
        words.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        words.addView(text(name,14,Color.WHITE,true));
        words.addView(text(detail,11,muted,false));
        card.addView(words);
        Button b=new Button(this); b.setText("OPEN"); b.setTextColor(Color.rgb(8,16,32)); b.setTextSize(10);
        b.setBackground(shape(cyan,dp(10))); b.setOnClickListener(v->action.run());
        card.addView(b);
    }
    private LinearLayout panel(LinearLayout parent) {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14),dp(13),dp(14),dp(13)); box.setBackground(shape(Color.rgb(25,29,62),dp(17)));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(9);
        parent.addView(box,lp); return box;
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setPadding(0,dp(3),0,dp(3)); return t;
    }
    private GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        d.setStroke(dp(1),Color.argb(35,170,180,255)); return d;
    }
    private void space(LinearLayout p,int h) {
        android.view.View v=new android.view.View(this); p.addView(v,new LinearLayout.LayoutParams(1,dp(h)));
    }
    private int dp(int v) { return (int)(v*getResources().getDisplayMetrics().density+.5f); }
    private String bytes(long n) {
        double g=n/1073741824.0;
        return g>=1?String.format(Locale.US,"%.1f GB",g):String.format(Locale.US,"%.0f MB",n/1048576.0);
    }
    private String percent(long used,long total) { return total<=0?"0%":(used*100/total)+"%"; }
}
