package com.b2b.integration.erpbillingadapter.config;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.config.annotation.WsConfigurerAdapter;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@EnableWs
@Configuration
public class WebServiceConfig extends WsConfigurerAdapter {

    /**
     * Register the MessageDispatcherServlet to handle SOAP requests at /ws/*
     * This is required for Spring-WS to process incoming SOAP messages.
     * setApplicationContext is required for the servlet to find the WSDL definition beans.
     * transformWsdlLocations=true ensures WSDL location URLs are correctly transformed.
     */
    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext applicationContext) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(applicationContext);
        servlet.setTransformWsdlLocations(true);
        ServletRegistrationBean<MessageDispatcherServlet> registrationBean =
                new ServletRegistrationBean<>(servlet, "/ws/*");
        registrationBean.setName("messageDispatcherServlet");
        return registrationBean;
    }

    /**
     * Expose the XSD schema as a Spring bean for WSDL generation.
     */
    @Bean
    public XsdSchema billingSchema() {
        return new SimpleXsdSchema(new ClassPathResource("xsd/billing.xsd"));
    }

    /**
     * Define the WSDL definition that will be accessible at /ws/billing.wsdl
     * The WSDL is generated dynamically from the XSD schema.
     * Bean name "billing" determines the WSDL URL: /ws/billing.wsdl
     */
    @Bean(name = "billing")
    public DefaultWsdl11Definition defaultWsdl11Definition(XsdSchema billingSchema) {
        DefaultWsdl11Definition wsdl11Definition = new DefaultWsdl11Definition();
        wsdl11Definition.setPortTypeName("BillingPort");
        wsdl11Definition.setLocationUri("/ws");
        wsdl11Definition.setTargetNamespace("http://integration.b2b.com/billing");
        wsdl11Definition.setSchema(billingSchema);
        return wsdl11Definition;
    }

}