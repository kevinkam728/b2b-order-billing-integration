package com.b2b.integration.orderservice.controller;

import com.b2b.integration.orderservice.dto.OrderRequestDto;
import com.b2b.integration.orderservice.dto.OrderResponseDto;
import com.b2b.integration.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;

    /**
     * Creates a new order.
     * Validates the request, persists the order, invokes SOAP billing service,
     * and returns the updated order with invoice information.
     *
     * @param requestDto the order creation request
     * @return the created order with status and invoice number (201 Created)
     */
    @PostMapping
    public ResponseEntity<OrderResponseDto> createOrder(@Valid @RequestBody OrderRequestDto requestDto) {
        log.info("Received request to create order for customer: {}", requestDto.getCustomerTaxId());
        OrderResponseDto response = orderService.createOrder(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieves all orders.
     *
     * @return list of all orders
     */
    @GetMapping
    public ResponseEntity<List<OrderResponseDto>> getAllOrders() {
        log.debug("Received request to list all orders");
        List<OrderResponseDto> orders = orderService.getAllOrders();
        return ResponseEntity.ok(orders);
    }

    /**
     * Retrieves an order by ID.
     *
     * @param id the order ID
     * @return the order details (200 OK) or 404 Not Found
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponseDto> getOrderById(@PathVariable Long id) {
        log.debug("Received request to get order by ID: {}", id);
        OrderResponseDto order = orderService.getOrderById(id);
        return ResponseEntity.ok(order);
    }

}