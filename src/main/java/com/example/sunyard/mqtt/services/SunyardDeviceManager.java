package com.example.sunyard.mqtt.services;

public interface SunyardDeviceManager {

    String createDynamicQRCode(String requestPayload);
    String sendPaymentStatus(String requestPayCheck);
}
