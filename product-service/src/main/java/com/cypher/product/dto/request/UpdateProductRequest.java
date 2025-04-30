package com.cypher.product.dto.request;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public class UpdateProductRequest {
    @Size(min = 2, max = 255) private String name;
    private String description;
    @DecimalMin(value = "0.0", inclusive = false) private BigDecimal price;
    @Min(0) private Integer stockQuantity;
    private String category;
    private String imageUrl;
    private String status;
    public String getName() { return name; }
    public void setName(String n) { this.name = n; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal p) { this.price = p; }
    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer s) { this.stockQuantity = s; }
    public String getCategory() { return category; }
    public void setCategory(String c) { this.category = c; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String i) { this.imageUrl = i; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
}
