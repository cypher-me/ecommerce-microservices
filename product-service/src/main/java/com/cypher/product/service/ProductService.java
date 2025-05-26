package com.cypher.product.service;

import com.cypher.product.dto.request.CreateProductRequest;
import com.cypher.product.dto.request.UpdateProductRequest;
import com.cypher.product.dto.response.ProductResponse;
import com.cypher.product.entity.Product;
import com.cypher.product.exception.ConflictException;
import com.cypher.product.exception.ResourceNotFoundException;
import com.cypher.product.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ProductResponse createProduct(CreateProductRequest request) {
        if (request.getSku() != null && productRepository.existsBySku(request.getSku())) {
            throw new ConflictException("Product with SKU already exists: " + request.getSku());
        }
        var product = new Product();
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(request.getCategory());
        product.setSku(request.getSku());
        product.setImageUrl(request.getImageUrl());
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(int page, int size, String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).descending());
        return productRepository.findByStatus(Product.ProductStatus.ACTIVE, pageable)
            .map(ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return ProductResponse.from(findById(id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getProductsByCategory(String category, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return productRepository.findByCategoryAndStatus(category, Product.ProductStatus.ACTIVE, pageable)
            .map(ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(String query, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return productRepository.searchProducts(query, pageable).map(ProductResponse::from);
    }

    public ProductResponse updateProduct(Long id, UpdateProductRequest request) {
        Product product = findById(id);
        if (request.getName() != null) product.setName(request.getName());
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getPrice() != null) product.setPrice(request.getPrice());
        if (request.getStockQuantity() != null) product.setStockQuantity(request.getStockQuantity());
        if (request.getCategory() != null) product.setCategory(request.getCategory());
        if (request.getImageUrl() != null) product.setImageUrl(request.getImageUrl());
        if (request.getStatus() != null) {
            product.setStatus(Product.ProductStatus.valueOf(request.getStatus()));
        }
        return ProductResponse.from(productRepository.save(product));
    }

    public void deleteProduct(Long id) {
        Product product = findById(id);
        product.setStatus(Product.ProductStatus.INACTIVE);
        productRepository.save(product);
    }

    public ProductResponse updateStock(Long id, int quantity) {
        Product product = findById(id);
        int newStock = product.getStockQuantity() + quantity;
        if (newStock < 0) throw new IllegalArgumentException("Insufficient stock");
        product.setStockQuantity(newStock);
        if (newStock == 0) product.setStatus(Product.ProductStatus.OUT_OF_STOCK);
        else if (product.getStatus() == Product.ProductStatus.OUT_OF_STOCK) {
            product.setStatus(Product.ProductStatus.ACTIVE);
        }
        return ProductResponse.from(productRepository.save(product));
    }

    private Product findById(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }
}

    // TODO(v1.2): publish low-stock event when stockQuantity < threshold
    // Can be done via Spring Application Events or a message broker (Kafka/RabbitMQ)
