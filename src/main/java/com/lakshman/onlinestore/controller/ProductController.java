package com.lakshman.onlinestore.controller;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lakshman.onlinestore.dto.ProductDto;
import com.lakshman.onlinestore.model.Product;
import com.lakshman.onlinestore.service.ProductService;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ObjectMapper objectMapper;
    private final Validator validator;


    @GetMapping
    public ResponseEntity<String> getAllProducts() throws JsonProcessingException {
        List<Product> products = productService.getAllProducts();
        String jsonResponse = objectMapper.writeValueAsString(products);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<String> getProductById(@PathVariable Long id) throws JsonProcessingException {
        Product product = productService.getProductById(id);
        String jsonResponse = objectMapper.writeValueAsString(product);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonResponse);
    }

    @PostMapping
    public ResponseEntity<String> createProduct(@RequestBody String json) throws JsonProcessingException {

        ProductDto productDto = objectMapper.readValue(json, ProductDto.class);

        
        Set<ConstraintViolation<ProductDto>> violations = validator.validate(productDto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        
        Product product = productDto.toEntity();
        Product savedProduct = productService.createProduct(product);

        
        String jsonResponse = objectMapper.writeValueAsString(savedProduct);

        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonResponse);
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> updateProduct(@PathVariable Long id, @RequestBody String json) throws JsonProcessingException {
        
        ProductDto productDto = objectMapper.readValue(json, ProductDto.class);

        // Validate ProductDto object fields manually
        Set<ConstraintViolation<ProductDto>> violations = validator.validate(productDto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

      
        Product productDetails = productDto.toEntity();
        Product updatedProduct = productService.updateProduct(id, productDetails);

       
        String jsonResponse = objectMapper.writeValueAsString(updatedProduct);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonResponse);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
