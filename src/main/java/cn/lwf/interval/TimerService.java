package cn.lwf.interval;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * 训练期间的前台服务：让计时在退到后台、锁屏后继续走。
 *
 * - 前台服务 + 常驻通知：进程不会被当后台进程回收，通知里显示当前阶段与剩余时间
 * - PARTIAL_WAKE_LOCK：灭屏后 CPU 不休眠，秒级 tick 与语音口令照常触发
 * - 训练暂停 / 结束 / 界面销毁时由 Activity 调用 {@link #stop(Context)} 结束
 */
public class TimerService extends Service {
    static final String CHANNEL = "timer";
    static final int ID = 1001;
    static volatile boolean running;

    PowerManager.WakeLock lock;

    static void start(Context c) {
        if (running) return;
        Intent i = new Intent(c, TimerService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (RuntimeException ignored) {
            // 后台启动前台服务受限时静默降级，计时逻辑本身仍依赖绝对时间，不会错乱
        }
    }

    static void update(Context c, String title, String text, int progress, int max) {
        if (!running) return;
        try {
            NotificationManager m = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (m != null) m.notify(ID, build(c, title, text, progress, max));
        } catch (RuntimeException ignored) {
        }
    }

    static void stop(Context c) {
        if (!running) return;
        try {
            c.stopService(new Intent(c, TimerService.class));
        } catch (RuntimeException ignored) {
        }
    }

    static Notification build(Context c, String title, String text, int progress, int max) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CHANNEL)
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.timer)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false);
        if (max > 0) b.setProgress(max, Math.max(0, Math.min(progress, max)), false);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
            b.setSound(null);
            b.setDefaults(0);
        }
        return b.build();
    }

    @Override public void onCreate() {
        super.onCreate();
        running = true;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager m = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (m != null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "训练计时",
                        NotificationManager.IMPORTANCE_DEFAULT);
                ch.setShowBadge(false);
                ch.setSound(null, null);
                ch.enableVibration(false);
                m.createNotificationChannel(ch);
            }
        }
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "interval:timer");
            lock.setReferenceCounted(false);
            try {
                lock.acquire();
            } catch (RuntimeException ignored) {
            }
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(ID, build(this, "间歇计时器", "训练进行中", 0, 0));
        return START_STICKY;
    }

    @Override public void onDestroy() {
        running = false;
        try {
            if (lock != null && lock.isHeld()) lock.release();
        } catch (RuntimeException ignored) {
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }
}
