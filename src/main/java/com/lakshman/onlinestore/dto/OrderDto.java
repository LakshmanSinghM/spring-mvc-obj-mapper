package com.lakshman.onlinestore.dto;

import com.lakshman.onlinestore.model.Order;
import com.lakshman.onlinestore.model.Product;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderDto {

    @NotNull(message = "Customer details are required")
    @Valid
    private CustomerDto customer;

    @NotEmpty(message = "Order must contain at least one product")
    @Valid
    private List<ProductReferenceDto> products;

    @NotBlank(message = "Shipping address is required")
    private String shippingAddress;

    public Order toEntity() {
        List<Product> entityProducts = new ArrayList<>();
        if (this.products != null) {
            for (ProductReferenceDto ref : this.products) {
                entityProducts.add(Product.builder().productId(ref.getProductId()).build());
            }
        }
        return Order.builder()
                .customer(this.customer != null ? this.customer.toEntity() : null)
                .products(entityProducts)
                .shippingAddress(this.shippingAddress)
                .build();
    }
}
