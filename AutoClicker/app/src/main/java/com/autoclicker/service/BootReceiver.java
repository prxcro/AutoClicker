package com.autoclicker.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

public class BootReceiver extends BroadcastReceiver {
    
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            boolean autoStart = prefs.getBoolean("auto_start_on_boot", false);
            
            if (autoStart) {
                // 恢复上次的点击设置并启动服务
                Intent serviceIntent = new Intent(context, AutoClickService.class);
                serviceIntent.setAction("START");
                serviceIntent.putExtra("interval", prefs.getInt("last_interval", 1000));
                serviceIntent.putExtra("repeat", prefs.getInt("last_repeat", 0));
                serviceIntent.putExtra("x", prefs.getInt("last_x", 540));
                serviceIntent.putExtra("y", prefs.getInt("last_y", 960));
                context.startService(serviceIntent);
            }
        }
    }
}