package com.example.theunittest.external;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalClientMockWebServerTest {

    private MockWebServer server;

    @BeforeEach
    void start() throws Exception {
        server = new MockWebServer();
        server.start();
    }

    @AfterEach
    void stop() throws Exception {
        server.shutdown();
    }

    @Test
    void returnsGreeting() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody("hello-mockwebserver"));

        ExternalClient client = new ExternalClient(new RestTemplate());
        String base = server.url("").toString();
        String result = client.getGreeting(base.substring(0, base.length() - 1));
        assertThat(result).isEqualTo("hello-mockwebserver");
    }
}
