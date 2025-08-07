package com.example.sunyard.mqtt.services;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Service responsible for managing the MQTT client connection,
 * publishing messages, and subscribing to topics.
 */
@Service
public class MqttClientService implements MqttCallback {

    private static final Logger logger = LoggerFactory.getLogger(MqttClientService.class);

    @Value("${mqtt.broker.url}")
    private String brokerUrl;

    @Value("${mqtt.client.id}")
    private String clientId;

    @Value("${mqtt.topic.s20.commands}")
    private String s20StatusTopic; // Topic to subscribe for S20 status

    private MqttClient mqttClient;
    private final MqttConnectOptions mqttConnectOptions;

    /**
     * Constructor for MqttClientService.
     *
     * @param mqttConnectOptions The MQTT connection options injected by Spring.
     */
    public MqttClientService(MqttConnectOptions mqttConnectOptions) {
        this.mqttConnectOptions = mqttConnectOptions;
    }

    /**
     * Initializes the MQTT client and attempts to connect to the broker.
     * This method is called automatically after the bean is constructed.
     */
    @PostConstruct
    public void init() {
        try {
            // Use MemoryPersistence for simplicity. For production, consider FilePersistence or custom.
            mqttClient = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
            mqttClient.setCallback(this); // Set this service as the callback for MQTT events
            connect();
        } catch (MqttException e) {
            logger.error("Error initializing MQTT client: {}", e.getMessage(), e);
        }
    }

    /**
     * Attempts to connect the MQTT client to the broker.
     */
    private void connect() {
        try {
            logger.info("Attempting to connect to MQTT broker at {} with client ID {}", brokerUrl, clientId);
            mqttClient.connect(mqttConnectOptions);
            logger.info("Successfully connected to MQTT broker.");
            // Subscribe to S20 status topic upon successful connection
            subscribe(s20StatusTopic, 1); // QoS 1 for status updates
        } catch (MqttException e) {
            logger.error("Failed to connect to MQTT broker: {}", e.getMessage());
            // In a real application, you might implement a retry mechanism here.
        }
    }

    /**
     * Disconnects the MQTT client from the broker.
     * This method is called automatically when the application context is closed.
     */
    @PreDestroy
    public void disconnect() {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                mqttClient.disconnect();
                logger.info("Disconnected from MQTT broker.");
            }
        } catch (MqttException e) {
            logger.error("Error disconnecting MQTT client: {}", e.getMessage(), e);
        }
    }

    /**
     * Publishes a message to a specified MQTT topic.
     *
     * @param topic   The topic to publish to.
     * @param payload The message payload.
     * @param qos     Quality of Service (0, 1, or 2).
     * @param retained Whether the message should be retained by the broker.
     */
    public void publish(String topic, String payload, int qos, boolean retained) {
        if (mqttClient == null || !mqttClient.isConnected()) {
            logger.warn("MQTT client is not connected. Cannot publish message to topic: {}", topic);
            return;
        }
        try {
            MqttMessage message = new MqttMessage(payload.getBytes());
            message.setQos(qos);
            message.setRetained(retained);
            mqttClient.publish(topic, message);
            logger.info("Published message to topic '{}': {}", topic, payload);
        } catch (MqttException e) {
            logger.error("Error publishing message to topic '{}': {}", topic, e.getMessage(), e);
        }
    }

    /**
     * Subscribes to a specified MQTT topic.
     *
     * @param topic The topic to subscribe to.
     * @param qos   Quality of Service (0, 1, or 2).
     */
    public void subscribe(String topic, int qos) {
        if (mqttClient == null || !mqttClient.isConnected()) {
            logger.warn("MQTT client is not connected. Cannot subscribe to topic: {}", topic);
            return;
        }
        try {
            mqttClient.subscribe(topic, qos);
            logger.info("Subscribed to topic '{}' with QoS {}", topic, qos);
        } catch (MqttException e) {
            logger.error("Error subscribing to topic '{}': {}", topic, e.getMessage(), e);
        }
    }

    /**
     * Unsubscribes from a specified MQTT topic.
     *
     * @param topic The topic to unsubscribe from.
     */
    public void unsubscribe(String topic) {
        if (mqttClient == null || !mqttClient.isConnected()) {
            logger.warn("MQTT client is not connected. Cannot unsubscribe from topic: {}", topic);
            return;
        }
        try {
            mqttClient.unsubscribe(topic);
            logger.info("Unsubscribed from topic: {}", topic);
        } catch (MqttException e) {
            logger.error("Error unsubscribing from topic '{}': {}", topic, e.getMessage(), e);
        }
    }

    // --- MqttCallback Methods ---

    /**
     * Called when the client loses its connection to the broker.
     *
     * @param throwable The cause of the disconnection.
     */
    @Override
    public void connectionLost(Throwable throwable) {
        logger.warn("MQTT connection lost: {}", throwable.getMessage());
    }

    /**
     * Called when a message arrives from the broker.
     *
     * @param topic   The topic on which the message was received.
     * @param message The message itself.
     * @throws Exception if an error occurs processing the message.
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        String payload = new String(message.getPayload());
        logger.info("Message received - Topic: {}, Payload: {}, QoS: {}", topic, payload, message.getQos());

        // For example, parse JSON payload, update database, trigger events, etc.
        if (topic.startsWith("s20/commands")) {
            logger.info("S20 Status Update: {}", payload);
        } else if (topic.equals("s20/events")) {
            logger.info("S20 Event: {}", payload);

        }
    }

    /**
     * Called when a message has been delivered to the broker.
     *
     * @param iMqttDeliveryToken The token for the message that was delivered.
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken iMqttDeliveryToken) {
        logger.info("Message delivered: {}", iMqttDeliveryToken.getMessageId());
    }


}

