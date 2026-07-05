package com.vypeensoft.screencast.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.vypeensoft.screencast.R;
import com.vypeensoft.screencast.managers.SettingsManager;
import com.vypeensoft.screencast.models.Settings;

public class SettingsActivity extends AppCompatActivity {

    private TextInputEditText etServerUrl;
    private TextInputEditText etPort;
    private TextInputEditText etDeviceName;
    private TextInputEditText etVideoQuality;
    private TextInputEditText etFrameRate;
    private MaterialSwitch switchAutoStart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        initViews();
        loadCurrentSettings();
    }

    private void initViews() {
        etServerUrl = findViewById(R.id.etServerUrl);
        etPort = findViewById(R.id.etPort);
        etDeviceName = findViewById(R.id.etDeviceName);
        etVideoQuality = findViewById(R.id.etVideoQuality);
        etFrameRate = findViewById(R.id.etFrameRate);
        switchAutoStart = findViewById(R.id.switchAutoStart);

        MaterialButton btnSave = findViewById(R.id.btnSave);
        MaterialButton btnReset = findViewById(R.id.btnReset);

        btnSave.setOnClickListener(v -> saveSettings());
        btnReset.setOnClickListener(v -> resetSettings());
    }

    private void loadCurrentSettings() {
        Settings settings = SettingsManager.getInstance().getSettings();
        
        etServerUrl.setText(settings.getServerUrl());
        etPort.setText(String.valueOf(settings.getPort()));
        etDeviceName.setText(settings.getDeviceName());
        etVideoQuality.setText(settings.getVideoQuality());
        etFrameRate.setText(String.valueOf(settings.getFrameRate()));
        switchAutoStart.setChecked(settings.isAutoStart());
    }

    private void saveSettings() {
        try {
            Settings settings = new Settings();
            settings.setServerUrl(etServerUrl.getText().toString());
            settings.setPort(Integer.parseInt(etPort.getText().toString()));
            settings.setDeviceName(etDeviceName.getText().toString());
            settings.setVideoQuality(etVideoQuality.getText().toString());
            settings.setFrameRate(Integer.parseInt(etFrameRate.getText().toString()));
            settings.setAutoStart(switchAutoStart.isChecked());

            if (SettingsManager.getInstance().saveSettings(settings)) {
                Toast.makeText(this, "Settings saved successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to save settings", Toast.LENGTH_SHORT).show();
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number format for port or frame rate", Toast.LENGTH_SHORT).show();
        }
    }

    private void resetSettings() {
        Settings defaultSettings = new Settings();
        
        etServerUrl.setText(defaultSettings.getServerUrl());
        etPort.setText(String.valueOf(defaultSettings.getPort()));
        etDeviceName.setText(defaultSettings.getDeviceName());
        etVideoQuality.setText(defaultSettings.getVideoQuality());
        etFrameRate.setText(String.valueOf(defaultSettings.getFrameRate()));
        switchAutoStart.setChecked(defaultSettings.isAutoStart());
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish(); // Returns to the previous screen
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
