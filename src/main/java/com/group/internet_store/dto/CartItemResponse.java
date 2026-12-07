package com.group.internet_store.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class CartItemResponse {
    private final Long productId;
    private final String productName;
    private final BigDecimal productPrice;
    private final int quantity;
    private final BigDecimal subTotal;
}
