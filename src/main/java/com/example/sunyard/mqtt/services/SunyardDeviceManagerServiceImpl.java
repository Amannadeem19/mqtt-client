package com.example.sunyard.mqtt.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SunyardDeviceManagerServiceImpl implements SunyardDeviceManager{
    private static final Logger logger = LoggerFactory.getLogger(SunyardDeviceManagerServiceImpl.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String MOCK_PAYMENT_GATEWAY_BASE_URL = "file:///C:/Users/DELL/Downloads/payment-gateway.html"; // Adjust this path!
    public static final Map<String, Map<String, String>> pendingTransactions = new ConcurrentHashMap<>();


    @Override
    public String createDynamicQRCode(String requestJson) {
        logger.info("createDynamicQRCode() -> service started  json : " + requestJson);

        JsonNode rootNode = null;
        try {
            rootNode = objectMapper.readTree(requestJson);
        } catch (Exception e) {
            logger.error("Failed to parse incoming JSON from S20: {}", requestJson, e);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Invalid JSON format\"}");
        }

        // Extract parameters from S20 request
        JsonNode dataNode = rootNode.get("data");
        if (dataNode == null) {
            logger.warn("QR code request from S20 missing 'data' object. Request: {}", requestJson);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Missing data object\"}");
        }

        String mchntCd = rootNode.get("mchntCd") != null ? rootNode.get("mchntCd").asText() : null;
        String deviceSn = rootNode.get("deviceSn") != null ? rootNode.get("deviceSn").asText() : null;
        String transAmount = dataNode.get("transAmount") != null ? dataNode.get("transAmount").asText() : null;
        String traceNo = dataNode.get("traceNo") != null ? dataNode.get("traceNo").asText() : null;
        String batchNo = dataNode.get("batchNo") != null ? dataNode.get("batchNo").asText() : null;

        // Basic validation
        if (mchntCd == null || deviceSn == null || transAmount == null || traceNo == null || batchNo == null) {
            logger.warn("QR code request from S20 missing required fields. Request: {}", requestJson);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Missing required fields\"}");
        }

        double amount = 0.0;
        try {
            amount = Double.parseDouble(transAmount);
        } catch (NumberFormatException e) {
            logger.error("Invalid amount format received from S20: {}. Request: {}", transAmount, requestJson);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Invalid amount format\"}");
        }

        // my business logic
        String paymentGatewayTxnId = UUID.randomUUID().toString(); // Unique ID for payment gateway
        String uniqueOrderIdentifier = UUID.randomUUID().toString().substring(0, 20); // Example unique order ID

//        String qrCodeUrl = String.format("%s?txnid=%s&invoiceId=%s&amount=%.2f&device=%s&traceNo=%s&batchNo=%s",
//                MOCK_PAYMENT_GATEWAY_BASE_URL,
//                URLEncoder.encode(paymentGatewayTxnId, StandardCharsets.UTF_8),
//                URLEncoder.encode(mchntCd, StandardCharsets.UTF_8),
//                amount,
//                URLEncoder.encode(deviceSn, StandardCharsets.UTF_8),
//                URLEncoder.encode(traceNo, StandardCharsets.UTF_8),
//                URLEncoder.encode(batchNo, StandardCharsets.UTF_8));
        String qrCodeUrl = "00020101021228760032b74b40ecba1d49a2a6e44d20f34e58b00108NPAYPKKA0224PK75NAYA70000000000002035204549953035865402205802PK5905VENDI6007KARACHI62360125ACDBDA855AA31723207403258070314363044489";
        logger.info("Generated QR code URL for S20 (Device: {}, Amount: {}): {}", deviceSn, amount, qrCodeUrl);

        // --- Construct the Response Payload for S20 ---
        ObjectNode transInfo = objectMapper.createObjectNode();
        transInfo.put("qrcodeUrl", qrCodeUrl);
        transInfo.put("outTradeNo", paymentGatewayTxnId); // Use payment gateway's transaction ID
        transInfo.put("uniqueOrderIdentifier", uniqueOrderIdentifier);

        ObjectNode responseRoot = objectMapper.createObjectNode();
        responseRoot.put("respCode", "00"); // "00" for success
        responseRoot.put("respMsg", "success");
        responseRoot.set("transInfo", transInfo);

        try {
            return objectMapper.writeValueAsString(responseRoot);
        } catch (Exception e) {
            logger.error("Failed to serialize response JSON: {}", responseRoot, e);
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("{\"respCode\": \"99\", \"respMsg\": \"Internal server error\"}");
        }
        return "";
    }

    @Override
    public String sendPaymentStatus(String requestJson) {
        JsonNode rootNode = null;
        try {
            rootNode = objectMapper.readTree(requestJson);
        } catch (Exception e) {
            logger.error("Failed to parse incoming JSON from S20: {}", requestJson, e);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Invalid JSON format\"}");
        }

        JsonNode dataNode = rootNode.get("data");
        if (dataNode == null) {
            logger.warn("S20 trade request missing 'data' object. Request: {}", requestJson);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Missing data object\"}");
        }

        String transType = dataNode.get("transType") != null ? dataNode.get("transType").asText() : null;
        String mchntCd = rootNode.get("mchntCd") != null ? rootNode.get("mchntCd").asText() : null;
        String deviceSn = rootNode.get("deviceSn") != null ? rootNode.get("deviceSn").asText() : null;

        if (transType == null || mchntCd == null || deviceSn == null) {
            logger.warn("S20 trade request missing essential fields (transType, mchntCd, deviceSn). Request: {}", requestJson);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Missing essential fields\"}");
        }

        // Introduce a 10-second delay before processing and responding
        try {
            logger.info("Delaying response for 10 seconds as requested...");
            Thread.sleep(22000); // 10000 milliseconds = 10 seconds
            logger.info("Delay complete. Processing request.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("Thread interrupted during delay: {}", e.getMessage());
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("{\"respCode\": \"99\", \"respMsg\": \"Server interrupted\"}");
        }
            // --- Handle QR Code Generation Request (transType: 1102) ---
        if ("1102".equals(transType)) {
            // The following fields are still extracted for logging, but not used for tracking
            String transAmount = dataNode.get("transAmount") != null ? dataNode.get("transAmount").asText() : null;
            String traceNo = dataNode.get("traceNo") != null ? dataNode.get("traceNo").asText() : null;
            String batchNo = dataNode.get("batchNo") != null ? dataNode.get("batchNo").asText() : null;

            if (transAmount == null || traceNo == null || batchNo == null) {
                logger.warn("QR code request missing required fields. Request: {}", requestJson);
//                return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Missing required fields for QR\"}");
            }

            double amount = 0.0;
            try {
                amount = Double.parseDouble(transAmount);
            } catch (NumberFormatException e) {
                logger.error("Invalid amount format received from S20: {}. Request: {}", transAmount, requestJson);
//                return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Invalid amount format\"}");
            }

            // Generate mock IDs, but they won't be tracked
            String paymentGatewayTxnId = UUID.randomUUID().toString();
            String invoiceId = "INV-" + traceNo + "-" + batchNo;

            // Use the static QR code URL provided by the user
            String qrCodeUrl = "00020101021228760032b74b40ecba1d49a2a6e44d20f34e58b00108NPAYPKKA0224PK75NAYA70000000000002035204549953035865402105802PK5905VENDI6007KARACHI62360125ACDBDA855AA31723207403258070314363044489";


            logger.info("Generated Static QR code Data for S20 (Device: {}, Amount: {}): {}", deviceSn, amount, qrCodeUrl);

            // --- Construct the Response Payload for S20 (Always Success) ---
            ObjectNode transInfo = objectMapper.createObjectNode();
            transInfo.put("qrcodeUrl", qrCodeUrl); // S20 will display this static QR code data
            transInfo.put("outTradeNo", paymentGatewayTxnId); // Mock transaction ID
            transInfo.put("uniqueOrderIdentifier", invoiceId); // Mock invoice ID

            ObjectNode responseRoot = objectMapper.createObjectNode();
            responseRoot.put("respCode", "00"); // Always success
            responseRoot.put("respMsg", "success");
            responseRoot.set("transInfo", transInfo);

            try {
//                return ResponseEntity.ok(objectMapper.writeValueAsString(responseRoot));
            } catch (Exception e) {
                logger.error("Failed to serialize response JSON: {}", responseRoot, e);
//                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("{\"respCode\": \"99\", \"respMsg\": \"Internal server error\"}");
            }
        }
        // --- Handle Payment Status Check Request (transType: 1104) ---
        else if ("1104".equals(transType)) {
            // The 'outTradeNo' is extracted for logging, but not used for lookup
            String outTradeNo = dataNode.get("outTradeNo") != null ? dataNode.get("outTradeNo").asText() : null;

            if (outTradeNo == null) {
                logger.warn("Payment check request missing 'outTradeNo'. Request: {}", requestJson);
//                return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Missing outTradeNo for check pay\"}");
            }

            // Always return COMPLETED (transStatus = 2)
            int s20TransStatus = 2; // Always COMPLETED (2)

            ObjectNode responseRoot = objectMapper.createObjectNode();
            ObjectNode transInfo = objectMapper.createObjectNode();

            transInfo.put("transStatus", String.valueOf(s20TransStatus));
            responseRoot.put("respCode", "00"); // Always success
            responseRoot.put("respMsg", "success");
            responseRoot.set("transInfo", transInfo);
            logger.info("Responding to S20 checkPay for {}: Always reporting COMPLETED (Status {})", outTradeNo, s20TransStatus);

            try {
                return objectMapper.writeValueAsString(responseRoot);
            } catch (Exception e) {
                logger.error("Failed to serialize response JSON for checkPay: {}", responseRoot, e);
//                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("{\"respCode\": \"99\", \"respMsg\": \"Internal server error\"}");
            }
        }
        // --- Handle Unknown Transaction Type ---
        else {
            logger.warn("Received unknown transType from S20: {}. Request: {}", transType, requestJson);
//            return ResponseEntity.badRequest().body("{\"respCode\": \"99\", \"respMsg\": \"Unknown transaction type\"}");
        }
        return "";
    }
}
