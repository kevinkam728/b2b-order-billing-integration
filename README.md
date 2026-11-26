# B2B Order-Billing Integration

Sistema de integración B2B que conecta una API REST moderna con un sistema ERP legado basado en SOAP para la gestión de pedidos y facturación.

## 📋 Caso de uso

Este proyecto demuestra la integración entre:
- **Sistemas modernos**: API REST (`order-service`) que reciben pedidos externos, los persisten en PostgreSQL y orquestan el flujo de facturación.
- **Sistemas legados**: Conector SOAP (`erp-billing-adapter`) que simula un ERP antiguo que solo expone servicios web basados en WSDL/XSD.

El flujo completo:
1. Cliente envía pedido vía `POST /api/orders`
2. `order-service` valida, persiste en estado `PENDING`
3. `order-service` invoca al servicio SOAP del `erp-billing-adapter`
4. ERP procesa y devuelve número de factura + estado
4. `order-service` actualiza el pedido a `INVOICED` o `FAILED`

## 🏗️ Arquitectura

```
┌─────────────────┐     REST/JSON      ┌──────────────────┐     SOAP/XML      ┌────────────────────────┐
│   Cliente HTTP  │ ─────────────────► │  order-service   │ ────────────────► │  erp-billing-adapter   │
│  (Postman/curl) │                    │   (Puerto 8080)  │                   │     (Puerto 8081)      │
└─────────────────┘                    └────────┬─────────┘                   └───────────┬────────────┘
                                                │                                     │
                                                │                          ┌────────────▼────────────┐
                                                │                          │     WSDL/XSD Contract   │
                                                │                          │  (billing.xsd shared)   │
                                                │                          └─────────────────────────┘
                                                ▼
                                    ┌─────────────────────┐
                                    │    PostgreSQL       │
                                    │   (orders_db)       │
                                    │   (Puerto 5432)     │
                                    └─────────────────────┘
```

**Red interna Docker**: `b2b-network` (bridge)

## 🚀 Levantar el proyecto

### Prerrequisitos
- Docker 24+
- Docker Compose 2.20+

### Comando único
```bash
docker-compose up --build
```

Esto:
1. Compila ambos microservicios con Maven (multi-stage build)
2. Levanta PostgreSQL con healthcheck
3. Levanta `erp-billing-adapter` en puerto 8081
4. Levanta `order-service` en puerto 8080 (espera a que Postgres esté healthy)

### Verificar que todo funciona
```bash
# Health check order-service
curl http://localhost:8080/actuator/health

# Health check erp-billing-adapter (WSDL)
curl http://localhost:8081/ws/billing.wsdl

# Ver logs
docker-compose logs -f order-service
docker-compose logs -f erp-billing-adapter
```

### Parar y limpiar
```bash
docker-compose down -v   # -v elimina el volumen de Postgres
```

## 📦 Estructura del monorepo

```
/
├── docker-compose.yml
├── README.md
├── .gitignore
├── order-service/           # Microservicio REST + PostgreSQL (puerto 8080)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/com/b2b/orderservice/
│           │   ├── config/
│           │   ├── controller/
│           │   ├── dto/
│           │   ├── entity/
│           │   ├── exception/
│           │   ├── repository/
│           │   ├── service/
│           │   └── OrderServiceApplication.java
│           └── resources/
│               ├── application.yml
│               └── xsd/billing.xsd
└── erp-billing-adapter/     # Microservicio SOAP (puerto 8081)
    ├── Dockerfile
    ├── pom.xml
    └── src/
        └── main/
            ├── java/com/b2b/erpbillingadapter/
            │   ├── config/
            │   ├── endpoint/
            │   └── ErpBillingAdapterApplication.java
            └── resources/
                ├── application.yml
                └── xsd/billing.xsd
```

## 📚 Documentación Interactiva

### Swagger UI (OpenAPI 3)
- **URL**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/v3/api-docs
- Incluye documentación completa de endpoints REST con ejemplos de request/response

### Colección Postman
- **Archivo**: `docs/b2b-integration.postman_collection.json`
- Importar en Postman: `File > Import > Select Files`
- Incluye:
  - `POST Crear y Facturar Pedido` (REST)
  - `GET Listar Pedidos` (REST)
  - `GET Obtener Pedido por ID` (REST)
  - `POST Generar Factura SOAP (Directo al ERP)` (SOAP)
  - `POST Generar Factura SOAP - Caso REJECTED` (SOAP)
  - `GET WSDL del ERP` (WSDL)

## 🧪 Probar la API REST (order-service)

### 1. Crear un pedido (POST /api/orders)

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "Empresa Demo S.A.",
    "customerTaxId": "B12345678",
    "items": [
      { "productCode": "PROD-001", "quantity": 2, "unitPrice": 150.00 },
      { "productCode": "PROD-002", "quantity": 1, "unitPrice": 300.00 }
    ]
  }'
```

**Respuesta esperada (201 Created):**
```json
{
  "id": 1,
  "customerName": "Empresa Demo S.A.",
  "customerTaxId": "B12345678",
  "totalAmount": 600.00,
  "status": "INVOICED",
  "invoiceNumber": "FAC-A-1700000000123",
  "createdAt": "2026-11-26T10:30:00",
  "items": [
    { "id": 1, "productCode": "PROD-001", "quantity": 2, "unitPrice": 150.00, "lineTotal": 300.00 },
    { "id": 2, "productCode": "PROD-002", "quantity": 1, "unitPrice": 300.00, "lineTotal": 300.00 }
  ]
}
```

### 2. Listar todos los pedidos (GET /api/orders)

```bash
curl http://localhost:8080/api/orders
```

### 3. Obtener pedido por ID (GET /api/orders/{id})

```bash
curl http://localhost:8080/api/orders/1
```

### 4. Caso de error: Pedido con importe <= 0

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "Test Error",
    "customerTaxId": "B12345678",
    "items": [{ "productCode": "PROD-001", "quantity": 1, "unitPrice": -50.00 }]
  }'
```

**Respuesta:** `status: "FAILED"` con mensaje del ERP.

### 5. Caso de error: TaxId vacío

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "Test Error",
    "customerTaxId": "",
    "items": [{ "productCode": "PROD-001", "quantity": 1, "unitPrice": 100.00 }]
  }'
```

## 🧪 Probar el endpoint SOAP directamente (erp-billing-adapter)

### WSDL
```bash
curl http://localhost:8081/ws/billing.wsdl
```

### Petición SOAP (GenerateInvoiceRequest)

```bash
curl -X POST http://localhost:8081/ws \
  -H "Content-Type: text/xml; charset=utf-8" \
  -H "SOAPAction: \"\"" \
  -d '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
      xmlns:bil="http://integration.b2b.com/billing">
   <soapenv:Header/>
   <soapenv:Body>
      <bil:GenerateInvoiceRequest>
         <bil:orderId>1001</bil:orderId>
         <bil:customerTaxId>B12345678</bil:customerTaxId>
         <bil:customerName>Empresa Demo S.A.</bil:customerName>
         <bil:totalAmount>600.00</bil:totalAmount>
      </bil:GenerateInvoiceRequest>
   </soapenv:Body>
</soapenv:Envelope>'
```

**Respuesta SOAP esperada (APPROVED):**
```xml
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
   <SOAP-ENV:Body>
      <ns2:GenerateInvoiceResponse xmlns:ns2="http://integration.b2b.com/billing">
         <ns2:invoiceNumber>FAC-A-1700000000123</ns2:invoiceNumber>
         <ns2:status>APPROVED</ns2:status>
         <ns2:message>Factura generada correctamente</ns2:message>
      </ns2:GenerateInvoiceResponse>
   </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### Petición SOAP que falla (importe <= 0)

```bash
curl -X POST http://localhost:8081/ws \
  -H "Content-Type: text/xml; charset=utf-8" \
  -H "SOAPAction: \"\"" \
  -d '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
      xmlns:bil="http://integration.b2b.com/billing">
   <soapenv:Header/>
   <soapenv:Body>
      <bil:GenerateInvoiceRequest>
         <bil:orderId>1002</bil:orderId>
         <bil:customerTaxId>B12345678</bil:customerTaxId>
         <bil:customerName>Test Rechazado</bil:customerName>
         <bil:totalAmount>-100.00</bil:totalAmount>
      </bil:GenerateInvoiceRequest>
   </soapenv:Body>
</soapenv:Envelope>'
```

**Respuesta SOAP (REJECTED):**
```xml
<ns2:GenerateInvoiceResponse>
   <ns2:invoiceNumber></ns2:invoiceNumber>
   <ns2:status>REJECTED</ns2:status>
   <ns2:message>Importe total debe ser mayor a cero</ns2:message>
</ns2:GenerateInvoiceResponse>
```

## ⚙️ Configuración por variables de entorno

### order-service
| Variable | Default | Descripción |
|----------|---------|-------------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://postgres-db:5432/orders_db` | JDBC URL de PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | `admin` | Usuario BD |
| `SPRING_DATASOURCE_PASSWORD` | `admin` | Password BD |
| `BILLING_SOAP_URL` | `http://erp-billing-adapter:8081/ws` | Endpoint SOAP del ERP |
| `SERVER_PORT` | `8080` | Puerto HTTP |

### erp-billing-adapter
| Variable | Default | Descripción |
|----------|---------|-------------|
| `SERVER_PORT` | `8081` | Puerto HTTP |

## 🛠️ Tecnologías

- **Java 17** (LTS)
- **Spring Boot 3.3.x**
- **Maven 3.9+**
- **PostgreSQL 16**
- **Docker / Docker Compose**
- **JAXB 3.x** (Jakarta EE namespace) para binding XML
- **Lombok** para boilerplate
- **Spring Web Services** (SOAP server + client)
- **springdoc-openapi 2.6.0** (Swagger UI / OpenAPI 3)

## 📝 Notas de implementación

- **Contrato compartido**: El archivo `billing.xsd` se duplica en ambos módulos para que cada uno genere sus clases JAXB independientemente (evita acoplamiento de build).
- **Multi-stage Dockerfile**: Etapa `build` con Maven + JDK 17, etapa `runtime` con JRE Alpine (~50MB).
- **Healthcheck PostgreSQL**: `order-service` usa `depends_on: condition: service_healthy` para no arrancar antes de que la BD acepte conexiones.
- **Validación**: Bean Validation (`@Valid`, `@NotNull`, `@Positive`, `@Size`) en DTOs de entrada.
- **Manejo de errores**: `@RestControllerAdvice` con `ResponseEntityExceptionHandler` para respuestas consistentes (404, 400, 500).