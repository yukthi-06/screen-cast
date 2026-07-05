package com.vypeensoft.screencast.adapters;

import android.net.nsd.NsdServiceInfo;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.vypeensoft.screencast.R;

import java.util.ArrayList;
import java.util.List;

public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder> {

    private final List<NsdServiceInfo> devices = new ArrayList<>();
    private final OnDeviceClickListener listener;

    public interface OnDeviceClickListener {
        void onDeviceClick(NsdServiceInfo device);
    }

    public DeviceAdapter(OnDeviceClickListener listener) {
        this.listener = listener;
    }

    public void addDevice(NsdServiceInfo device) {
        for (NsdServiceInfo existing : devices) {
            if (existing.getServiceName().equals(device.getServiceName())) {
                return; // Prevent duplicates
            }
        }
        devices.add(device);
        notifyDataSetChanged();
    }

    public void clearDevices() {
        devices.clear();
        notifyDataSetChanged();
    }
    
    public int getDeviceCount() {
        return devices.size();
    }

    @NonNull
    @Override
    public DeviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_device, parent, false);
        return new DeviceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceViewHolder holder, int position) {
        NsdServiceInfo device = devices.get(position);
        holder.tvDeviceName.setText(device.getServiceName());
        
        String info = "";
        if (device.getHost() != null) {
            info = device.getHost().getHostAddress() + ":" + device.getPort();
        } else {
            info = "Resolving...";
        }
        holder.tvDeviceInfo.setText(info);
        
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeviceClick(device);
            }
        });
    }

    @Override
    public int getItemCount() {
        return devices.size();
    }

    static class DeviceViewHolder extends RecyclerView.ViewHolder {
        TextView tvDeviceName;
        TextView tvDeviceInfo;

        DeviceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDeviceName = itemView.findViewById(R.id.tvDeviceName);
            tvDeviceInfo = itemView.findViewById(R.id.tvDeviceInfo);
        }
    }
}
