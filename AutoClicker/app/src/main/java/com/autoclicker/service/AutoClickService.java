package com.autoclicker.service;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Path;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import androidx.core.app.NotificationCompat;

import com.autoclicker.R;
import com.autoclicker.ui.MainActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 自动点击服务 - 多指触控版
 * 支持1-10指同时触控，模拟人手操作
 */
public class AutoClickService extends AccessibilityService {
    
    private static final String TAG = "AutoClickService";
    private static AutoClickService instance;
    
    public static final String CHANNEL_ID = "autoclicker_channel";
    public static final int NOTIFICATION_ID = 1;
    
    // 运行状态
    private static boolean isRunning = false;
    
    // 点击参数
    private static int clickInterval = 1000;
    private static int repeatCount = 0;
    private static int clickDuration = 50;
    private static int roundInterval = 0;
    private static int clickMode = 0;
    private static int touchCount = 1;
    
    // 随机参数
    private static boolean randomOffsetEnabled = true;
    private static int offsetRange = 15;
    private static boolean randomOrderEnabled = true;
    
    private Handler handler;
    private Runnable clickRunnable;
    private int clickCount = 0;
    private int roundCount = 0;
    private boolean shouldStop = false;
    private Random random = new Random();
    
    // 点击点列表
    private List<ClickPoint> clickPoints = new ArrayList<>();
    
    public static class ClickPoint {
        public int x, y;
        
        public ClickPoint(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
    
    public static boolean isRunning() {
        return isRunning;
    }
    
    public static int getClickCount() {
        return instance != null ? instance.clickCount : 0;
    }
    
    public static int getRoundCount() {
        return instance != null ? instance.roundCount : 0;
    }
    
    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        handler = new Handler(Looper.getMainLooper());
        createNotificationChannel();
        Log.d(TAG, "Service created");
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            
            if ("START".equals(action)) {
                clickInterval = intent.getIntExtra("interval", 1000);
                repeatCount = intent.getIntExtra("repeat", 0);
                clickDuration = intent.getIntExtra("duration", 50);
                roundInterval = intent.getIntExtra("round_interval", 0);
                clickMode = intent.getIntExtra("mode", 0);
                touchCount = intent.getIntExtra("touch_count", 1);
                randomOffsetEnabled = intent.getBooleanExtra("random_offset", true);
                offsetRange = intent.getIntExtra("offset_range", 15);
                randomOrderEnabled = intent.getBooleanExtra("random_order", true);
                
                // 限制手指数量
                if (touchCount < 1) touchCount = 1;
                if (touchCount > 10) touchCount = 10;
                
                clickPoints.clear();
                startClicking();
                startForeground(NOTIFICATION_ID, createNotification());
                
            } else if ("STOP".equals(action)) {
                stopClicking();
                stopForeground(STOP_FOREGROUND_REMOVE);
                stopSelf();
                
            } else if ("ADD_POINT".equals(action)) {
                int x = intent.getIntExtra("x", 0);
                int y = intent.getIntExtra("y", 0);
                clickPoints.add(new ClickPoint(x, y));
                Log.d(TAG, "Added point: (" + x + ", " + y + ")");
                
            } else if ("CLEAR_POINTS".equals(action)) {
                clickPoints.clear();
                clickCount = 0;
                roundCount = 0;
                
            } else if ("TEST_MULTI_TOUCH".equals(action)) {
                int testCount = intent.getIntExtra("touch_count", 1);
                testMultiTouch(testCount);
            }
        }
        
        return START_STICKY;
    }
    
    private void testMultiTouch(int fingerCount) {
        // 测试多指触控 - 同时点击屏幕不同位置
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                GestureDescription.Builder builder = new GestureDescription.Builder();
                List<GestureDescription.StrokeDescription> strokes = new ArrayList<>();
                
                // 创建多个触控点
                for (int i = 0; i < fingerCount; i++) {
                    Path path = new Path();
                    // 分散测试点
                    int x = 200 + (i * 100);
                    int y = 500;
                    path.moveTo(x, y);
                    
                    strokes.add(new GestureDescription.StrokeDescription(path, 0, 100));
                }
                
                // 添加所有触控
                for (GestureDescription.StrokeDescription stroke : strokes) {
                    builder.addStroke(stroke);
                }
                
                GestureDescription gesture = builder.build();
                dispatchGesture(gesture, null, null);
                Log.d(TAG, "Multi-touch test: " + fingerCount + " fingers");
                
            } catch (Exception e) {
                Log.e(TAG, "Multi-touch test error: " + e.getMessage());
            }
        }
    }
    
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Auto Clicker",
                NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Auto clicker service");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
    
    private Notification createNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE
        );
        
        Intent stopIntent = new Intent(this, AutoClickService.class);
        stopIntent.setAction("STOP");
        PendingIntent stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        );
        
        String modeText = (clickMode == 1 && touchCount > 1) ? 
            (touchCount + "指模式") : "单点模式";
        
        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🪲 自动点击器 " + (isRunning ? "🟢" : "🔴"))
            .setContentText(modeText + " | 点击: " + clickCount + " | 点: " + clickPoints.size())
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_media_pause, "停止", stopPendingIntent)
            .setOngoing(true)
            .build();
    }
    
    private void updateNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, createNotification());
        }
    }
    
    // Fisher-Yates 洗牌
    private List<ClickPoint> shufflePoints(List<ClickPoint> original) {
        List<ClickPoint> shuffled = new ArrayList<>(original);
        for (int i = shuffled.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            ClickPoint temp = shuffled.get(i);
            shuffled.set(i, shuffled.get(j));
            shuffled.set(j, temp);
        }
        return shuffled;
    }
    
    // 随机偏移
    private int[] getRandomOffset(int x, int y) {
        if (!randomOffsetEnabled) return new int[]{x, y};
        
        double gaussianOffset = random.nextGaussian() * (offsetRange / 3.0);
        int offsetX = (int) (x + gaussianOffset);
        int offsetY = (int) (y + gaussianOffset);
        offsetX = Math.max(0, Math.min(offsetX, 1080));
        offsetY = Math.max(0, Math.min(offsetY, 1920));
        return new int[]{offsetX, offsetY};
    }
    
    private void startClicking() {
        if (isRunning) return;
        if (clickPoints.isEmpty()) {
            Log.w(TAG, "No click points!");
            return;
        }
        
        isRunning = true;
        shouldStop = false;
        clickCount = 0;
        roundCount = 0;
        
        clickRunnable = new Runnable() {
            @Override
            public void run() {
                if (shouldStop) return;
                
                roundCount++;
                
                // 获取点击列表
                List<ClickPoint> pointsToClick;
                if (randomOrderEnabled && clickPoints.size() > 1) {
                    pointsToClick = shufflePoints(clickPoints);
                } else {
                    pointsToClick = new ArrayList<>(clickPoints);
                }
                
                // 多指模式
                if (clickMode == 1 && touchCount > 1) {
                    performMultiTouch(pointsToClick, touchCount);
                } else {
                    // 单指模式 - 顺序点击每个点
                    for (ClickPoint point : pointsToClick) {
                        int[] pos = getRandomOffset(point.x, point.y);
                        performClick(pos[0], pos[1], clickDuration);
                    }
                }
                
                clickCount += Math.min(pointsToClick.size(), touchCount);
                updateNotification();
                
                // 检查重复
                if (repeatCount > 0 && roundCount >= repeatCount) {
                    stopClicking();
                    return;
                }
                
                // 轮次间隔
                if (roundInterval > 0 && roundCount < repeatCount) {
                    handler.postDelayed(this, roundInterval);
                } else {
                    handler.postDelayed(this, clickInterval);
                }
            }
        };
        
        handler.post(clickRunnable);
        Log.d(TAG, "Started: interval=" + clickInterval + ", points=" + clickPoints.size() + 
               ", touchCount=" + touchCount + ", mode=" + clickMode);
    }
    
    /**
     * 多指同时触控
     * 模拟多人同时操作
     */
    private void performMultiTouch(List<ClickPoint> points, int fingers) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                GestureDescription.Builder builder = new GestureDescription.Builder();
                List<GestureDescription.StrokeDescription> strokes = new ArrayList<>();
                
                // 每次取 min(fingers, points.size()) 个点同时点击
                int count = Math.min(fingers, points.size());
                
                for (int i = 0; i < count; i++) {
                    ClickPoint point = points.get(i);
                    int[] pos = getRandomOffset(point.x, point.y);
                    
                    Path path = new Path();
                    path.moveTo(pos[0], pos[1]);
                    
                    strokes.add(new GestureDescription.StrokeDescription(path, 0, clickDuration));
                }
                
                // 添加所有触控笔划
                for (GestureDescription.StrokeDescription stroke : strokes) {
                    builder.addStroke(stroke);
                }
                
                GestureDescription gesture = builder.build();
                boolean result = dispatchGesture(gesture, null, null);
                Log.d(TAG, "Multi-touch: " + count + " fingers, result=" + result);
                
            } catch (Exception e) {
                Log.e(TAG, "Multi-touch error: " + e.getMessage());
            }
        }
    }
    
    /**
     * 单点点击
     */
    private void performClick(int x, int y, int duration) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                GestureDescription.Builder builder = new GestureDescription.Builder();
                Path path = new Path();
                path.moveTo(x, y);
                
                GestureDescription gesture = builder
                    .addStroke(new GestureDescription.StrokeDescription(path, 0, duration))
                    .build();
                
                dispatchGesture(gesture, null, null);
                Log.d(TAG, "Click: (" + x + "," + y + ")");
                
            } catch (Exception e) {
                Log.e(TAG, "Click error: " + e.getMessage());
            }
        }
    }
    
    private void stopClicking() {
        shouldStop = true;
        if (clickRunnable != null) {
            handler.removeCallbacks(clickRunnable);
        }
        isRunning = false;
        clickCount = 0;
        roundCount = 0;
        Log.d(TAG, "Stopped");
    }
    
    @Override
    public void onDestroy() {
        stopClicking();
        instance = null;
        super.onDestroy();
    }
    
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}
    
    @Override
    public void onInterrupt() {
        stopClicking();
    }
}