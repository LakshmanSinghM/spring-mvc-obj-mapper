package com.lakshman.onlinestore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lakshman.onlinestore.model.Product;
import com.lakshman.onlinestore.repository.CustomerRepository;
import com.lakshman.onlinestore.repository.OrderRepository;
import com.lakshman.onlinestore.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    public void setup() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    public void testGetAllProducts() throws Exception {
        Product p1 = Product.builder().name("Laptop").description("Dell XPS").price(new BigDecimal("1200.00")).quantityInStock(10).build();
        Product p2 = Product.builder().name("Phone").description("iPhone 15").price(new BigDecimal("999.99")).quantityInStock(20).build();
        productRepository.saveAll(List.of(p1, p2));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name", is("Laptop")))
                .andExpect(jsonPath("$[1].name", is("Phone")));
    }

    @Test
    public void testGetProductById_Success() throws Exception {
        Product p = Product.builder().name("Laptop").description("Dell XPS").price(new BigDecimal("1200.00")).quantityInStock(10).build();
        Product saved = productRepository.save(p);

        mockMvc.perform(get("/api/products/" + saved.getProductId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.productId", is(saved.getProductId().intValue())))
                .andExpect(jsonPath("$.name", is("Laptop")))
                .andExpect(jsonPath("$.price", is(1200.00)))
                .andExpect(jsonPath("$.quantityInStock", is(10)));
    }

    @Test
    public void testGetProductById_NotFound() throws Exception {
        mockMvc.perform(get("/api/products/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Not Found")))
                .andExpect(jsonPath("$.message", containsString("Product not found with ID 999")));
    }

    @Test
    public void testCreateProduct_Success() throws Exception {
        Product p = Product.builder().name("Tablet").description("iPad Air").price(new BigDecimal("599.99")).quantityInStock(15).build();
        String jsonRequest = objectMapper.writeValueAsString(p);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.productId", notNullValue()))
                .andExpect(jsonPath("$.name", is("Tablet")))
                .andExpect(jsonPath("$.quantityInStock", is(15)));
    }

    @Test
    public void testCreateProduct_ValidationFailure() throws Exception {
        // Product name is blank, price is negative, quantity is negative
        Product p = Product.builder().name("").description("iPad Air").price(new BigDecimal("-5.00")).quantityInStock(-2).build();
        String jsonRequest = objectMapper.writeValueAsString(p);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.details", hasSize(3)))
                .andExpect(jsonPath("$.details", hasItem(containsString("name: Product name is required"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("price: Product price must be non-negative"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("quantityInStock: Quantity in stock must be non-negative"))));
    }

    @Test
    public void testCreateProduct_MalformedJson() throws Exception {
        String malformedJson = "{ \"name\": \"Tablet\", \"price\": ";

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(malformedJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Malformed JSON request body")));
    }

    @Test
    public void testUpdateProduct_Success() throws Exception {
        Product p = Product.builder().name("Laptop").description("Dell XPS").price(new BigDecimal("1200.00")).quantityInStock(10).build();
        Product saved = productRepository.save(p);

        Product updatedDetails = Product.builder().name("New Laptop").description("Dell XPS Plus").price(new BigDecimal("1400.00")).quantityInStock(5).build();
        String jsonRequest = objectMapper.writeValueAsString(updatedDetails);

        mockMvc.perform(put("/api/products/" + saved.getProductId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("New Laptop")))
                .andExpect(jsonPath("$.price", is(1400.00)))
                .andExpect(jsonPath("$.quantityInStock", is(5)));
    }

    @Test
    public void testDeleteProduct_Success() throws Exception {
        Product p = Product.builder().name("Laptop").description("Dell XPS").price(new BigDecimal("1200.00")).quantityInStock(10).build();
        Product saved = productRepository.save(p);

        mockMvc.perform(delete("/api/products/" + saved.getProductId()))
                .andExpect(status().isNoContent());

        assertFalse(productRepository.findById(saved.getProductId()).isPresent());
    }
}
