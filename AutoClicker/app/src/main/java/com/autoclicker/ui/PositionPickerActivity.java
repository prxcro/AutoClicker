package com.autoclicker.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.autoclicker.R;

/**
 * 屏幕位置选择器
 * 显示十字准星，触摸获取坐标
 */
public class PositionPickerActivity extends Activity {
    
    private TextView tvCoords;
    private FrameLayout rootView;
    private int capturedX, capturedY;
    private Handler handler;
    private Paint crosshairPaint, textPaint;
    private float lastTouchX, lastTouchY;
    private boolean isDragging = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 全屏透明
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        
        // 初始化画笔
        initPaints();
        
        // 创建视图
        rootView = new FrameLayout(this) {
            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                // 绘制十字准星
                drawCrosshair(canvas);
            }
            
            @Override
            public boolean onTouchEvent(MotionEvent event) {
                handleTouch(event);
                return true;
            }
        };
        
        rootView.setBackgroundColor(0x88000000); // 半透明黑
        setContentView(rootView);
        
        // 坐标显示
        tvCoords = new TextView(this);
        tvCoords.setText("触摸屏幕选择位置\n拖动可调整");
        tvCoords.setTextColor(Color.WHITE);
        tvCoords.setTextSize(18);
        tvCoords.setGravity(android.view.Gravity.CENTER);
        tvCoords.setBackgroundColor(0xCC000000);
        tvCoords.setPadding(40, 30, 40, 30);
        
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = android.view.Gravity.CENTER;
        rootView.addView(tvCoords, params);
        
        handler = new Handler(Looper.getMainLooper());
    }
    
    private void initPaints() {
        crosshairPaint = new Paint();
        crosshairPaint.setColor(Color.WHITE);
        crosshairPaint.setStrokeWidth(2);
        crosshairPaint.setStyle(Paint.Style.STROKE);
        crosshairPaint.setAntiAlias(true);
        
        textPaint = new Paint();
        textPaint.setColor(Color.GREEN);
        textPaint.setTextSize(24);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }
    
    private void drawCrosshair(Canvas canvas) {
        if (lastTouchX == 0 && lastTouchY == 0) return;
        
        // 十字线
        canvas.drawLine(lastTouchX - 30, lastTouchY, lastTouchX + 30, lastTouchY, crosshairPaint);
        canvas.drawLine(lastTouchX, lastTouchY - 30, lastTouchX, lastTouchY + 30, crosshairPaint);
        
        // 圆形准星
        canvas.drawCircle(lastTouchX, lastTouchY, 20, crosshairPaint);
        canvas.drawCircle(lastTouchX, lastTouchY, 40, crosshairPaint);
    }
    
    private void handleTouch(MotionEvent event) {
        int action = event.getAction();
        
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                isDragging = true;
                updatePosition(event.getRawX(), event.getRawY());
                break;
                
            case MotionEvent.ACTION_MOVE:
                if (isDragging) {
                    updatePosition(event.getRawX(), event.getRawY());
                }
                break;
                
            case MotionEvent.ACTION_UP:
                isDragging = false;
                capturedX = (int) lastTouchX;
                capturedY = (int) lastTouchY;
                
                tvCoords.setText("✓ 已选择位置\nX: " + capturedX + "\nY: " + capturedY);
                tvCoords.setTextColor(Color.GREEN);
                
                // 延迟返回
                handler.postDelayed(() -> {
                    Intent result = new Intent();
                    result.putExtra("x", capturedX);
                    result.putExtra("y", capturedY);
                    setResult(RESULT_OK, result);
                    finish();
                }, 500);
                break;
        }
        
        rootView.invalidate();
    }
    
    private void updatePosition(float x, float y) {
        lastTouchX = x;
        lastTouchY = y;
        
        tvCoords.setText(String.format("X: %d\nY: %d\n(松开确定)", (int)x, (int)y));
        tvCoords.setTextColor(Color.YELLOW);
        
        rootView.invalidate();
    }
}