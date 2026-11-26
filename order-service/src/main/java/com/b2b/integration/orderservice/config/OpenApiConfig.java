package com.b2b.integration.orderservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "B2B Order & ERP Billing Integration API",
        version = "1.0.0",
        description = """
            API REST para la gestión de pedidos B2B con integración SOAP a sistema ERP legado.
            
            ## Flujo de integración
            
            1. **Cliente** envía pedido vía `POST /api/orders` (JSON)
            2. **order-service** valida, persiste en PostgreSQL con estado `PENDING`
            3. **order-service** invoca servicio SOAP del `erp-billing-adapter` (`http://erp-billing-adapter:8081/ws`)
            4. **ERP (SOAP)** procesa y devuelve número de factura + estado (`APPROVED`/`REJECTED`)
            5. **order-service** actualiza pedido a `INVOICED` (con `invoiceNumber`) o `FAILED`
            
            ## Servicios involucrados
            
            - **order-service** (puerto 8080): API REST + PostgreSQL
            - **erp-billing-adapter** (puerto 8081): Simulador ERP SOAP con WSDL
            - **postgres-db** (puerto 5432): Base de datos de pedidos
            
            ## Documentación interactiva
            
            - Swagger UI: http://localhost:8080/swagger-ui.html
            - OpenAPI JSON: http://localhost:8080/v3/api-docs
            """,
        contact = @Contact(
            name = "B2B Integration Team",
            email = "integration@b2b.example.com"
        )
    ),
    servers = {
        @Server(url = "http://localhost:8080", description = "Desarrollo local (Docker Compose)"),
        @Server(url = "http://order-service:8080", description = "Docker interno (red b2b-network)")
    }
)
public class OpenApiConfig {
}