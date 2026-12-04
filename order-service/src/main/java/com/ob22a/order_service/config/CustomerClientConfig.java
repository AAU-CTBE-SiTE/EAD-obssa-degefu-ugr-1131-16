package com.ob22a.order_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * RestClient is still used for Customer Service calls (Lab 09 style),
 * but the base URL is now a logical Eureka service id such as
 * http://customer-service. @LoadBalanced RestClient.Builder asks
 * Spring Cloud LoadBalancer to resolve that id to a live instance.
 */
@Configuration
public class CustomerClientConfig {

    @Value("${customer.service.base-url}")
    private String customerServiceBaseUrl;

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient customerRestClient(@LoadBalanced RestClient.Builder loadBalancedRestClientBuilder) {
        return loadBalancedRestClientBuilder
                .baseUrl(customerServiceBaseUrl)
                .build();
    }
}
