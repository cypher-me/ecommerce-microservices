package com.cypher.payment.dto.request;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public class InitiatePaymentRequest {
    @NotBlank(message = "Order number is required")
    private String orderNumber;
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    private BigDecimal amount;
    @NotBlank(message = "Currency is required")
    private String currency;
    private String method = "CARD";

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String o) { this.orderNumber = o; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal a) { this.amount = a; }
    public String getCurrency() { return currency; }
    public void setCurrency(String c) { this.currency = c; }
    public String getMethod() { return method; }
    public void setMethod(String m) { this.method = m; }
}
