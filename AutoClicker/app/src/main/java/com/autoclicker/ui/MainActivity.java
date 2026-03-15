package com.autoclicker.ui;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.autoclicker.R;
import com.autoclicker.service.AutoClickService;

import java.util.ArrayList;
import java.util.List;

/**
 * 主界面 - 完整版
 */
public class MainActivity extends AppCompatActivity {
    
    // 参数输入
    private EditText etInterval, etRepeat, etDuration, etRoundInterval, etOffsetRange, etTouchCount;
    // 按钮
    private Button btnStart, btnStop, btnAddPoint, btnClearPoints, btnSettings;
    private Button btnCheckPermission, btnCheckOverlay, btnCheckAccessibility, btnFingerTest;
    // 状态
    private TextView tvStatus, tvPointCount, tvClickCount, tvRoundCount, tvFingerStatus;
    // 容器
    private LinearLayout pointsContainer;
    // 选项
    private CheckBox checkRandomOffset, checkRandomOrder, checkMultiTouch;
    
    // 点击点存储
    private ArrayList<int[]> localPoints = new ArrayList<>();
    
    // 刷新UI的Handler
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable updateRunnable;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 保持屏幕常亮
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        
        setContentView(R.layout.activity_main);
        
        initViews();
        setupListeners();
        checkAllPermissions();
        startUIUpdate();
    }
    
    private void initViews() {
        // 参数输入
        etInterval = findViewById(R.id.et_interval);
        etRepeat = findViewById(R.id.et_repeat);
        etDuration = findViewById(R.id.et_duration);
        etRoundInterval = findViewById(R.id.et_round_interval);
        etOffsetRange = findViewById(R.id.et_offset_range);
        etTouchCount = findViewById(R.id.et_touch_count);
        
        // 按钮
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);
        btnAddPoint = findViewById(R.id.btn_add_point);
        btnClearPoints = findViewById(R.id.btn_clear_points);
        btnSettings = findViewById(R.id.btn_settings);
        btnCheckPermission = findViewById(R.id.btn_check_permission);
        btnCheckOverlay = findViewById(R.id.btn_check_overlay);
        btnCheckAccessibility = findViewById(R.id.btn_check_accessibility);
        btnFingerTest = findViewById(R.id.btn_finger_test);
        
        // 状态
        tvStatus = findViewById(R.id.tv_status);
        tvPointCount = findViewById(R.id.tv_point_count);
        tvClickCount = findViewById(R.id.tv_click_count);
        tvRoundCount = findViewById(R.id.tv_round_count);
        tvFingerStatus = findViewById(R.id.tv_finger_status);
        
        // 容器
        pointsContainer = findViewById(R.id.points_container);
        
        // 选项
        checkRandomOffset = findViewById(R.id.check_random_offset);
        checkRandomOrder = findViewById(R.id.check_random_order);
        checkMultiTouch = findViewById(R.id.check_multi_touch);
        
        // 默认值
        etInterval.setText("1000");
        etRepeat.setText("0");
        etDuration.setText("50");
        etRoundInterval.setText("0");
        etOffsetRange.setText("15");
        etTouchCount.setText("1");
        checkRandomOffset.setChecked(true);
        checkRandomOrder.setChecked(true);
        checkMultiTouch.setChecked(false);
        
        updateFingerStatus(1);
    }
    
    private void setupListeners() {
        // 开始
        btnStart.setOnClickListener(v -> {
            if (!checkAllPermissions()) {
                showPermissionDialog();
                return;
            }
            if (localPoints.isEmpty()) {
                Toast.makeText(this, "请先添加点击点", Toast.LENGTH_SHORT).show();
                return;
            }
            startClicking();
        });
        
        // 停止
        btnStop.setOnClickListener(v -> stopClicking());
        
        // 添加点
        btnAddPoint.setOnClickListener(v -> openPositionPicker());
        
        // 清除点
        btnClearPoints.setOnClickListener(v -> clearPoints());
        
        // 设置 - 悬浮窗
        btnSettings.setOnClickListener(v -> openOverlaySettings());
        
        // 检查无障碍
        btnCheckAccessibility.setOnClickListener(v -> openAccessibilitySettings());
        
        // 检查悬浮窗
        btnCheckOverlay.setOnClickListener(v -> openOverlaySettings());
        
        // 检查权限
        btnCheckPermission.setOnClickListener(v -> checkAllPermissionsUI());
        
        // 多指测试
        btnFingerTest.setOnClickListener(v -> testMultiTouch());
        
        // 多指开关变化
        checkMultiTouch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                etTouchCount.setEnabled(true);
                updateFingerStatus(Integer.parseInt(etTouchCount.getText().toString()));
            } else {
                etTouchCount.setEnabled(false);
                updateFingerStatus(1);
            }
        });
        
        etTouchCount.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                updateFingerStatus(Integer.parseInt(etTouchCount.getText().toString()));
            }
        });
    }
    
    private void updateFingerStatus(int count) {
        if (checkMultiTouch.isChecked()) {
            tvFingerStatus.setText("多指模式: " + count + "指");
            tvFingerStatus.setTextColor(0xFF4ECDC4);
        } else {
            tvFingerStatus.setText("单指模式");
            tvFingerStatus.setTextColor(0xFFA8A8A8);
        }
    }
    
    private void testMultiTouch() {
        int touchCount = 1;
        try {
            touchCount = Integer.parseInt(etTouchCount.getText().toString());
        } catch (Exception e) {
            touchCount = 1;
        }
        
        Toast.makeText(this, "测试 " + touchCount + " 指触控", Toast.LENGTH_SHORT).show();
        
        // 发送多指测试命令到服务
        Intent intent = new Intent(this, AutoClickService.class);
        intent.setAction("TEST_MULTI_TOUCH");
        intent.putExtra("touch_count", touchCount);
        startService(intent);
    }
    
    private void startUIUpdate() {
        updateRunnable = new Runnable() {
            @Override
            public void run() {
                updateUI();
                handler.postDelayed(this, 500);
            }
        };
        handler.post(updateRunnable);
    }
    
    private boolean checkAllPermissions() {
        return canDrawOverlays() && isAccessibilityServiceEnabled();
    }
    
    private void checkAllPermissionsUI() {
        boolean overlay = canDrawOverlays();
        boolean accessibility = isAccessibilityServiceEnabled();
        
        String status = "悬浮窗权限: " + (overlay ? "✅ 已开启" : "❌ 未开启") + "\n" +
                       "无障碍服务: " + (accessibility ? "✅ 已开启" : "❌ 未开启");
        
        new AlertDialog.Builder(this)
            .setTitle("权限状态")
            .setMessage(status)
            .setPositiveButton("去设置", (dialog, which) -> {
                if (!overlay) openOverlaySettings();
                else if (!accessibility) openAccessibilitySettings();
            })
            .setNegativeButton("取消", null)
            .show();
    }
    
    private void showPermissionDialog() {
        new AlertDialog.Builder(this)
            .setTitle("需要权限")
            .setMessage("请先授予悬浮窗和无障碍服务权限")
            .setPositiveButton("去设置", (dialog, which) -> checkAllPermissionsUI())
            .setNegativeButton("取消", null)
            .show();
    }
    
    private boolean canDrawOverlays() {
        return Settings.canDrawOverlays(this);
    }
    
    private boolean isAccessibilityServiceEnabled() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am != null) {
            List<AccessibilityServiceInfo> enabledServices = am.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_GENERIC
            );
            for (AccessibilityServiceInfo service : enabledServices) {
                if (service.getResolveInfo() != null && 
                    service.getResolveInfo().serviceInfo != null &&
                    service.getResolveInfo().serviceInfo.packageName.equals(getPackageName())) {
                    return true;
                }
            }
        }
        return false;
    }
    
    private void openOverlaySettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        }
    }
    
    private void openAccessibilitySettings() {
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        startActivity(intent);
    }
    
    private void openPositionPicker() {
        Intent intent = new Intent(this, PositionPickerActivity.class);
        startActivityForResult(intent, 100);
    }
    
    private void clearPoints() {
        Intent intent = new Intent(this, AutoClickService.class);
        intent.setAction("CLEAR_POINTS");
        startService(intent);
        
        localPoints.clear();
        pointsContainer.removeAllViews();
        tvPointCount.setText("点击点: 0");
        
        Toast.makeText(this, "已清除所有点击点", Toast.LENGTH_SHORT).show();
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            int x = data.getIntExtra("x", 0);
            int y = data.getIntExtra("y", 0);
            
            // 添加到服务
            Intent intent = new Intent(this, AutoClickService.class);
            intent.setAction("ADD_POINT");
            intent.putExtra("x", x);
            intent.putExtra("y", y);
            startService(intent);
            
            // 本地保存
            localPoints.add(new int[]{x, y});
            
            // 显示
            addPointToDisplay(x, y);
        }
    }
    
    private void addPointToDisplay(int x, int y) {
        TextView tv = new TextView(this);
        tv.setText(String.format("点 #%d: (%d, %d)", localPoints.size(), x, y));
        tv.setTextColor(0xFF00FF00);
        tv.setTextSize(14);
        tv.setPadding(16, 8, 16, 8);
        pointsContainer.addView(tv);
        
        tvPointCount.setText("点击点: " + localPoints.size());
    }
    
    private void startClicking() {
        try {
            int interval = Integer.parseInt(etInterval.getText().toString());
            int repeat = Integer.parseInt(etRepeat.getText().toString());
            int duration = Integer.parseInt(etDuration.getText().toString());
            int roundInterval = Integer.parseInt(etRoundInterval.getText().toString());
            int offsetRange = Integer.parseInt(etOffsetRange.getText().toString());
            int touchCount = Integer.parseInt(etTouchCount.getText().toString());
            
            if (interval < 10) {
                Toast.makeText(this, "间隔至少10ms", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (touchCount < 1) touchCount = 1;
            if (touchCount > 10) touchCount = 10;
            
            Intent intent = new Intent(this, AutoClickService.class);
            intent.setAction("START");
            intent.putExtra("interval", interval);
            intent.putExtra("repeat", repeat);
            intent.putExtra("duration", duration);
            intent.putExtra("round_interval", roundInterval);
            intent.putExtra("mode", checkMultiTouch.isChecked() ? 1 : 0);
            intent.putExtra("touch_count", touchCount);
            intent.putExtra("random_offset", checkRandomOffset.isChecked());
            intent.putExtra("random_order", checkRandomOrder.isChecked());
            intent.putExtra("offset_range", offsetRange);
            startService(intent);
            
            updateUI();
            Toast.makeText(this, "开始自动点击", Toast.LENGTH_SHORT).show();
            
        } catch (NumberFormatException e) {
            Toast.makeText(this, "请输入有效数字", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void stopClicking() {
        Intent intent = new Intent(this, AutoClickService.class);
        intent.setAction("STOP");
        startService(intent);
        
        updateUI();
        Toast.makeText(this, "已停止", Toast.LENGTH_SHORT).show();
    }
    
    private void updateUI() {
        boolean running = AutoClickService.isRunning();
        
        btnStart.setEnabled(!running);
        btnStop.setEnabled(running);
        
        etInterval.setEnabled(!running);
        etRepeat.setEnabled(!running);
        etDuration.setEnabled(!running);
        etRoundInterval.setEnabled(!running);
        
        if (running) {
            tvStatus.setText("🟢 运行中");
            tvStatus.setTextColor(0xFF27AE60);
            tvClickCount.setText("点击: " + AutoClickService.getClickCount());
            tvRoundCount.setText("轮次: " + AutoClickService.getRoundCount());
        } else {
            tvStatus.setText("🔴 已停止");
            tvStatus.setTextColor(0xFFE74C3C);
            tvClickCount.setText("点击: 0");
            tvRoundCount.setText("轮次: 0");
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        checkAllPermissions();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && updateRunnable != null) {
            handler.removeCallbacks(updateRunnable);
        }
    }
}