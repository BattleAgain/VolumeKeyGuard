package cc.minis.volumekeyguard;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.SharedPreferences;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class VolumeBlockAccessibilityService extends AccessibilityService {
    interface VolumeBlockedListener { void onVolumeBlocked(); }
    private static volatile VolumeBlockedListener sListener;
    static void setVolumeBlockedListener(VolumeBlockedListener l) { sListener = l; }

    private boolean blockVolume;
    private long lastBlockedMs;
    private final SharedPreferences.OnSharedPreferenceChangeListener prefListener = (sp, key) -> {
        if (Prefs.KEY_BLOCK_VOLUME.equals(key)) {
            blockVolume = sp.getBoolean(Prefs.KEY_BLOCK_VOLUME, false);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        blockVolume = true;
        Prefs.setBlockVolume(this, true);
        Prefs.sp(this).registerOnSharedPreferenceChangeListener(prefListener);
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.eventTypes = 0;
            setServiceInfo(info);
        }
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (blockVolume && (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                long now = android.os.SystemClock.uptimeMillis();
                if (now - lastBlockedMs >= 2000) {
                    lastBlockedMs = now;
                    VolumeBlockedListener l = sListener;
                    if (l != null) l.onVolumeBlocked();
                }
            }
            return true;
        }
        return super.onKeyEvent(event);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        Prefs.sp(this).unregisterOnSharedPreferenceChangeListener(prefListener);
        super.onDestroy();
    }
}
