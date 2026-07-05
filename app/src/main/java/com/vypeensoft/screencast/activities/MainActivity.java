package com.vypeensoft.screencast.activities;

import android.content.Context;
import android.content.Intent;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Bundle;
import com.vypeensoft.screencast.utils.Logger;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.vypeensoft.screencast.R;
import com.vypeensoft.screencast.adapters.DeviceAdapter;
import com.vypeensoft.screencast.managers.SettingsManager;
import com.vypeensoft.screencast.utils.SSDPScanner;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String[] SERVICE_TYPES = {
        "_googlecast._tcp.", // Chromecast
        "_dial._tcp.",       // DIAL (Roku, Smart TVs, Netflix/YouTube casting)
        "_airplay._tcp.",    // Apple TV
        "_amzn-wplay._tcp.", // Fire TV
        "_http._tcp."        // Generic HTTP/Smart TVs
    };

    private TextView tvSettingsStatus;
    private TextView tvEmptyState;
    private RecyclerView rvDevices;
    private DeviceAdapter deviceAdapter;
    private MaterialButton btnScanDevices;
    
    private NsdManager nsdManager;
    private java.util.List<NsdManager.DiscoveryListener> discoveryListeners = new java.util.ArrayList<>();
    private SSDPScanner ssdpScanner;
    private boolean isScanning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        tvSettingsStatus = findViewById(R.id.tvSettingsStatus);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvDevices = findViewById(R.id.rvDevices);
        btnScanDevices = findViewById(R.id.btnScanDevices);
        
        nsdManager = (NsdManager) getSystemService(Context.NSD_SERVICE);
        ssdpScanner = new SSDPScanner(device -> {
            runOnUiThread(() -> {
                deviceAdapter.addDevice(device);
                updateEmptyState();
            });
        });

        setupRecyclerView();

        findViewById(R.id.btnStartCast).setOnClickListener(v -> {
            Toast.makeText(this, "Start Screen Cast functionality coming soon!", Toast.LENGTH_SHORT).show();
        });

        btnScanDevices.setOnClickListener(v -> {
            if (isScanning) {
                stopDiscovery();
            } else {
                startDiscovery();
            }
        });
    }

    private void setupRecyclerView() {
        rvDevices.setLayoutManager(new LinearLayoutManager(this));
        deviceAdapter = new DeviceAdapter(device -> {
            Toast.makeText(this, "Selected: " + device.getServiceName(), Toast.LENGTH_SHORT).show();
            // TODO: Initiate connection to the device
        });
        rvDevices.setAdapter(deviceAdapter);
    }

    private void startDiscovery() {
        if (isScanning) {
            Logger.w(TAG, "Scan already in progress. Ignoring start request.");
            return;
        }
        
        Logger.i(TAG, "Initiating device scan...");
        deviceAdapter.clearDevices();
        updateEmptyState();
        
        try {
            Logger.d(TAG, "Starting NsdManager discovery for multiple mDNS service types...");
            for (String type : SERVICE_TYPES) {
                Logger.d(TAG, "Registering discovery listener for mDNS type: " + type);
                NsdManager.DiscoveryListener listener = createDiscoveryListener();
                discoveryListeners.add(listener);
                nsdManager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener);
            }
            
            Logger.d(TAG, "Starting SSDP UPnP discovery...");
            // Also start UPnP / SSDP scanning for DLNA Smart TVs
            ssdpScanner.start();
            
            isScanning = true;
            btnScanDevices.setText("Stop Scanning");
            Toast.makeText(this, "Scanning for devices...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Logger.e(TAG, "Error starting discovery", e);
            Toast.makeText(this, "Failed to start scanning", Toast.LENGTH_SHORT).show();
            stopDiscovery();
        }
    }

    private void stopDiscovery() {
        if (!isScanning) return;

        try {
            for (NsdManager.DiscoveryListener listener : discoveryListeners) {
                try {
                    nsdManager.stopServiceDiscovery(listener);
                } catch (Exception ex) {
                    Logger.e(TAG, "Error stopping a listener", ex);
                }
            }
            discoveryListeners.clear();
            
            if (ssdpScanner != null) {
                ssdpScanner.stop();
            }
            
            isScanning = false;
            btnScanDevices.setText(R.string.scan_devices);
        } catch (Exception e) {
            Logger.e(TAG, "Error stopping discovery", e);
        }
    }

    private NsdManager.DiscoveryListener createDiscoveryListener() {
        return new NsdManager.DiscoveryListener() {
            @Override
            public void onDiscoveryStarted(String regType) {
                Logger.d(TAG, "Service discovery started");
            }

            @Override
            public void onServiceFound(NsdServiceInfo service) {
                Logger.d(TAG, "mDNS Service discovery success! Found service: " + service.getServiceName() + " of type: " + service.getServiceType());
                
                Logger.d(TAG, "Attempting to resolve mDNS service: " + service.getServiceName());
                nsdManager.resolveService(service, new NsdManager.ResolveListener() {
                    @Override
                    public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                        Logger.e(TAG, "mDNS Resolve failed for service: " + serviceInfo.getServiceName() + " with Error Code: " + errorCode);
                    }

                    @Override
                    public void onServiceResolved(NsdServiceInfo serviceInfo) {
                        Logger.i(TAG, "mDNS Resolve Succeeded! Device IP: " + serviceInfo.getHost().getHostAddress() + ", Port: " + serviceInfo.getPort() + ", Name: " + serviceInfo.getServiceName());
                        runOnUiThread(() -> {
                            deviceAdapter.addDevice(serviceInfo);
                            updateEmptyState();
                        });
                    }
                });
            }

            @Override
            public void onServiceLost(NsdServiceInfo service) {
                Logger.e(TAG, "service lost " + service);
                // Implementation for removing service if needed
            }

            @Override
            public void onDiscoveryStopped(String serviceType) {
                Logger.i(TAG, "Discovery stopped: " + serviceType);
                // The UI is updated in stopDiscovery() instead of here to prevent multiple callbacks from toggling the button state
            }

            @Override
            public void onStartDiscoveryFailed(String serviceType, int errorCode) {
                Logger.e(TAG, "Discovery failed: Error code:" + errorCode);
                nsdManager.stopServiceDiscovery(this);
            }

            @Override
            public void onStopDiscoveryFailed(String serviceType, int errorCode) {
                Logger.e(TAG, "Discovery failed: Error code:" + errorCode);
                nsdManager.stopServiceDiscovery(this);
            }
        };
    }
    
    private void updateEmptyState() {
        if (deviceAdapter.getDeviceCount() > 0) {
            tvEmptyState.setVisibility(View.GONE);
            rvDevices.setVisibility(View.VISIBLE);
        } else {
            tvEmptyState.setVisibility(View.VISIBLE);
            rvDevices.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Load settings to ensure they exist and are accessible
        SettingsManager.getInstance().getSettings();
        tvSettingsStatus.setText("Settings Loaded Successfully");
    }
    
    @Override
    protected void onPause() {
        if (isScanning) {
            stopDiscovery();
        }
        super.onPause();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_help) {
            startActivity(new Intent(this, HelpActivity.class));
            return true;
        } else if (id == R.id.action_about) {
            startActivity(new Intent(this, AboutActivity.class));
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
