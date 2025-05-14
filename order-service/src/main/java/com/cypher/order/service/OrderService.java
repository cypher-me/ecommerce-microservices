package com.cypher.order.service;

import com.cypher.order.client.PaymentClient;
import com.cypher.order.client.ProductClient;
import com.cypher.order.dto.request.CreateOrderRequest;
import com.cypher.order.dto.response.OrderResponse;
import com.cypher.order.entity.Order;
import com.cypher.order.entity.OrderItem;
import com.cypher.order.exception.ResourceNotFoundException;
import com.cypher.order.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final PaymentClient paymentClient;

    public OrderService(OrderRepository orderRepository,
                        ProductClient productClient,
                        PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.paymentClient = paymentClient;
    }

    public OrderResponse createOrder(Long userId, CreateOrderRequest request) {
        var order = new Order();
        order.setUserId(userId);
        order.setOrderNumber(generateOrderNumber());
        order.setShippingAddress(request.getShippingAddress());
        order.setStatus(Order.OrderStatus.PENDING);

        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (var itemReq : request.getItems()) {
            var product = productClient.getProduct(itemReq.getProductId());

            if (!"ACTIVE".equals(product.getStatus())) {
                throw new IllegalArgumentException("Product is not available: " + product.getName());
            }
            if (product.getStockQuantity() < itemReq.getQuantity()) {
                throw new IllegalArgumentException("Insufficient stock for: " + product.getName());
            }

            var item = new OrderItem();
            item.setOrder(order);
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(itemReq.getQuantity());
            item.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity())));

            items.add(item);
            total = total.add(item.getSubtotal());
        }

        order.setItems(items);
        order.setTotalAmount(total);

        Order savedOrder = orderRepository.save(order);

        // Deduct stock for each item
        for (var itemReq : request.getItems()) {
            productClient.updateStock(itemReq.getProductId(), -itemReq.getQuantity());
        }

        // Initiate payment
        var payment = paymentClient.initiatePayment(savedOrder.getOrderNumber(), total, userId);
        savedOrder.setPaymentId(payment.getPaymentId());
        savedOrder.setStatus(Order.OrderStatus.CONFIRMED);

        return OrderResponse.from(orderRepository.save(savedOrder));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getUserOrders(Long userId, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return orderRepository.findByUserId(userId, pageable).map(OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, Long userId, String role) {
        Order order;
        if ("ADMIN".equals(role)) {
            order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        } else {
            order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        }
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(String orderNumber) {
        return OrderResponse.from(orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber)));
    }

    public OrderResponse cancelOrder(Long orderId, Long userId, String role) {
        Order order;
        if ("ADMIN".equals(role)) {
            order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        } else {
            order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        }

        if (order.getStatus() == Order.OrderStatus.SHIPPED ||
            order.getStatus() == Order.OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel order in status: " + order.getStatus());
        }

        // Restore stock
        for (var item : order.getItems()) {
            productClient.updateStock(item.getProductId(), item.getQuantity());
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    public OrderResponse updateOrderStatus(Long orderId, String status) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        order.setStatus(Order.OrderStatus.valueOf(status));
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return orderRepository.findAll(pageable).map(OrderResponse::from);
    }

    private String generateOrderNumber() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String unique = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "ORD-" + timestamp + "-" + unique;
    }
}
// TODO(v1.1): add audit trail for status changes with userId and timestamp
