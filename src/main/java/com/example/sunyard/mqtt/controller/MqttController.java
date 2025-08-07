package com.example.sunyard.mqtt.controller;



import com.example.sunyard.mqtt.services.MqttClientService;
import com.example.sunyard.mqtt.services.SunyardDeviceManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;


/**
 * REST Controller to expose endpoints for interacting with the MQTT client.
 * This allows you to send commands to the S20 via HTTP requests.
 */
@RestController
@RequestMapping("/s20")
public class MqttController {
    private static final Logger logger = LoggerFactory.getLogger(MqttController.class);

    private final MqttClientService mqttClientService;

    private final SunyardDeviceManager sunyardDeviceManager;
    @Value("${mqtt.topic.s20.commands}")
    private String s20CommandsTopic; // Topic to publish commands to S20

    /**
     * Constructor for S20MqttController.
     *
     * @param mqttClientService The MQTT client service injected by Spring.
     */
    @Autowired
    public MqttController(MqttClientService mqttClientService, SunyardDeviceManager sunyardDeviceManager) {
        this.mqttClientService = mqttClientService;
        this.sunyardDeviceManager = sunyardDeviceManager;
    }

    /**
     * Endpoint to publish a command message to the S20 soundbox.
     *
     * @param command The command payload (e.g., JSON string).
     * @return A confirmation message.
     */
    @PostMapping("/command")
    public ResponseEntity<String> sendS20Command(@RequestBody String command) {
        // Publish with QoS 1 and no retain, as commands are usually transient.
        mqttClientService.publish(s20CommandsTopic, command, 1, false);
        return ResponseEntity.ok("Command sent to S20: " + command);
    }

    @PostMapping("/qr-code")
    public ResponseEntity<String> sendQrCodeData(@RequestBody String qrData) {
        // Publish the QR data to the dedicated QR command topic
        // Use QoS 1 for reliable delivery and no retain as the QR code is for a specific transaction.
        mqttClientService.publish(s20CommandsTopic, qrData, 1, false);
        return ResponseEntity.ok("QR code data sent to S20: " + qrData);
    }




//    PULL MECHANISM -  HTTP protcol

    // You can add more endpoints here for other S20 commands
    // For example: set volume, get status, etc.
    /**
     * Handles incoming HTTP/HTTPS requests from the S20 machine for QR code data.
     * This endpoint matches the request format sent by the S20's app_sunpay_getQrcode function.
     *
     * @param requestJson The raw JSON payload sent by the S20.
     * @return A ResponseEntity containing the QR code data payload for the S20.
     */
    @PostMapping("/trade/getQrCode")
    public ResponseEntity<String> getDynamicQrCode(@RequestBody String requestJson) {
        logger.info("Received QR code request from S20: {}", requestJson);

        String responseJson = sunyardDeviceManager.createDynamicQRCode(requestJson);

        return ResponseEntity.ok( responseJson);
    }

    @PostMapping("/trade/qrcodePay")
    public ResponseEntity<String> sendPaymentStatus(@RequestBody String requestJson) {
        logger.info("sendPaymentStatus() : {}", requestJson);

        String responseJson = sunyardDeviceManager.sendPaymentStatus(requestJson);
        logger.info("sendPaymentStatus() : response {}", responseJson);
        return ResponseEntity.ok(responseJson);

    }


}

