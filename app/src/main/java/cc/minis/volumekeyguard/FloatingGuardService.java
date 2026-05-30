package cc.minis.volumekeyguard;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class FloatingGuardService extends Service {
    private static final String CHANNEL = "guard";
    private static final int NOTIFICATION_ID = 7;
    private static final String ACTION_STOP = "cc.minis.volumekeyguard.ACTION_STOP_FLOATING";
    private WindowManager wm;
    private View bubble;
    private WindowManager.LayoutParams lp;
    private float downX, downY;
    private int startX, startY;
    private long lastFlashMs;
    private Notification cachedNotification;
    private boolean channelCreated;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean pendingFlash;
    private final VolumeBlockAccessibilityService.VolumeBlockedListener volumeListener = () -> {
        if (!pendingFlash) {
            pendingFlash = true;
            mainHandler.post(this::flashBubble);
        }
    };

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        VolumeBlockAccessibilityService.setVolumeBlockedListener(volumeListener);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        if (!Prefs.floating(this) || !Settings.canDrawOverlays(this)) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        startForeground(NOTIFICATION_ID, notification());
        showBubble();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        VolumeBlockAccessibilityService.setVolumeBlockedListener(null);
        if (wm != null && bubble != null) {
            bubble.animate().cancel();
            try { wm.removeView(bubble); } catch (Throwable ignored) {}
            bubble = null;
        }
        super.onDestroy();
    }

    private Notification notification() {
        if (cachedNotification != null) return cachedNotification;
        if (!channelCreated && Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            NotificationChannel ch = new NotificationChannel(CHANNEL, "音量键守卫", NotificationManager.IMPORTANCE_MIN);
            ch.setDescription("保持悬浮窗与音量键守卫后台运行");
            nm.createNotificationChannel(ch);
            channelCreated = true;
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        cachedNotification = b.setContentTitle("音量键守卫运行中")
                .setContentText("悬浮窗保活已开启")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
                .setOngoing(true)
                .build();
        return cachedNotification;
    }

    private void showBubble() {
        if (bubble != null || !Settings.canDrawOverlays(this)) return;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        TextView v = new TextView(this);
        v.setText("🔇");
        v.setTextSize(20);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(Color.WHITE);
        v.setBackgroundColor(Color.TRANSPARENT);
        v.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        int size = dp(30);
        lp = new WindowManager.LayoutParams(size, size,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = dp(12);
        lp.y = dp(160);
        v.setOnTouchListener((view, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getRawX(); downY = ev.getRawY(); startX = lp.x; startY = lp.y; return true;
                case MotionEvent.ACTION_MOVE:
                    int nextX = startX + Math.round(ev.getRawX() - downX);
                    int nextY = startY + Math.round(ev.getRawY() - downY);
                    if (nextX != lp.x || nextY != lp.y) {
                        lp.x = nextX;
                        lp.y = nextY;
                        wm.updateViewLayout(bubble, lp);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (Math.abs(ev.getRawX() - downX) < 6 && Math.abs(ev.getRawY() - downY) < 6) {
                        Intent i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    }
                    return true;
            }
            return true;
        });
        bubble = v;
        wm.addView(bubble, lp);
    }

    private void flashBubble() {
        pendingFlash = false;
        if (bubble == null) return;
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastFlashMs < 2000) return;
        lastFlashMs = now;
        bubble.animate().cancel();
        bubble.setAlpha(0.3f);
        bubble.animate()
                .alpha(1f)
                .setDuration(180)
                .start();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
