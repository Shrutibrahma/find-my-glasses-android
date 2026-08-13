package com.example.findmyglasses_v2;


public class DeviceModel {
    private String deviceId;
    private String status;
    private long timestamp;
    private String phone_status;

    //Getters
    public String getDeviceId() {
        return deviceId;
    }

    public String getStatus() {
        return status;
    }

    public long getTimestamp() {
        return timestamp;
    }
    //Setters
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public void setStatus(String status) {
        this.status = status;
    }
    public String getPhone_status() {
        return phone_status;
    }

    public void setPhone_status(String phone_status) {
        this.phone_status = phone_status;
    }
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
