
package com.ghartak.controller;

import com.ghartak.dto.ProductRequest;
import com.ghartak.dto.ProductResponse;
import com.ghartak.entity.Product;
import com.ghartak.mapper.ProductMapper;
import com.ghartak.service.ProductService;
import com.ghartak.service.CloudinaryService;

import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolation;

import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "http://localhost:5173")
public class ProductController {

    private final ProductService productService;
    private final CloudinaryService cloudinaryService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public ProductController(
            ProductService productService,
            CloudinaryService cloudinaryService,
            ObjectMapper objectMapper,
            Validator validator) {

        this.productService = productService;
        this.cloudinaryService = cloudinaryService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @GetMapping
    public List<ProductResponse> getAllProducts() {
        return productService.getAllProducts()
                .stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public ProductResponse getProductById(@PathVariable Long id) {
        return ProductMapper.toResponse(
                productService.getProductById(id));
    }

    @PostMapping
    public ProductResponse addProduct(
            @Valid @RequestBody ProductRequest request) {

        Product product = ProductMapper.toEntity(request);

        return ProductMapper.toResponse(
                productService.addProduct(product));
    }

    @PutMapping("/{id}")
    public ProductResponse updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {

        Product product = ProductMapper.toEntity(request);

        return ProductMapper.toResponse(
                productService.updateProduct(id, product));
    }

    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
    }

    @GetMapping("/search")
    public List<ProductResponse> searchProducts(
            @RequestParam String keyword) {

        return productService.searchProducts(keyword)
                .stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    @GetMapping("/category/{category}")
    public List<ProductResponse> getProductsByCategory(
            @PathVariable String category) {

        return productService.getProductsByCategory(category)
                .stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    @GetMapping("/filter")
    public List<ProductResponse> filterProducts(
            @RequestParam String category,
            @RequestParam String keyword) {

        return productService.filterProducts(category, keyword)
                .stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    @GetMapping("/page")
    public Page<ProductResponse> getProductsWithPagination(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        return productService.getProductsWithPagination(
                page, size, sortBy, direction)
                .map(ProductMapper::toResponse);
    }

    @PostMapping(value = "/with-image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> addProductWithImage(
            @RequestParam("product") String productJson,
            @RequestParam("file") MultipartFile file) throws IOException {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Product image is required"));
        }

        ProductRequest request =
                objectMapper.readValue(productJson, ProductRequest.class);

        Set<ConstraintViolation<ProductRequest>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {
            Map<String, String> errors = new LinkedHashMap<>();

            violations.forEach(v ->
                    errors.put(v.getPropertyPath().toString(),
                            v.getMessage()));

            return ResponseEntity.badRequest().body(errors);
        }

        Product product = ProductMapper.toEntity(request);

        String imageUrl = cloudinaryService.uploadImage(file);
        product.setImageUrl(imageUrl);

        Product savedProduct = productService.addProduct(product);

        return ResponseEntity.ok(ProductMapper.toResponse(savedProduct));
    }
}
