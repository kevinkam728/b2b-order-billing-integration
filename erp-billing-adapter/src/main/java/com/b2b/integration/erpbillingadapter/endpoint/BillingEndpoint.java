package com.b2b.integration.erpbillingadapter.endpoint;

import com.b2b.integration.erpbillingadapter.generated.GenerateInvoiceRequest;
import com.b2b.integration.erpbillingadapter.generated.GenerateInvoiceResponse;
import com.b2b.integration.erpbillingadapter.generated.InvoiceStatus;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

import java.time.Instant;
import java.util.Random;

@Endpoint
public class BillingEndpoint {

    private static final String NAMESPACE_URI = "http://integration.b2b.com/billing";
    private static final String INVOICE_PREFIX = "FAC-A-";
    private static final Random RANDOM = new Random();

    /**
     * Handles the GenerateInvoice SOAP request.
     *
     * @param request the incoming SOAP request containing order details
     * @return the SOAP response with invoice number, status, and message
     */
    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "GenerateInvoiceRequest")
    @ResponsePayload
    public GenerateInvoiceResponse generateInvoice(@RequestPayload GenerateInvoiceRequest request) {
        GenerateInvoiceResponse response = new GenerateInvoiceResponse();

        // Validation: totalAmount must be > 0
        if (request.getTotalAmount() == null || request.getTotalAmount().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            response.setStatus(InvoiceStatus.REJECTED);
            response.setMessage("Importe total debe ser mayor a cero");
            response.setInvoiceNumber("");
            return response;
        }

        // Validation: customerTaxId must not be empty
        if (request.getCustomerTaxId() == null || request.getCustomerTaxId().trim().isEmpty()) {
            response.setStatus(InvoiceStatus.REJECTED);
            response.setMessage("Identificación fiscal del cliente es obligatoria");
            response.setInvoiceNumber("");
            return response;
        }

        // Validation: customerName must not be empty
        if (request.getCustomerName() == null || request.getCustomerName().trim().isEmpty()) {
            response.setStatus(InvoiceStatus.REJECTED);
            response.setMessage("Nombre del cliente es obligatorio");
            response.setInvoiceNumber("");
            return response;
        }

        // Generate unique invoice number: FAC-A- + timestamp + random suffix
        String timestamp = String.valueOf(Instant.now().toEpochMilli());
        int randomSuffix = RANDOM.nextInt(1000);
        String invoiceNumber = INVOICE_PREFIX + timestamp + String.format("%03d", randomSuffix);

        response.setInvoiceNumber(invoiceNumber);
        response.setStatus(InvoiceStatus.APPROVED);
        response.setMessage("Factura generada correctamente");

        return response;
    }

}