package com.lakshman.onlinestore.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lakshman.onlinestore.exception.InsufficientStockException;
import com.lakshman.onlinestore.exception.ResourceNotFoundException;
import com.lakshman.onlinestore.model.Customer;
import com.lakshman.onlinestore.model.Order;
import com.lakshman.onlinestore.model.OrderStatus;
import com.lakshman.onlinestore.model.Product;
import com.lakshman.onlinestore.repository.CustomerRepository;
import com.lakshman.onlinestore.repository.OrderRepository;
import com.lakshman.onlinestore.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;

    @Override
    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID " + id));
    }

    @Override
    public Order placeOrder(Order order) {
        
        Customer customer = order.getCustomer();
        if (customer == null) {
            throw new IllegalArgumentException("Customer is required");
        }

        // Find if customer already exists by email to prevent duplicate entries
        if (customer.getEmail() != null && !customer.getEmail().trim().isEmpty()) {
            customerRepository.findByEmail(customer.getEmail())
                    .ifPresentOrElse(

                          // present then execute
                            existingCustomer -> {
                                // Update existing customer details if they changed
                                existingCustomer.setFirstName(customer.getFirstName());
                                existingCustomer.setLastName(customer.getLastName());
                                existingCustomer.setContactNumber(customer.getContactNumber());
                                order.setCustomer(existingCustomer);
                            },

                            // else block
                            () -> {
                                customer.setCustomerId(null); //creation
                                Customer savedCustomer = customerRepository.save(customer);
                                order.setCustomer(savedCustomer);
                            });
        } else {
            customer.setCustomerId(null);
            Customer savedCustomer = customerRepository.save(customer);
            order.setCustomer(savedCustomer);
        }

        // Calculate Total Price and Update Stock
        List<Product> inputProducts = order.getProducts();

        if (inputProducts == null || inputProducts.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one product");
        }

        List<Product> resolvedProducts = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;

        // Keep track of quantities in this order to check total stock decrement
        Map<Long, Integer> productDeductionCount = new HashMap<>();

        for (Product p : inputProducts) {
            if (p.getProductId() == null) {
                throw new IllegalArgumentException("Each product in the order must have a valid productId");
            }
            Long pid = p.getProductId();
            productDeductionCount.put(pid, productDeductionCount.getOrDefault(pid, 0) + 1);
        }

        // Fetch products, verify stock, and deduct or we can fetch first all the products with the given id and then do will increase performance
        for (Map.Entry<Long, Integer> entry : productDeductionCount.entrySet()) {
            Long pid = entry.getKey();
            int qtyToDeduct = entry.getValue(); // quantity is managed by the number of the items/ids in the json format 

            Product dbProduct = productRepository.findById(pid)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID " + pid));

            if (dbProduct.getQuantityInStock() < qtyToDeduct) {
                throw new InsufficientStockException(
                        String.format("Insufficient stock for product '%s' (ID %d). Available: %d, Ordered: %d",
                                dbProduct.getName(), pid, dbProduct.getQuantityInStock(), qtyToDeduct));
            }

            // Deduct stock
            dbProduct.setQuantityInStock(dbProduct.getQuantityInStock() - qtyToDeduct);
            productRepository.save(dbProduct);

            // Add to resolved products list based on quantity
            for (int i = 0; i < qtyToDeduct; i++) {
                resolvedProducts.add(dbProduct);
                totalPrice = totalPrice.add(dbProduct.getPrice());
            }
        }

        // 3. Finalize Order metadata
        order.setOrderId(null);
        order.setProducts(resolvedProducts);
        order.setTotalPrice(totalPrice);
        order.setOrderDate(LocalDateTime.now());
        order.setOrderStatus(OrderStatus.PENDING);

        return orderRepository.save(order);
    }

    // make the other methods to change the status of the order and all we can do later
}