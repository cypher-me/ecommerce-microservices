package com.cypher.payment.dto.response;
import com.cypher.payment.entity.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public class PaymentResponse {
    private Long id;
    private String paymentId;
    private String orderNumber;
    private Long userId;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String method;
    private String transactionReference;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    public static PaymentResponse from(Payment p) {
        var r = new PaymentResponse();
        r.id = p.getId(); r.paymentId = p.getPaymentId();
        r.orderNumber = p.getOrderNumber(); r.userId = p.getUserId();
        r.amount = p.getAmount(); r.currency = p.getCurrency();
        r.status = p.getStatus().name(); r.method = p.getMethod().name();
        r.transactionReference = p.getTransactionReference();
        r.failureReason = p.getFailureReason();
        r.createdAt = p.getCreatedAt(); r.processedAt = p.getProcessedAt();
        return r;
    }

    public Long getId() { return id; }
    public String getPaymentId() { return paymentId; }
    public String getOrderNumber() { return orderNumber; }
    public Long getUserId() { return userId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public String getMethod() { return method; }
    public String getTransactionReference() { return transactionReference; }
    public String getFailureReason() { return failureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getProcessedAt() { return processedAt; }
}
