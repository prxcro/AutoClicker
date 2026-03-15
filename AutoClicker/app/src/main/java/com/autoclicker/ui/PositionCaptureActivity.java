package com.autoclicker.ui;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import com.autoclicker.R;

public class PositionCaptureActivity extends Activity {
    
    private TextView tvCoords;
    private int capturedX = 0, capturedY = 0;
    private Handler handler;
    private Runnable hideRunnable;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 全屏透明
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        
        setContentView(R.layout.activity_position_capture);
        
        tvCoords = findViewById(R.id.tv_coordinates);
        handler = new Handler(Looper.getMainLooper());
        
        // 3秒后自动隐藏坐标提示
        hideRunnable = new Runnable() {
            @Override
            public void run() {
                tvCoords.setVisibility(View.INVISIBLE);
            }
        };
        handler.postDelayed(hideRunnable, 3000);
    }
    
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int x = (int) event.getRawX();
        int y = (int) event.getRawY();
        
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                capturedX = x;
                capturedY = y;
                tvCoords.setText("X: " + x + "\nY: " + y);
                tvCoords.setVisibility(View.VISIBLE);
                handler.removeCallbacks(hideRunnable);
                handler.postDelayed(hideRunnable, 2000);
                break;
                
            case MotionEvent.ACTION_UP:
                // 记录最终位置
                capturedX = x;
                capturedY = y;
                tvCoords.setText("已记录!\nX: " + x + "\nY: " + y);
                
                // 返回结果
                getIntent().putExtra("x", x);
                getIntent().putExtra("y", y);
                setResult(RESULT_OK, getIntent());
                finish();
                break;
        }
        return true;
    }
    
    @Override
    protected void onDestroy() {
        handler.removeCallbacks(hideRunnable);
        super.onDestroy();
    }
}