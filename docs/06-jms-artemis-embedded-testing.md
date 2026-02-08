# JMS Testing with Embedded Artemis Broker

## What This Covers

Testing **JMS (Java Message Service) producer/consumer** code without a real message broker. Apache ActiveMQ Artemis provides an embedded in-memory broker that starts and stops within the test JVM.

## Key Concepts

### Why Artemis (not ActiveMQ Classic)?

Spring Boot 3.x uses the **Jakarta EE** namespace (`jakarta.jms`). ActiveMQ Classic uses the old `javax.jms` namespace, making it incompatible. Artemis supports Jakarta natively.

| | ActiveMQ Classic | Artemis |
|---|---|---|
| JMS namespace | `javax.jms` | `jakarta.jms` |
| Spring Boot 3.x compatible | No | Yes |
| Embedded broker | `vm://` transport | `spring.artemis.mode=embedded` |
| Spring starter | `spring-boot-starter-activemq` | `spring-boot-starter-artemis` |

### Embedded Mode

Setting `spring.artemis.mode=embedded` tells Spring Boot to start an Artemis broker inside the JVM. No external server needed. The broker stores messages purely in memory.

---

## Project Files Involved

| File | Role |
|------|------|
| `src/main/java/.../jms/JmsSender.java` | JMS producer component |
| `src/test/java/.../jms/ActiveMQEmbeddedTest.java` | Embedded Artemis test |

### The Producer (production code)

```java
@Component
public class JmsSender {
    private final JmsTemplate jmsTemplate;

    public JmsSender(JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    public void send(String destination, String message) {
        jmsTemplate.convertAndSend(destination, message);
    }
}
```

This mirrors the Kafka pattern — a simple wrapper around Spring's `JmsTemplate`.

---

## How the Test Works

```java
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

        // 1. Send a message to the queue
        jmsSender.send(queue, message);

        // 2. Receive from the queue (blocks up to 5 seconds)
        jmsTemplate.setReceiveTimeout(5000);
        Object received = jmsTemplate.receiveAndConvert(queue);

        // 3. Assert
        assertThat(received).isNotNull();
        assertThat(received.toString()).isEqualTo(message);
    }
}
```

### What happens step by step:

1. `@SpringBootTest` loads the full Spring context
2. `spring.artemis.mode=embedded` starts an in-memory Artemis broker
3. Spring auto-configures `JmsTemplate` and `ConnectionFactory` pointing to the embedded broker
4. `jmsSender.send(...)` puts a message on `test-queue`
5. `jmsTemplate.receiveAndConvert(...)` reads it back
6. The test asserts the message content matches

---

## Kafka vs JMS/Artemis Comparison

| Aspect | Kafka | JMS (Artemis) |
|---|---|---|
| **Model** | Distributed log (pub/sub) | Message queue (point-to-point / pub-sub) |
| **Consumer** | Pull-based, consumer groups | Push or pull (`receive()`) |
| **Message retention** | Retained after consumption | Removed after consumption (queues) |
| **Spring template** | `KafkaTemplate` | `JmsTemplate` |
| **Test annotation** | `@EmbeddedKafka` | `spring.artemis.mode=embedded` |
| **Test dependency** | `spring-kafka-test` | `artemis-jakarta-server` |

---

## How to Add a New JMS Test

1. Write your producer/consumer code using `JmsTemplate`
2. Create a test class with `@SpringBootTest` and `@TestPropertySource(properties = "spring.artemis.mode=embedded")`
3. `@Autowire` the `JmsTemplate` and your component
4. Send a message, receive it, assert
5. **Run:** `./gradlew test --tests "*.ActiveMQEmbeddedTest"`

---

## Gradle Dependencies Required

```groovy
implementation 'org.springframework.boot:spring-boot-starter-artemis'
testImplementation 'org.apache.activemq:artemis-jakarta-server'
```

The `artemis-jakarta-server` provides the embedded broker runtime. Without it, `spring.artemis.mode=embedded` will fail with `ClassNotFoundException: InVMConnectorFactory`.
