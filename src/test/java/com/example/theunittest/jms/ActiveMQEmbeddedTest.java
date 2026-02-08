package com.example.theunittest.jms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.artemis.mode=embedded"
})
class ActiveMQEmbeddedTest {

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private JmsSender jmsSender;

    @Test
    void sendAndReceive() {
        String queue = "test-queue";
        String message = "hello-artemis";

        jmsSender.send(queue, message);

        jmsTemplate.setReceiveTimeout(5000);
        Object received = jmsTemplate.receiveAndConvert(queue);

        assertThat(received).isNotNull();
        assertThat(received.toString()).isEqualTo(message);
    }
}
