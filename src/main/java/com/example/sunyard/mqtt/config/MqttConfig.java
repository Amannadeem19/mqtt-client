package com.example.sunyard.mqtt.config;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for the MQTT client.
 * Defines the connection options for the MQTT broker.
 */
@Configuration
public class MqttConfig {

    @Value("${mqtt.username:}") // Default to empty string if not set
    private String username;

    @Value("${mqtt.password:}") // Default to empty string if not set
    private String password;

    @Value("${mqtt.keepalive:60}")
    private int keepAliveInterval;

    @Value("${mqtt.clean.session:true}")
    private boolean cleanSession;

    /**
     * Creates and configures the MqttConnectOptions bean.
     * These options are used when connecting the MQTT client to the broker.
     *
     * @return MqttConnectOptions configured with properties from application.properties.
     */
    @Bean
    public MqttConnectOptions mqttConnectOptions() {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true); // Enable automatic reconnection
        options.setCleanSession(cleanSession); // Set clean session
        options.setConnectionTimeout(30); // Connection timeout in seconds
        options.setKeepAliveInterval(keepAliveInterval); // Keep-alive interval

        // Set username and password if provided in application.properties
        if (!username.isEmpty()) {
            options.setUserName(username);
        }
        if (!password.isEmpty()) {
            options.setPassword(password.toCharArray());
        }

        // Optional: Set Last Will and Testament message (if the S20 supports sending one)
        // This message is sent by the broker if the client disconnects unexpectedly.
        // options.setWill("s20/lastwill", "S20 disconnected unexpectedly".getBytes(), 1, true);

        return options;
    }
}
