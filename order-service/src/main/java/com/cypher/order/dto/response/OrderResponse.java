package com.cypher.order.dto.response;

import com.cypher.order.entity.Order;
import com.cypher.order.entity.OrderItem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderResponse {

    private Long id;
    private String orderNumber;
    private Long userId;
    private String status;
    private BigDecimal totalAmount;
    private String shippingAddress;
    private String paymentId;
    private List<OrderItemResponse> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static OrderResponse from(Order order) {
        var r = new OrderResponse();
        r.id = order.getId();
        r.orderNumber = order.getOrderNumber();
        r.userId = order.getUserId();
        r.status = order.getStatus().name();
        r.totalAmount = order.getTotalAmount();
        r.shippingAddress = order.getShippingAddress();
        r.paymentId = order.getPaymentId();
        r.createdAt = order.getCreatedAt();
        r.updatedAt = order.getUpdatedAt();
        r.items = order.getItems().stream().map(OrderItemResponse::from).toList();
        return r;
    }

    public Long getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public Long getUserId() { return userId; }
    public String getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getShippingAddress() { return shippingAddress; }
    public String getPaymentId() { return paymentId; }
    public List<OrderItemResponse> getItems() { return items; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public static class OrderItemResponse {
        private Long id;
        private Long productId;
        private String productName;
        private BigDecimal unitPrice;
        private Integer quantity;
        private BigDecimal subtotal;

        public static OrderItemResponse from(OrderItem item) {
            var r = new OrderItemResponse();
            r.id = item.getId();
            r.productId = item.getProductId();
            r.productName = item.getProductName();
            r.unitPrice = item.getUnitPrice();
            r.quantity = item.getQuantity();
            r.subtotal = item.getSubtotal();
            return r;
        }

        public Long getId() { return id; }
        public Long getProductId() { return productId; }
        public String getProductName() { return productName; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public Integer getQuantity() { return quantity; }
        public BigDecimal getSubtotal() { return subtotal; }
    }
}
