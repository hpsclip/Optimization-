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
        public void run() { refresh(); handler.postDelayed(this, 3000); }
    };
    private int cyan = Color.rgb(131,232,255), muted = Color.rgb(176,184,216);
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
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(24,20,68),Color.rgb(7,9,27),Color.rgb(8,28,48)});
        root.setBackground(bg);
        scroll.addView(root);
        setContentView(scroll);

        TextView title = text("OPTIMIZATION",25,Color.WHITE,true);
        title.setLetterSpacing(.13f); root.addView(title);
        TextView subtitle = text("DEVICE PERFORMANCE CENTER",10,cyan,true);
        subtitle.setLetterSpacing(.18f); root.addView(subtitle);
        space(root,22);
        LinearLayout overview = panel(root);
        overview.addView(text("SYSTEM OVERVIEW",11,muted,true));
        overview.addView(text(Build.MANUFACTURER + " " + Build.MODEL,20,Color.WHITE,true));
        overview.addView(text("Android " + Build.VERSION.RELEASE + "  •  API " + Build.VERSION.SDK_INT,12,muted,false));
        space(overview,14);
        ram = text("RAM: Reading…",17,cyan,true); overview.addView(ram);
        storage = text("STORAGE: Reading…",17,cyan,true); overview.addView(storage);
        battery = text("BATTERY: Reading…",17,cyan,true); overview.addView(battery);
        space(root,20);
        TextView section = text("OPTIMIZATION TOOLS",11,cyan,true);
        section.setLetterSpacing(.18f); root.addView(section);
        tool(root,"RUN PERFORMANCE SCAN","Check memory, storage and battery headroom",this::scan);
        tool(root,"STORAGE MANAGER","Review large files and remove selected items",()->open(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        tool(root,"BATTERY SETTINGS","Open Android battery and power controls",()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        tool(root,"APP MANAGEMENT","Review installed apps and permissions",()->open(Settings.ACTION_APPLICATION_SETTINGS));
        LinearLayout output = panel(root);
        output.addView(text("SCAN RESULT",11,cyan,true));
        result = text("Run a scan to check current device headroom.",14,Color.WHITE,false);
        output.addView(result);
        space(root,15);
        root.addView(text("LIVE MONITOR • UPDATES EVERY 3 SECONDS",10,muted,true));
        space(root,6);
        root.addView(text("Uses public Android APIs. It cannot force-clear other apps' RAM or bypass Android protections.",11,muted,false));
    }

    private void refresh() {
        ActivityManager am = (ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        StatFs fs = new StatFs(android.os.Environment.getDataDirectory().getPath());
        BatteryManager bm = (BatteryManager)getSystemService(BATTERY_SERVICE);
        int level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        if (ram != null) ram.setText("RAM USED: " + percent(mi.totalMem-mi.availMem,mi.totalMem) + "  •  " + bytes(mi.availMem) + " available");
        if (storage != null) storage.setText("STORAGE USED: " + percent(fs.getTotalBytes()-fs.getAvailableBytes(),fs.getTotalBytes()) + "  •  " + bytes(fs.getAvailableBytes()) + " free");
        if (battery != null) battery.setText("BATTERY: " + Math.max(0,level) + "%");
    }
    private void scan() {
        ActivityManager am = (ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
        StatFs fs = new StatFs(android.os.Environment.getDataDirectory().getPath());
        int free = (int)(fs.getAvailableBytes()*100/fs.getTotalBytes());
        int ramFree = (int)(mi.availMem*100/mi.totalMem);
        int level = ((BatteryManager)getSystemService(BATTERY_SERVICE)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        String advice = free < 10 ? "Storage is nearly full. Review large files in Storage Manager."
                : ramFree < 15 ? "Available memory is low. Close apps you are finished using or restart if the device feels stuck."
                : level < 20 ? "Battery is low. Consider Battery Saver in Android settings."
                : "No critical storage or memory warning detected. Review battery usage if performance feels unusual.";
        result.setText(advice);
        refresh();
    }
    private void open(String action) {
        try { startActivity(new Intent(action)); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }
    private void tool(LinearLayout root,String name,String detail,Runnable action) {
        LinearLayout card = panel(root); card.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout words = new LinearLayout(this); words.setOrientation(LinearLayout.VERTICAL);
        words.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        words.addView(text(name,14,Color.WHITE,true)); words.addView(text(detail,11,muted,false));
        card.addView(words);
        Button b = new Button(this); b.setText("OPEN"); b.setTextColor(Color.rgb(8,16,32)); b.setTextSize(11);
        b.setBackground(shape(cyan,dp(12))); b.setOnClickListener(v->action.run()); card.addView(b);
    }
    private LinearLayout panel(LinearLayout parent) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(15),dp(14),dp(15),dp(14));
        box.setBackground(shape(Color.rgb(25,29,62),dp(18)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(10);
        parent.addView(box,lp); return box;
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); t.setPadding(0,dp(3),0,dp(3)); return t;
    }
    private GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); d.setStroke(dp(1),Color.argb(35,170,180,255)); return d;
    }
    private void space(LinearLayout p,int h) { android.view.View v=new android.view.View(this); p.addView(v,new LinearLayout.LayoutParams(1,dp(h))); }
    private int dp(int v) { return (int)(v*getResources().getDisplayMetrics().density+.5f); }
    private String bytes(long n) { double g=n/1073741824.0; return g>=1?String.format(Locale.US,"%.1f GB",g):String.format(Locale.US,"%.0f MB",n/1048576.0); }
    private String percent(long used,long total) { return total<=0?"0%":(used*100/total)+"%"; }
}
