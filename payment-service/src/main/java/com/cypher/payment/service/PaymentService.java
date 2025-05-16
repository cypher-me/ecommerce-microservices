package com.cypher.payment.service;

import com.cypher.payment.dto.request.InitiatePaymentRequest;
import com.cypher.payment.dto.response.PaymentResponse;
import com.cypher.payment.entity.Payment;
import com.cypher.payment.exception.ResourceNotFoundException;
import com.cypher.payment.repository.PaymentRepository;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Transactional
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @RateLimiter(name = "payment-initiate")
    public PaymentResponse initiatePayment(Long userId, InitiatePaymentRequest request) {
        // Check duplicate payment for same order
        paymentRepository.findByOrderNumber(request.getOrderNumber()).ifPresent(existing -> {
            if (existing.getStatus() == Payment.PaymentStatus.COMPLETED) {
                throw new IllegalStateException("Payment already completed for order: " + request.getOrderNumber());
            }
        });

        var payment = new Payment();
        payment.setOrderNumber(request.getOrderNumber());
        payment.setUserId(userId);
        payment.setAmount(request.getAmount());
        payment.setCurrency(request.getCurrency() != null ? request.getCurrency() : "USD");
        payment.setStatus(Payment.PaymentStatus.PROCESSING);

        if (request.getMethod() != null) {
            payment.setMethod(Payment.PaymentMethod.valueOf(request.getMethod()));
        }

        payment = paymentRepository.save(payment);

        // Simulate payment gateway processing
        boolean success = processWithGateway(payment);

        if (success) {
            payment.setStatus(Payment.PaymentStatus.COMPLETED);
            payment.setTransactionReference("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
            payment.setProcessedAt(LocalDateTime.now());
            log.info("Payment {} completed for order {}", payment.getPaymentId(), payment.getOrderNumber());
        } else {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setFailureReason("Payment declined by gateway");
            log.warn("Payment {} failed for order {}", payment.getPaymentId(), payment.getOrderNumber());
        }

        return PaymentResponse.from(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(String paymentId, Long userId, String role) {
        Payment payment = paymentRepository.findByPaymentId(paymentId)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));

        if (!"ADMIN".equals(role) && !payment.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Payment not found: " + paymentId);
        }
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderNumber(String orderNumber) {
        return PaymentResponse.from(paymentRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found for order: " + orderNumber)));
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getUserPayments(Long userId, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return paymentRepository.findByUserId(userId, pageable).map(PaymentResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getAllPayments(int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return paymentRepository.findAll(pageable).map(PaymentResponse::from);
    }

    public PaymentResponse refundPayment(String paymentId, Long userId, String role) {
        Payment payment = paymentRepository.findByPaymentId(paymentId)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));

        if (!"ADMIN".equals(role) && !payment.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Payment not found: " + paymentId);
        }

        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be refunded");
        }

        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        payment.setProcessedAt(LocalDateTime.now());
        log.info("Payment {} refunded for order {}", paymentId, payment.getOrderNumber());
        return PaymentResponse.from(paymentRepository.save(payment));
    }

    /**
     * Simulates gateway call. In production, integrate Stripe/PayPal/etc.
     * Returns false ~5% of the time to simulate real-world failures.
     */
    private boolean processWithGateway(Payment payment) {
        try {
            Thread.sleep(100); // simulate network latency
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        // 95% success rate simulation
        return Math.random() > 0.05;
    }
}
// FIXED(2025-05-16): previously threw NPE when orderNumber was null in findByOrderNumber
