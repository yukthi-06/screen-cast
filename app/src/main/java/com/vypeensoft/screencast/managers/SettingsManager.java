package com.vypeensoft.screencast.managers;

import android.os.Environment;
import com.vypeensoft.screencast.utils.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.vypeensoft.screencast.models.Settings;
import com.vypeensoft.screencast.utils.FileUtils;

import java.io.File;
import java.io.IOException;

public class SettingsManager {
    private static final String TAG = "SettingsManager";
    private static final String SETTINGS_DIR_PATH = Environment.getExternalStorageDirectory().getAbsolutePath() + "/Vypeensoft/Screen_Cast/settings";
    private static final String SETTINGS_FILE_PATH = SETTINGS_DIR_PATH + "/settings.json";

    private static SettingsManager instance;
    private Settings currentSettings;
    private final Gson gson;

    private SettingsManager() {
        gson = new GsonBuilder().setPrettyPrinting().create();
        loadSettings();
    }

    public static synchronized SettingsManager getInstance() {
        if (instance == null) {
            instance = new SettingsManager();
        }
        return instance;
    }

    public Settings getSettings() {
        if (currentSettings == null) {
            loadSettings();
        }
        return currentSettings;
    }

    public void loadSettings() {
        File settingsFile = new File(SETTINGS_FILE_PATH);
        
        if (!settingsFile.exists()) {
            Logger.d(TAG, "Settings file not found, creating default.");
            currentSettings = createDefaultSettings();
            saveSettings(currentSettings);
            return;
        }

        try {
            String json = FileUtils.readFile(settingsFile);
            if (json != null && !json.trim().isEmpty()) {
                currentSettings = gson.fromJson(json, Settings.class);
                validateSettings();
            } else {
                currentSettings = createDefaultSettings();
                saveSettings(currentSettings);
            }
        } catch (Exception e) {
            Logger.e(TAG, "Error loading settings", e);
            currentSettings = createDefaultSettings();
        }
    }

    public boolean saveSettings(Settings settings) {
        try {
            String json = gson.toJson(settings);
            File file = new File(SETTINGS_FILE_PATH);
            FileUtils.writeFile(file, json);
            this.currentSettings = settings;
            return true;
        } catch (IOException e) {
            Logger.e(TAG, "Error saving settings", e);
            return false;
        }
    }

    private Settings createDefaultSettings() {
        return new Settings();
    }

    private void validateSettings() {
        boolean needsSave = false;
        if (currentSettings == null) {
            currentSettings = createDefaultSettings();
            needsSave = true;
        } else {
            // Add any field validations or migrations here
            if (currentSettings.getVideoQuality() == null) {
                currentSettings.setVideoQuality("720p");
                needsSave = true;
            }
            if (currentSettings.getDeviceName() == null) {
                currentSettings.setDeviceName("Android Device");
                needsSave = true;
            }
        }
        
        if (needsSave) {
            saveSettings(currentSettings);
        }
    }
}
