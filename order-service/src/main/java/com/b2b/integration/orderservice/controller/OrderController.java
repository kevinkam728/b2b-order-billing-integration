package com.b2b.integration.orderservice.controller;

import com.b2b.integration.orderservice.dto.OrderRequestDto;
import com.b2b.integration.orderservice.dto.OrderResponseDto;
import com.b2b.integration.orderservice.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Orders", description = "Gestión de pedidos B2B con facturación automática vía SOAP a ERP")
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
    @Operation(
        summary = "Crear y facturar pedido",
        description = """
            Crea un nuevo pedido, lo persiste en PostgreSQL con estado PENDING,
            invoca al servicio SOAP del ERP (erp-billing-adapter) para generar factura,
            y actualiza el estado a INVOICED (con invoiceNumber) o FAILED según respuesta.
            
            **Flujo completo:**
            1. Valida DTO de entrada (Bean Validation)
            2. Guarda Order + OrderItems en PostgreSQL (status=PENDING)
            3. Llama a SOAP: http://erp-billing-adapter:8081/ws (GenerateInvoiceRequest)
            4. ERP valida: totalAmount > 0 y customerTaxId no vacío
            5. Si OK: devuelve invoiceNumber (FAC-A-...) + status=APPROVED
            6. Actualiza Order: status=INVOICED, invoiceNumber
            7. Si ERROR: status=FAILED, invoiceNumber=null
            """,
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "201",
                description = "Pedido creado y facturado exitosamente",
                content = @io.swagger.v3.oas.annotations.media.Content(
                    mediaType = "application/json",
                    schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = OrderResponseDto.class)
                )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400",
                description = "Datos de entrada inválidos (validación Bean Validation)"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "500",
                description = "Error interno comunicando con servicio SOAP"
            )
        }
    )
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
    @Operation(
        summary = "Listar todos los pedidos",
        description = "Obtiene la lista completa de pedidos almacenados en PostgreSQL con sus items y estado de facturación.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "200",
                description = "Lista de pedidos",
                content = @io.swagger.v3.oas.annotations.media.Content(
                    mediaType = "application/json",
                    schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = OrderResponseDto.class)
                )
            )
        }
    )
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
    @Operation(
        summary = "Obtener pedido por ID",
        description = "Recupera el detalle completo de un pedido específico incluyendo sus items y estado de facturación.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "200",
                description = "Detalle del pedido",
                content = @io.swagger.v3.oas.annotations.media.Content(
                    mediaType = "application/json",
                    schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = OrderResponseDto.class)
                )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404",
                description = "Pedido no encontrado"
            )
        }
    )
    public ResponseEntity<OrderResponseDto> getOrderById(@PathVariable Long id) {
        log.debug("Received request to get order by ID: {}", id);
        OrderResponseDto order = orderService.getOrderById(id);
        return ResponseEntity.ok(order);
    }

}