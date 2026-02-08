package com.example.theunittest.external;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExternalClientWireMockTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Test
    void happyPath_returns200() {
        wireMock.stubFor(get(urlEqualTo("/greet"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("hello-wiremock")));

        ExternalClient client = new ExternalClient(new RestTemplate());
        String result = client.getGreeting(wireMock.baseUrl());
        assertThat(result).isEqualTo("hello-wiremock");
    }

    @Test
    void notFound_throws404() {
        wireMock.stubFor(get(urlEqualTo("/greet"))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withBody("not found")));

        ExternalClient client = new ExternalClient(new RestTemplate());
        assertThatThrownBy(() -> client.getGreeting(wireMock.baseUrl()))
                .isInstanceOf(HttpClientErrorException.class);
    }

    @Test
    void serverError_throws500() {
        wireMock.stubFor(get(urlEqualTo("/greet"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("server error")));

        ExternalClient client = new ExternalClient(new RestTemplate());
        assertThatThrownBy(() -> client.getGreeting(wireMock.baseUrl()))
                .isInstanceOf(HttpServerErrorException.class);
    }

    @Test
    void timeout_throwsResourceAccessException() {
        wireMock.stubFor(get(urlEqualTo("/greet"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("delayed")
                        .withFixedDelay(3000)));

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setReadTimeout(1000);
        factory.setConnectTimeout(1000);
        ExternalClient client = new ExternalClient(new RestTemplate(factory));

        assertThatThrownBy(() -> client.getGreeting(wireMock.baseUrl()))
                .isInstanceOf(ResourceAccessException.class);
    }
}
