package com.example.theunittest.external;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ExternalClient {
    private final RestTemplate restTemplate;

    public ExternalClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String getGreeting(String baseUrl) {
        return restTemplate.getForObject(baseUrl + "/greet", String.class);
    }
}
