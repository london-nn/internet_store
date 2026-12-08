package com.group.internet_store.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderResponse {
    private String id;
    private LocalDateTime orderDate;
    private String orderStatus;
    private String orderAddress;
    private BigDecimal totalPrice;
    private List<OrderItemResponse> orderItems;
}
