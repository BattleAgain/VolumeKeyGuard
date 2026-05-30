package cc.minis.volumekeyguard;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Switch;

public class MainActivity extends Activity {
    private Switch blockSwitch, floatSwitch;
    private TextView status;
    private boolean syncing;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 3);
        }
    }

    private void buildUi() {
        ScrollView root = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(26), dp(22), dp(22));
        root.addView(box);

        TextView title = tv("音量键守卫", 28, 0xFF111827, true);
        box.addView(title);
        TextView sub = tv("禁用损坏的实体音量键；系统设置、快捷面板和软件音量仍可正常调节。", 15, 0xFF566074, false);
        sub.setPadding(0, dp(8), 0, dp(18));
        box.addView(sub);

        floatSwitch = rowSwitch(box, "打开悬浮窗保活", "显示一个可拖动小圆点，并以前台服务提高后台存活率。", Prefs.floating(this));
        blockSwitch = rowSwitch(box, "禁用物理音量键", "需要开启无障碍服务；只拦截实体 Volume Up / Down。", Prefs.blockVolume(this));

        status = tv("", 14, 0xFF374151, false);
        status.setPadding(0, dp(14), 0, dp(14));
        box.addView(status);

        Button overlay = button("打开悬浮窗权限");
        overlay.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        box.addView(overlay);

        Button acc = button("打开无障碍设置");
        acc.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        box.addView(acc);

        Button battery = button("请求忽略电池优化");
        battery.setOnClickListener(v -> requestIgnoreBatteryOptimization());
        box.addView(battery);

        TextView note = tv("MagicOS 建议：如果仍被系统清理，请在多任务界面给本应用上锁；开机、Recovery、无障碍服务被系统关闭时无法拦截物理键。", 13, 0xFF6B7280, false);
        note.setPadding(0, dp(18), 0, 0);
        box.addView(note);

        blockSwitch.setOnCheckedChangeListener((CompoundButton v, boolean on) -> {
            if (syncing) return;
            if (on && !isAccessibilityEnabled()) {
                Prefs.setBlockVolume(this, false);
                Toast.makeText(this, "请先开启“音量键守卫”无障碍服务", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                refresh();
                return;
            }
            Prefs.setBlockVolume(this, on);
            refresh();
        });
        floatSwitch.setOnCheckedChangeListener((CompoundButton v, boolean on) -> {
            Prefs.setFloating(this, on);
            if (on) {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, "请授予悬浮窗权限", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                } else startFgService(new Intent(this, FloatingGuardService.class));
            } else stopService(new Intent(this, FloatingGuardService.class));
            refresh();
        });
        setContentView(root);
    }

    private Switch rowSwitch(LinearLayout box, String a, String b, boolean checked) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackgroundColor(0xFFF3F6FF);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.setMargins(0, 0, 0, dp(12));
        box.addView(card, cp);
        Switch sw = new Switch(this);
        sw.setText(a);
        sw.setTextSize(18);
        sw.setTextColor(0xFF111827);
        sw.setChecked(checked);
        card.addView(sw);
        TextView desc = tv(b, 13, 0xFF667085, false);
        desc.setPadding(0, dp(6), 0, 0);
        card.addView(desc);
        return sw;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(s);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48));
        lp.setMargins(0, dp(8), 0, 0);
        b.setLayoutParams(lp);
        return b;
    }

    private TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setLineSpacing(2, 1.05f);
        return t;
    }

    private void refresh() {
        boolean acc = isAccessibilityEnabled();
        boolean overlay = Settings.canDrawOverlays(this);
        if (acc && !Prefs.blockVolume(this)) {
            Prefs.setBlockVolume(this, true);
        }
        if (!acc && Prefs.blockVolume(this)) {
            Prefs.setBlockVolume(this, false);
        }
        if (overlay && !Prefs.floating(this)) {
            Prefs.setFloating(this, true);
        }
        if (!overlay && Prefs.floating(this)) {
            Prefs.setFloating(this, false);
        }
        syncing = true;
        blockSwitch.setChecked(Prefs.blockVolume(this) && acc);
        floatSwitch.setChecked(Prefs.floating(this));
        syncing = false;
        if (Prefs.floating(this) && overlay) startFgService(new Intent(this, FloatingGuardService.class));
        status.setText("状态：无障碍=" + (acc ? "已开启" : "未开启") + "；悬浮窗=" + (overlay ? "已授权" : "未授权") + "；实体音量键=" + (Prefs.blockVolume(this) && acc ? "已禁用" : "未接管"));
    }

    private void startFgService(Intent intent) {
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void requestIgnoreBatteryOptimization() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
            try {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
                return;
            } catch (Throwable ignored) {}
        }
        Toast.makeText(this, "已忽略或系统不支持弹窗请求", Toast.LENGTH_SHORT).show();
    }

    private boolean isAccessibilityEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (TextUtils.isEmpty(enabled)) return false;
        ComponentName me = new ComponentName(this, VolumeBlockAccessibilityService.class);
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabled);
        while (splitter.hasNext()) {
            ComponentName cn = ComponentName.unflattenFromString(splitter.next());
            if (me.equals(cn)) return true;
        }
        return false;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
