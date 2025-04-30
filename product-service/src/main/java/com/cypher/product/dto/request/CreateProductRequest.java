package com.cypher.product.dto.request;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public class CreateProductRequest {
    @NotBlank(message = "Product name is required") @Size(min = 2, max = 255)
    private String name;
    private String description;
    @NotNull(message = "Price is required") @DecimalMin(value = "0.0", inclusive = false)
    private BigDecimal price;
    @NotNull(message = "Stock quantity is required") @Min(0)
    private Integer stockQuantity;
    @NotBlank(message = "Category is required")
    private String category;
    private String sku;
    private String imageUrl;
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
    public String getSku() { return sku; }
    public void setSku(String s) { this.sku = s; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String i) { this.imageUrl = i; }
}
