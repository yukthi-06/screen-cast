package com.vypeensoft.screencast.models;

import com.google.gson.annotations.SerializedName;

public class Settings {
    
    @SerializedName("serverUrl")
    private String serverUrl = "";

    @SerializedName("port")
    private int port = 8080;

    @SerializedName("deviceName")
    private String deviceName = "Android Device";

    @SerializedName("autoStart")
    private boolean autoStart = false;

    @SerializedName("videoQuality")
    private String videoQuality = "720p";

    @SerializedName("frameRate")
    private int frameRate = 30;

    public Settings() {
    }

    public String getServerUrl() { return serverUrl; }
    public void setServerUrl(String serverUrl) { this.serverUrl = serverUrl; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public boolean isAutoStart() { return autoStart; }
    public void setAutoStart(boolean autoStart) { this.autoStart = autoStart; }

    public String getVideoQuality() { return videoQuality; }
    public void setVideoQuality(String videoQuality) { this.videoQuality = videoQuality; }

    public int getFrameRate() { return frameRate; }
    public void setFrameRate(int frameRate) { this.frameRate = frameRate; }
}
