package com.cypher.product.dto.response;
import com.cypher.product.entity.Product;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public class ProductResponse {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stockQuantity;
    private String category;
    private String sku;
    private String imageUrl;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductResponse from(Product p) {
        var r = new ProductResponse();
        r.id = p.getId(); r.name = p.getName(); r.description = p.getDescription();
        r.price = p.getPrice(); r.stockQuantity = p.getStockQuantity();
        r.category = p.getCategory(); r.sku = p.getSku(); r.imageUrl = p.getImageUrl();
        r.status = p.getStatus().name(); r.createdAt = p.getCreatedAt(); r.updatedAt = p.getUpdatedAt();
        return r;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public Integer getStockQuantity() { return stockQuantity; }
    public String getCategory() { return category; }
    public String getSku() { return sku; }
    public String getImageUrl() { return imageUrl; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
