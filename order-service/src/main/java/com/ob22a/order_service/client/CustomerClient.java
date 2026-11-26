package com.ob22a.order_service.client;

import com.ob22a.order_service.dto.CustomerResponse;
import com.ob22a.order_service.exception.CustomerNotFoundException;
import com.ob22a.order_service.exception.CustomerServiceErrorException;
import com.ob22a.order_service.exception.CustomerServiceUnavailableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class CustomerClient {

    private final RestClient restClient;

    public CustomerClient(RestClient customerRestClient) {
        this.restClient = customerRestClient;
    }

    public CustomerResponse getCustomerById(Long customerId) {

        try {

            return restClient
                    .get()
                    .uri("/api/customers/{id}", customerId)
                    .retrieve()
                    .body(CustomerResponse.class);

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404) {
                throw new CustomerNotFoundException(customerId);
            }

            if (ex.getStatusCode().is5xxServerError()) {
                throw new CustomerServiceUnavailableException(
                        "Customer Service returned an error"
                );
            }

            throw new CustomerServiceErrorException(
                    "Customer Service rejected the request"
            );

        } catch (ResourceAccessException ex) {

            throw new CustomerServiceUnavailableException(
                    "Unable to connect to Customer Service"
            );
        }
    }
}