package com.b2b.integration.orderservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemResponseDto {

    private Long id;
    private String productCode;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;

}