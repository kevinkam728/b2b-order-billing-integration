package com.b2b.integration.orderservice.service;

import com.b2b.integration.orderservice.dto.OrderItemRequestDto;
import com.b2b.integration.orderservice.dto.OrderItemResponseDto;
import com.b2b.integration.orderservice.dto.OrderRequestDto;
import com.b2b.integration.orderservice.dto.OrderResponseDto;
import com.b2b.integration.orderservice.entity.Order;
import com.b2b.integration.orderservice.entity.OrderItem;
import com.b2b.integration.orderservice.enums.OrderStatus;
import com.b2b.integration.orderservice.exception.OrderNotFoundException;
import com.b2b.integration.orderservice.generated.GenerateInvoiceRequest;
import com.b2b.integration.orderservice.generated.GenerateInvoiceResponse;
import com.b2b.integration.orderservice.generated.InvoiceStatus;
import com.b2b.integration.orderservice.config.SoapClientConfig;
import com.b2b.integration.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ws.client.core.WebServiceTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final WebServiceTemplate webServiceTemplate;
    private final SoapClientConfig.SoapRequestBuilder soapRequestBuilder;

    /**
     * Creates a new order, persists it as PENDING, invokes SOAP billing service,
     * and updates the order status based on the SOAP response.
     */
    @Transactional
    public OrderResponseDto createOrder(OrderRequestDto requestDto) {
        log.info("Creating new order for customer: {}", requestDto.getCustomerTaxId());

        // 1. Create and persist order in PENDING state
        Order order = mapToOrder(requestDto);
        order.setStatus(OrderStatus.PENDING);
        order = orderRepository.save(order);
        log.debug("Order saved with ID: {} in PENDING state", order.getId());

        // 2. Invoke SOAP billing service
        GenerateInvoiceResponse soapResponse = invokeBillingService(order);

        // 3. Update order based on SOAP response
        updateOrderFromSoapResponse(order, soapResponse);
        order = orderRepository.save(order);
        log.info("Order {} updated to status: {} with invoice: {}",
                order.getId(), order.getStatus(), order.getInvoiceNumber());

        // 4. Return response DTO
        return mapToResponseDto(order);
    }

    /**
     * Retrieves all orders.
     */
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves an order by ID, throws OrderNotFoundException if not found.
     */
    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + id));
        return mapToResponseDto(order);
    }

    /**
     * Maps OrderRequestDto to Order entity with items.
     */
    private Order mapToOrder(OrderRequestDto dto) {
        Order order = Order.builder()
                .customerName(dto.getCustomerName())
                .customerTaxId(dto.getCustomerTaxId())
                .totalAmount(BigDecimal.ZERO) // Will be calculated from items
                .build();

        if (dto.getItems() != null) {
            for (OrderItemRequestDto itemDto : dto.getItems()) {
                OrderItem item = OrderItem.builder()
                        .productCode(itemDto.getProductCode())
                        .quantity(itemDto.getQuantity())
                        .unitPrice(itemDto.getUnitPrice())
                        .build();
                item.calculateLineTotal();
                order.addItem(item);
            }
        }

        // Calculate total amount from items
        order.setTotalAmount(order.calculateTotalAmount());

        return order;
    }

    /**
     * Invokes the SOAP billing service using WebServiceTemplate.
     */
    private GenerateInvoiceResponse invokeBillingService(Order order) {
        try {
            log.info("Invoking SOAP billing service for order: {}", order.getId());

            GenerateInvoiceRequest request = soapRequestBuilder.buildRequest(
                    order.getId(),
                    order.getCustomerTaxId(),
                    order.getCustomerName(),
                    order.getTotalAmount()
            );

            // Send SOAP request and receive response
            GenerateInvoiceResponse response = (GenerateInvoiceResponse) webServiceTemplate
                    .marshalSendAndReceive(request);

            log.debug("SOAP response received: status={}, invoiceNumber={}",
                    response.getStatus(), response.getInvoiceNumber());

            return response;

        } catch (Exception e) {
            log.error("Error invoking SOAP billing service for order: {}", order.getId(), e);
            // Return a REJECTED response to trigger FAILED status
            GenerateInvoiceResponse errorResponse = new GenerateInvoiceResponse();
            errorResponse.setStatus(InvoiceStatus.REJECTED);
            errorResponse.setMessage("Error communicating with billing service: " + e.getMessage());
            errorResponse.setInvoiceNumber("");
            return errorResponse;
        }
    }

    /**
     * Updates order entity based on SOAP response.
     */
    private void updateOrderFromSoapResponse(Order order, GenerateInvoiceResponse soapResponse) {
        if (soapResponse.getStatus() == InvoiceStatus.APPROVED) {
            order.setStatus(OrderStatus.INVOICED);
            order.setInvoiceNumber(soapResponse.getInvoiceNumber());
        } else {
            order.setStatus(OrderStatus.FAILED);
            order.setInvoiceNumber(null);
        }
    }

    /**
     * Maps Order entity to OrderResponseDto.
     */
    private OrderResponseDto mapToResponseDto(Order order) {
        List<OrderItemResponseDto> itemDtos = order.getItems().stream()
                .map(item -> OrderItemResponseDto.builder()
                        .id(item.getId())
                        .productCode(item.getProductCode())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .lineTotal(item.getLineTotal())
                        .build())
                .collect(Collectors.toList());

        return OrderResponseDto.builder()
                .id(order.getId())
                .customerName(order.getCustomerName())
                .customerTaxId(order.getCustomerTaxId())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .invoiceNumber(order.getInvoiceNumber())
                .createdAt(order.getCreatedAt())
                .items(itemDtos)
                .build();
    }

}