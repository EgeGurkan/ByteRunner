package com.brouken.runner.xiaomi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class WakeService extends Service {
    public static final String ACTION_START = "com.brouken.runner.xiaomi.START";
    public static final String ACTION_STOP = "com.brouken.runner.xiaomi.STOP";
    public static final String ACTION_PROGRESS = "com.brouken.runner.xiaomi.PROGRESS";

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_DELAY_MS = "delay_ms";
    public static final String EXTRA_LANG = "lang";

    public static final String EXTRA_STATUS = "status";
    public static final String EXTRA_RUNNING = "running";

    public static final int MODE_SLEEPING_OR_STOPPED = 0;
    public static final int MODE_ALL_USER_APPS = 1;

    private static final String CHANNEL_ID = "runner_wake_channel";
    private static final int NOTIF_ID = 1001;
    private static final String PLAY_STORE_PKG = "com.android.vending";

    public static volatile boolean isRunning = false;
    public static volatile String lastStatus = "";

    private Handler handler;
    private List<String> targetPackages = new ArrayList<>();
    private int currentIndex = 0;
    private int delayMs = 2000;
    private boolean isEn = false;
    private int wokeCount = 0;
    private int stillStoppedCount = 0;

    private WindowManager windowManager;
    private TextView overlayBadge;

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createNotificationChannel();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String lang = intent.getStringExtra(EXTRA_LANG);
        if (lang != null) {
            isEn = "en".equals(lang);
        }

        String action = intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopRun(isEn ? "Stopped by user." : "İşlem kullanıcı tarafından durduruldu.");
            return START_NOT_STICKY;
        }

        startForegroundSafe(isEn ? "Preparing..." : "Hazırlanıyor...");

        if (isRunning) {
            return START_NOT_STICKY;
        }

        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            stopRun(isEn
                    ? "Enable 'Display over other apps' first."
                    : "Önce 'Diğer uygulamaların üzerinde göster' iznini açmalısın.");
            return START_NOT_STICKY;
        }

        int mode = intent.getIntExtra(EXTRA_MODE, MODE_SLEEPING_OR_STOPPED);
        delayMs = intent.getIntExtra(EXTRA_DELAY_MS, 2000);
        if (delayMs < 600) delayMs = 600;

        targetPackages = collectTargetPackages(this, mode);
        currentIndex = 0;
        wokeCount = 0;
        stillStoppedCount = 0;

        if (targetPackages.isEmpty()) {
            isRunning = false;
            String msg = isEn
                    ? "No sleeping/stopped apps found. Opening Play Store..."
                    : "Uyuyan/durdurulmuş uygulama bulunamadı. Play Store açılıyor...";
            broadcastStatus(msg, false);
            openPlayStoreUpdates();
            stopRun(msg);
            return START_NOT_STICKY;
        }

        isRunning = true;
        showOverlay("Byte Runner: 0/" + targetPackages.size());
        updateNotification(isEn
                ? "Starting: " + targetPackages.size() + " apps"
                : "Başlatılıyor: " + targetPackages.size() + " uygulama");
        broadcastStatus(isEn
                ? "Waking " + targetPackages.size() + " apps..."
                : targetPackages.size() + " uygulama sırayla uyandırılıyor...", true);
        handler.postDelayed(stepRunnable, 400);
        return START_NOT_STICKY;
    }

    private final Runnable stepRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isRunning) return;

            if (currentIndex > 0) {
                String prevPkg = targetPackages.get(currentIndex - 1);
                if (isPackageStoppedOrDisabled(prevPkg)) {
                    stillStoppedCount++;
                } else {
                    wokeCount++;
                }
            }

            if (currentIndex < targetPackages.size()) {
                String pkg = targetPackages.get(currentIndex);
                String label = getAppLabel(pkg);
                int num = currentIndex + 1;
                String msg = (isEn ? "Waking (" : "Uyandırılıyor (") + num + "/" + targetPackages.size() + "): " + label;
                updateOverlay(num + "/" + targetPackages.size() + " • " + label);
                updateNotification(msg);
                broadcastStatus(msg, true);
                launchPackage(pkg);
                currentIndex++;
                handler.postDelayed(this, delayMs);
            } else {
                finishAndOpenPlayStore();
            }
        }
    };

    private void finishAndOpenPlayStore() {
        String summary;
        if (isEn) {
            summary = "Done! Woke: " + wokeCount + "/" + targetPackages.size();
            if (stillStoppedCount > 0) {
                summary += " (" + stillStoppedCount + " could not open)";
            }
            summary += ". Opening Play Store...";
        } else {
            summary = "Tamamlandı! Uyandırılan: " + wokeCount + "/" + targetPackages.size();
            if (stillStoppedCount > 0) {
                summary += " (" + stillStoppedCount + " uygulama açılamadı)";
            }
            summary += ". Play Store açılıyor...";
        }
        final String finalSummary = summary;
        updateOverlay(isEn ? "Opening Play Store..." : "Play Store açılıyor...");
        updateNotification(finalSummary);
        broadcastStatus(finalSummary, true);

        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                openPlayStoreUpdates();
                stopRun(finalSummary);
            }
        }, 1200);
    }

    private void stopRun(String finalMessage) {
        isRunning = false;
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        removeOverlay();
        broadcastStatus(finalMessage, false);
        try {
            stopForeground(true);
        } catch (Throwable ignored) {}
        stopSelf();
    }

    private void showOverlay(String text) {
        if (windowManager == null || overlayBadge != null) return;
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return;
        try {
            float d = getResources().getDisplayMetrics().density;
            TextView tv = new TextView(this);
            tv.setText(text);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(12);
            int ph = (int) (12 * d);
            int pv = (int) (6 * d);
            tv.setPadding(ph, pv, ph, pv);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#E6141416"));
            bg.setStroke((int) (1 * d), Color.parseColor("#D91E2A"));
            bg.setCornerRadius(20 * d);
            tv.setBackground(bg);

            int type = Build.VERSION.SDK_INT >= 26
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
            );
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.y = (int) (36 * d);
            windowManager.addView(tv, lp);
            overlayBadge = tv;
        } catch (Throwable ignored) {}
    }

    private void updateOverlay(String text) {
        if (overlayBadge != null) {
            try {
                overlayBadge.setText(text);
            } catch (Throwable ignored) {}
        }
    }

    private void removeOverlay() {
        if (windowManager != null && overlayBadge != null) {
            try {
                windowManager.removeView(overlayBadge);
            } catch (Throwable ignored) {}
            overlayBadge = null;
        }
    }

    private void launchPackage(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
            if (launchIntent != null) {
                launchIntent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                                | Intent.FLAG_ACTIVITY_NO_ANIMATION
                );
                startActivity(launchIntent);
            }
        } catch (Throwable ignored) {}
    }

    private void openPlayStoreUpdates() {
        PackageManager pm = getPackageManager();
        try {
            Intent intent = new Intent("com.google.android.finsky.VIEW_MY_DOWNLOADS");
            intent.setPackage(PLAY_STORE_PKG);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            if (intent.resolveActivity(pm) != null) {
                startActivity(intent);
                return;
            }
        } catch (Throwable ignored) {}

        try {
            Intent fallback = pm.getLaunchIntentForPackage(PLAY_STORE_PKG);
            if (fallback != null) {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(fallback);
            }
        } catch (Throwable ignored) {}
    }

    private boolean isPackageStoppedOrDisabled(String pkg) {
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
            boolean stopped = (ai.flags & ApplicationInfo.FLAG_STOPPED) != 0;
            boolean suspended = Build.VERSION.SDK_INT >= 24 && (ai.flags & ApplicationInfo.FLAG_SUSPENDED) != 0;
            return !ai.enabled || stopped || suspended;
        } catch (Throwable e) {
            return false;
        }
    }

    private String getAppLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(ai);
            return label != null ? label.toString() : pkg;
        } catch (Throwable e) {
            return pkg;
        }
    }

    public static List<String> collectTargetPackages(android.content.Context ctx, int mode) {
        List<String> result = new ArrayList<>();
        PackageManager pm = ctx.getPackageManager();
        String selfPkg = ctx.getPackageName();

        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS);
        for (ApplicationInfo ai : apps) {
            if (ai.packageName == null || ai.packageName.equals(selfPkg) || ai.packageName.equals(PLAY_STORE_PKG)) {
                continue;
            }
            boolean isSystem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean isUpdatedSystem = (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            if (isSystem && !isUpdatedSystem) {
                continue;
            }

            boolean isDisabled = !ai.enabled;
            boolean isStopped = (ai.flags & ApplicationInfo.FLAG_STOPPED) != 0;
            boolean isSuspended = Build.VERSION.SDK_INT >= 24 && (ai.flags & ApplicationInfo.FLAG_SUSPENDED) != 0;

            boolean matchesMode = (mode == MODE_ALL_USER_APPS) || (isDisabled || isStopped || isSuspended);
            if (!matchesMode) {
                continue;
            }

            Intent launchIntent = pm.getLaunchIntentForPackage(ai.packageName);
            if (launchIntent != null) {
                result.add(ai.packageName);
            }
        }
        return result;
    }

    private void broadcastStatus(String status, boolean running) {
        lastStatus = status;
        Intent i = new Intent(ACTION_PROGRESS);
        i.setPackage(getPackageName());
        i.putExtra(EXTRA_STATUS, status);
        i.putExtra(EXTRA_RUNNING, running);
        sendBroadcast(i);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Byte Runner",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    private void startForegroundSafe(String text) {
        try {
            startForeground(NOTIF_ID, buildNotification(text));
        } catch (Throwable ignored) {}
    }

    private void updateNotification(String text) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify(NOTIF_ID, buildNotification(text));
            }
        } catch (Throwable ignored) {}
    }

    private Notification buildNotification(String text) {
        Intent stopIntent = new Intent(this, WakeService.class);
        stopIntent.setAction(ACTION_STOP);
        stopIntent.putExtra(EXTRA_LANG, isEn ? "en" : "tr");
        int piFlags = Build.VERSION.SDK_INT >= 23
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent stopPi = PendingIntent.getService(this, 0, stopIntent, piFlags);

        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 1, openIntent, piFlags);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        return builder
                .setContentTitle("Byte Runner")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setOngoing(true)
                .setContentIntent(openPi)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, isEn ? "Stop" : "Durdur", stopPi)
                .build();
    }
}
