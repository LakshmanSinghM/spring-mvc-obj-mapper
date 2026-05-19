package com.lakshman.onlinestore.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductReferenceDto {

    @NotNull(message = "Product ID is required for order items")
    private Long productId;
}