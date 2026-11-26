package com.b2b.integration.orderservice.dto;

import com.b2b.integration.orderservice.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponseDto {

    private Long id;
    private String customerName;
    private String customerTaxId;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private String invoiceNumber;
    private LocalDateTime createdAt;
    private List<OrderItemResponseDto> items;

}