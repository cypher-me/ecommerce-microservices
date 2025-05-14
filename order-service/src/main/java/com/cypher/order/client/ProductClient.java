package com.cypher.order.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class ProductClient {

    private static final Logger log = LoggerFactory.getLogger(ProductClient.class);

    private final RestTemplate restTemplate;

    @Value("${services.product-service.url:http://product-service}")
    private String productServiceUrl;

    public ProductClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @CircuitBreaker(name = "product-service", fallbackMethod = "getProductFallback")
    @Retry(name = "product-service")
    public ProductDto getProduct(Long productId) {
        String url = productServiceUrl + "/api/v1/products/" + productId;
        var response = restTemplate.getForObject(url, Map.class);
        if (response == null) throw new RuntimeException("Product not found: " + productId);

        var dto = new ProductDto();
        dto.setId(((Number) response.get("id")).longValue());
        dto.setName((String) response.get("name"));
        dto.setPrice(new BigDecimal(response.get("price").toString()));
        dto.setStockQuantity((Integer) response.get("stockQuantity"));
        dto.setStatus((String) response.get("status"));
        return dto;
    }

    @CircuitBreaker(name = "product-service", fallbackMethod = "updateStockFallback")
    @Retry(name = "product-service")
    public void updateStock(Long productId, int delta) {
        String url = productServiceUrl + "/api/v1/products/" + productId + "/stock?quantity=" + delta;
        restTemplate.patchForObject(url, null, Map.class);
    }

    public ProductDto getProductFallback(Long productId, Throwable t) {
        log.warn("Product service unavailable for product {}: {}", productId, t.getMessage());
        throw new RuntimeException("Product service is currently unavailable. Please try again later.");
    }

    public void updateStockFallback(Long productId, int delta, Throwable t) {
        log.error("Failed to update stock for product {}: {}", productId, t.getMessage());
        throw new RuntimeException("Stock update failed. Please try again later.");
    }

    public static class ProductDto {
        private Long id;
        private String name;
        private BigDecimal price;
        private Integer stockQuantity;
        private String status;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public Integer getStockQuantity() { return stockQuantity; }
        public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
// NOTE: stock update is not transactional across services; 
// a saga/compensation pattern should be added in v2
