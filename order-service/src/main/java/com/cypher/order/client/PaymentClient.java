package com.cypher.order.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class PaymentClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);

    private final RestTemplate restTemplate;

    @Value("${services.payment-service.url:http://payment-service}")
    private String paymentServiceUrl;

    public PaymentClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @CircuitBreaker(name = "payment-service", fallbackMethod = "initiatePaymentFallback")
    @Retry(name = "payment-service")
    public PaymentDto initiatePayment(String orderNumber, BigDecimal amount, Long userId) {
        String url = paymentServiceUrl + "/api/v1/payments";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-User-Id", userId.toString());

        var body = Map.of(
            "orderNumber", orderNumber,
            "amount", amount,
            "currency", "USD"
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        var response = restTemplate.postForObject(url, request, Map.class);

        if (response == null) throw new RuntimeException("Payment initiation failed");

        var dto = new PaymentDto();
        dto.setPaymentId((String) response.get("paymentId"));
        dto.setStatus((String) response.get("status"));
        dto.setAmount(new BigDecimal(response.get("amount").toString()));
        return dto;
    }

    public PaymentDto initiatePaymentFallback(String orderNumber, BigDecimal amount, Long userId, Throwable t) {
        log.error("Payment service unavailable for order {}: {}", orderNumber, t.getMessage());
        throw new RuntimeException("Payment service is currently unavailable. Please try again later.");
    }

    public static class PaymentDto {
        private String paymentId;
        private String status;
        private BigDecimal amount;

        public String getPaymentId() { return paymentId; }
        public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
    }
}
