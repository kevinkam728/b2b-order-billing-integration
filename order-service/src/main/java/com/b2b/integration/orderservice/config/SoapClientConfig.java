package com.b2b.integration.orderservice.config;

import com.b2b.integration.orderservice.generated.GenerateInvoiceRequest;
import com.b2b.integration.orderservice.generated.GenerateInvoiceResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;

@Configuration
public class SoapClientConfig {

    @Value("${billing.soap.url}")
    private String billingSoapUrl;

    /**
     * JAXB2 Marshaller for SOAP request/response marshalling.
     * Points to the package where JAXB generated classes are located.
     */
    @Bean
    public Jaxb2Marshaller marshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("com.b2b.integration.orderservice.generated");
        return marshaller;
    }

    /**
     * WebServiceTemplate for sending SOAP requests.
     * Configured with the marshaller and default URI.
     */
    @Bean
    public WebServiceTemplate webServiceTemplate(Jaxb2Marshaller marshaller) {
        WebServiceTemplate webServiceTemplate = new WebServiceTemplate();
        webServiceTemplate.setMarshaller(marshaller);
        webServiceTemplate.setUnmarshaller(marshaller);
        webServiceTemplate.setDefaultUri(billingSoapUrl);
        return webServiceTemplate;
    }

    /**
     * Helper method to create a GenerateInvoiceRequest from order data.
     * This could also be a separate service component.
     */
    @Bean
    public SoapRequestBuilder soapRequestBuilder() {
        return new SoapRequestBuilder();
    }

    /**
     * Utility class to build SOAP requests.
     */
    public static class SoapRequestBuilder {
        public GenerateInvoiceRequest buildRequest(Long orderId, String customerTaxId, String customerName, java.math.BigDecimal totalAmount) {
            GenerateInvoiceRequest request = new GenerateInvoiceRequest();
            request.setOrderId(orderId);
            request.setCustomerTaxId(customerTaxId);
            request.setCustomerName(customerName);
            request.setTotalAmount(totalAmount);
            return request;
        }
    }

}