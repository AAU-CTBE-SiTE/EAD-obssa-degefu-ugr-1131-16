package com.ob22a.order_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class CustomerClientConfig {

    @Value("${customer.service.base-url}")
    private String customerServiceBaseUrl;

    @Bean
    public RestClient customerRestClient(RestClient.Builder builder) {

        return builder
                .baseUrl(customerServiceBaseUrl)
                .build();
    }
}