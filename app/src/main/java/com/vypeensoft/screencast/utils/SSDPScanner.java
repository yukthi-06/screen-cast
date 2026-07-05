package com.vypeensoft.screencast.utils;

import android.net.nsd.NsdServiceInfo;
import com.vypeensoft.screencast.utils.Logger;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.HashSet;
import java.util.Set;

public class SSDPScanner {

    private static final String TAG = "SSDPScanner";
    private static final String SSDP_ADDRESS = "239.255.255.250";
    private static final int SSDP_PORT = 1900;
    
    // Search for all UPnP devices, or specifically MediaRenderers
    private static final String SSDP_DISCOVER_MESSAGE = 
            "M-SEARCH * HTTP/1.1\r\n" +
            "HOST: 239.255.255.250:1900\r\n" +
            "MAN: \"ssdp:discover\"\r\n" +
            "MX: 3\r\n" +
            "ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n" +
            "\r\n";

    private Thread searchThread;
    private boolean isScanning = false;
    private final SSDPDiscoveryListener listener;
    private final Set<String> discoveredIps = new HashSet<>();

    public interface SSDPDiscoveryListener {
        void onDeviceFound(NsdServiceInfo serviceInfo);
    }

    public SSDPScanner(SSDPDiscoveryListener listener) {
        this.listener = listener;
    }

    public void start() {
        if (isScanning) {
            Logger.d(TAG, "SSDP scan already in progress. Ignoring start().");
            return;
        }
        isScanning = true;
        discoveredIps.clear();
        Logger.d(TAG, "Starting SSDP scan for UPnP/DLNA devices...");

        searchThread = new Thread(() -> {
            DatagramSocket socket = null;
            try {
                socket = new DatagramSocket();
                socket.setSoTimeout(5000); // Wait up to 5 seconds for replies

                InetAddress address = InetAddress.getByName(SSDP_ADDRESS);
                byte[] sendData = SSDP_DISCOVER_MESSAGE.getBytes();
                DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, address, SSDP_PORT);
                
                // Send discovery packet
                socket.send(sendPacket);
                Logger.d(TAG, "SSDP Discovery packet sent");

                // Receive responses
                while (isScanning) {
                    byte[] receiveData = new byte[1024];
                    DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);
                    socket.receive(receivePacket);

                    String response = new String(receivePacket.getData(), 0, receivePacket.getLength());
                    InetAddress senderIp = receivePacket.getAddress();
                    
                    Logger.d(TAG, "SSDP response received from IP: " + senderIp.getHostAddress());
                    Logger.d(TAG, "Raw Response Data:\n" + response);

                    if (!discoveredIps.contains(senderIp.getHostAddress())) {
                        Logger.i(TAG, "New device IP discovered via SSDP: " + senderIp.getHostAddress());
                        discoveredIps.add(senderIp.getHostAddress());
                        
                        // Parse simple device name from LOCATION XML or SERVER header
                        String deviceName = resolveDeviceName(response);
                        if (deviceName == null || deviceName.isEmpty()) {
                            deviceName = "Smart TV (UPnP)";
                        }

                        // We map this into an NsdServiceInfo for compatibility with our existing UI
                        NsdServiceInfo fakeInfo = new NsdServiceInfo();
                        fakeInfo.setServiceName(deviceName);
                        fakeInfo.setServiceType("_upnp._tcp."); // fake type
                        fakeInfo.setHost(senderIp);
                        fakeInfo.setPort(1900); // Standard SSDP port, though actual service port may vary

                        Logger.i(TAG, "SSDP successfully parsed device name: " + deviceName + " for IP: " + senderIp.getHostAddress());

                        if (listener != null) {
                            listener.onDeviceFound(fakeInfo);
                        }
                    }
                }
            } catch (java.net.SocketTimeoutException e) {
                // This is normal after 5 seconds of not receiving new devices
                Logger.d(TAG, "SSDP Receive timed out. End of scan window.");
            } catch (Exception e) {
                Logger.e(TAG, "Error in SSDP search", e);
            } finally {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
                isScanning = false;
            }
        });
        searchThread.start();
    }

    public void stop() {
        isScanning = false;
        if (searchThread != null) {
            searchThread.interrupt();
            searchThread = null;
        }
    }

    private String resolveDeviceName(String response) {
        String serverName = null;
        String locationUrl = null;

        String[] lines = response.split("\r\n");
        for (String line : lines) {
            String upper = line.toUpperCase();
            if (upper.startsWith("SERVER:")) {
                serverName = line.substring(7).trim();
            } else if (upper.startsWith("LOCATION:")) {
                locationUrl = line.substring(9).trim();
            }
        }

        if (locationUrl != null && !locationUrl.isEmpty()) {
            Logger.d(TAG, "Found LOCATION header: " + locationUrl + ". Fetching XML...");
            String friendlyName = fetchFriendlyName(locationUrl);
            if (friendlyName != null && !friendlyName.isEmpty()) {
                Logger.d(TAG, "Successfully extracted friendlyName from XML: " + friendlyName);
                return friendlyName;
            } else {
                Logger.w(TAG, "Could not extract friendlyName from XML. Falling back to SERVER header.");
            }
        } else {
            Logger.d(TAG, "No LOCATION header found in SSDP response.");
        }

        if (serverName != null && !serverName.isEmpty()) {
            Logger.d(TAG, "Using SERVER header for device name: " + serverName);
            return serverName;
        }

        Logger.w(TAG, "Could not find LOCATION or SERVER header. Returning null for device name.");
        return null;
    }

    private String fetchFriendlyName(String locationUrl) {
        java.net.HttpURLConnection urlConnection = null;
        try {
            java.net.URL url = new java.net.URL(locationUrl);
            urlConnection = (java.net.HttpURLConnection) url.openConnection();
            urlConnection.setConnectTimeout(3000);
            urlConnection.setReadTimeout(3000);
            urlConnection.setRequestMethod("GET");

            java.io.InputStream in = new java.io.BufferedInputStream(urlConnection.getInputStream());
            java.util.Scanner scanner = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A");
            String xml = scanner.hasNext() ? scanner.next() : "";
            in.close();

            // Simple regex to extract friendlyName
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("<friendlyName>(.*?)</friendlyName>", java.util.regex.Pattern.CASE_INSENSITIVE);
            java.util.regex.Matcher matcher = pattern.matcher(xml);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        } catch (Exception e) {
            Logger.w(TAG, "Failed to fetch friendly name from " + locationUrl, e);
        } finally {
            if (urlConnection != null) {
                urlConnection.disconnect();
            }
        }
        return null;
    }
}
