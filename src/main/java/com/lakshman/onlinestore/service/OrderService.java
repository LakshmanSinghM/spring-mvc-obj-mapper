package com.lakshman.onlinestore.service;

import com.lakshman.onlinestore.model.Order;

public interface OrderService {
    Order placeOrder(Order order);
    Order getOrderById(Long id);
}
