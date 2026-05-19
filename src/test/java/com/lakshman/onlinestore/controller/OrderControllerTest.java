package com.lakshman.onlinestore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lakshman.onlinestore.model.*;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Product laptop;
    private Product phone;

    @BeforeEach
    public void setup() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        customerRepository.deleteAll();

        laptop = Product.builder().name("Laptop").description("Dell XPS").price(new BigDecimal("1200.00")).quantityInStock(5).build();
        phone = Product.builder().name("Phone").description("iPhone 15").price(new BigDecimal("800.00")).quantityInStock(10).build();

        laptop = productRepository.save(laptop);
        phone = productRepository.save(phone);
    }

    @Test
    public void testPlaceOrder_Success() throws Exception {
        Customer customer = Customer.builder()
                .firstName("Lakshman")
                .lastName("Singh")
                .email("lakshman@example.com")
                .contactNumber("1234567890")
                .build();

        // Placing order for 1 Laptop and 2 Phones
        Order orderRequest = Order.builder()
                .customer(customer)
                .products(List.of(
                        Product.builder().productId(laptop.getProductId()).build(),
                        Product.builder().productId(phone.getProductId()).build(),
                        Product.builder().productId(phone.getProductId()).build()
                ))
                .shippingAddress("123 Main St, New Delhi")
                .build();

        String jsonRequest = objectMapper.writeValueAsString(orderRequest);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.orderId", notNullValue()))
                .andExpect(jsonPath("$.customer.email", is("lakshman@example.com")))
                .andExpect(jsonPath("$.products", hasSize(3)))
                .andExpect(jsonPath("$.totalPrice", is(2800.00))) // 1200 + 800 + 800
                .andExpect(jsonPath("$.orderStatus", is("PENDING")))
                .andExpect(jsonPath("$.shippingAddress", is("123 Main St, New Delhi")));

        // Verify stock decremented
        Product updatedLaptop = productRepository.findById(laptop.getProductId()).orElseThrow();
        Product updatedPhone = productRepository.findById(phone.getProductId()).orElseThrow();

        assertEquals(4, updatedLaptop.getQuantityInStock()); // 5 - 1
        assertEquals(8, updatedPhone.getQuantityInStock());  // 10 - 2
    }

    @Test
    public void testPlaceOrder_InsufficientStock() throws Exception {
        Customer customer = Customer.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john@example.com")
                .contactNumber("0987654321")
                .build();

        // Attempting to order 6 Laptops (only 5 in stock)
        Order orderRequest = Order.builder()
                .customer(customer)
                .products(List.of(
                        Product.builder().productId(laptop.getProductId()).build(),
                        Product.builder().productId(laptop.getProductId()).build(),
                        Product.builder().productId(laptop.getProductId()).build(),
                        Product.builder().productId(laptop.getProductId()).build(),
                        Product.builder().productId(laptop.getProductId()).build(),
                        Product.builder().productId(laptop.getProductId()).build()
                ))
                .shippingAddress("456 Broad St, Mumbai")
                .build();

        String jsonRequest = objectMapper.writeValueAsString(orderRequest);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message", containsString("Insufficient stock for product 'Laptop'")));

        // Verify stock was not decremented due to rollback
        Product updatedLaptop = productRepository.findById(laptop.getProductId()).orElseThrow();
        assertEquals(5, updatedLaptop.getQuantityInStock());
    }

    @Test
    public void testPlaceOrder_ValidationFailure() throws Exception {
        // Customer fields missing, shipping address blank, empty products
        Customer customer = Customer.builder().firstName("").lastName("").email("invalid-email").contactNumber("").build();
        Order orderRequest = Order.builder()
                .customer(customer)
                .products(List.of())
                .shippingAddress("")
                .build();

        String jsonRequest = objectMapper.writeValueAsString(orderRequest);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.details", hasItem(containsString("customer.firstName: First name is required"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("customer.email: Invalid email address format"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("shippingAddress: Shipping address is required"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("products: Order must contain at least one product"))));
    }

    @Test
    public void testGetOrderById_Success() throws Exception {
        Customer customer = Customer.builder()
                .firstName("Jane")
                .lastName("Smith")
                .email("jane@example.com")
                .contactNumber("1112223333")
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Order order = Order.builder()
                .customer(savedCustomer)
                .products(List.of(laptop))
                .shippingAddress("789 Oak Ave, Bangalore")
                .totalPrice(laptop.getPrice())
                .orderDate(java.time.LocalDateTime.now())
                .orderStatus(OrderStatus.PENDING)
                .build();

        Order savedOrder = orderRepository.save(order);

        mockMvc.perform(get("/api/orders/" + savedOrder.getOrderId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.orderId", is(savedOrder.getOrderId().intValue())))
                .andExpect(jsonPath("$.customer.email", is("jane@example.com")))
                .andExpect(jsonPath("$.shippingAddress", is("789 Oak Ave, Bangalore")))
                .andExpect(jsonPath("$.totalPrice", is(1200.00)));
    }

    @Test
    public void testGetOrderById_NotFound() throws Exception {
        mockMvc.perform(get("/api/orders/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Not Found")))
                .andExpect(jsonPath("$.message", containsString("Order not found with ID 999")));
    }
}