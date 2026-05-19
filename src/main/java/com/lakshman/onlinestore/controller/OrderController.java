package com.lakshman.onlinestore.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lakshman.onlinestore.dto.OrderDto;
import com.lakshman.onlinestore.model.Order;
import com.lakshman.onlinestore.service.OrderService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

   

    @PostMapping
    public ResponseEntity<String> placeOrder(@RequestBody String json) throws JsonProcessingException {
        
        OrderDto orderDto = objectMapper.readValue(json, OrderDto.class);

        //Validate OrderDto object fields manually (including nested customer and products validation)
        Set<ConstraintViolation<OrderDto>> violations = validator.validate(orderDto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        
        Order order = orderDto.toEntity();
        Order placedOrder = orderService.placeOrder(order);

       
        String jsonResponse = objectMapper.writeValueAsString(placedOrder);

        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<String> getOrderById(@PathVariable Long id) throws JsonProcessingException {
        Order order = orderService.getOrderById(id);
        String jsonResponse = objectMapper.writeValueAsString(order);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonResponse);
    }
}