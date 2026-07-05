package com.vypeensoft.screencast.utils;

import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Logger {
    private static File logFile;
    private static final String LOG_DIR = Environment.getExternalStorageDirectory().getAbsolutePath() + "/Vypeensoft/Screen_Cast/logs";

    public static void init() {
        try {
            File dir = new File(LOG_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            
            String timestamp = new SimpleDateFormat("yyyyMMdd.HHmmss", Locale.US).format(new Date());
            logFile = new File(dir, "app_" + timestamp + ".log");
            
            // Create the file
            if (!logFile.exists()) {
                logFile.createNewFile();
            }
            
            i("Logger", "Log file created at: " + logFile.getAbsolutePath());
        } catch (Exception e) {
            Log.e("Logger", "Failed to initialize logger", e);
        }
    }

    private static void writeToFile(String level, String tag, String message, Throwable tr) {
        if (logFile == null) return;
        
        try {
            String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
            StringBuilder builder = new StringBuilder();
            builder.append(timestamp).append(" ").append(level).append("/").append(tag).append(": ").append(message).append("\n");
            
            if (tr != null) {
                builder.append(Log.getStackTraceString(tr)).append("\n");
            }
            
            FileWriter writer = new FileWriter(logFile, true);
            writer.append(builder.toString());
            writer.flush();
            writer.close();
        } catch (IOException e) {
            Log.e("Logger", "Failed to write to log file", e);
        }
    }

    public static void d(String tag, String message) {
        Log.d(tag, message);
        writeToFile("D", tag, message, null);
    }

    public static void i(String tag, String message) {
        Log.i(tag, message);
        writeToFile("I", tag, message, null);
    }
    
    public static void w(String tag, String message) {
        Log.w(tag, message);
        writeToFile("W", tag, message, null);
    }
    
    public static void w(String tag, String message, Throwable tr) {
        Log.w(tag, message, tr);
        writeToFile("W", tag, message, tr);
    }

    public static void e(String tag, String message) {
        Log.e(tag, message);
        writeToFile("E", tag, message, null);
    }

    public static void e(String tag, String message, Throwable tr) {
        Log.e(tag, message, tr);
        writeToFile("E", tag, message, tr);
    }
}
