# Kafka Testing with Embedded Kafka Broker

## What This Covers

Testing **Kafka producer/consumer** code without a real Kafka cluster. Spring Kafka Test provides `@EmbeddedKafka` which starts a full Kafka broker (and ZooKeeper) inside the test JVM.

## Key Concepts

### `@EmbeddedKafka`

This annotation starts an embedded Kafka broker before tests run. You configure:

- `partitions` — number of partitions per topic
- `topics` — topics to pre-create

### `@SpringBootTest`

Required because Kafka integration needs the full Spring application context (auto-configuration for `KafkaTemplate`, connection factories, etc.).

---

## Project Files Involved

| File | Role |
|------|------|
| `src/main/java/.../kafka/KafkaSender.java` | Kafka producer component |
| `src/test/java/.../kafka/KafkaEmbeddedTest.java` | Embedded Kafka test |

### The Producer (production code)

```java
@Component
public class KafkaSender {
    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaSender(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void send(String topic, String message) {
        kafkaTemplate.send(topic, message);
    }
}
```

---

## How the Test Works

```java
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = { "test-topic" })
class KafkaEmbeddedTest {

    @Autowired
    EmbeddedKafkaBroker embeddedKafkaBroker;

    @Test
    void sendAndReceive() {
        // 1. Create a consumer connected to the embedded broker
        Map<String, Object> consumerProps =
                KafkaTestUtils.consumerProps("testGroup", "true", embeddedKafkaBroker);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        ConsumerFactory<String, String> cf = new DefaultKafkaConsumerFactory<>(
                consumerProps, new StringDeserializer(), new StringDeserializer());
        Consumer<String, String> consumer = cf.createConsumer();
        embeddedKafkaBroker.consumeFromAnEmbeddedTopic(consumer, "test-topic");

        // 2. Create a producer connected to the embedded broker
        Map<String, Object> producerProps = KafkaTestUtils.producerProps(embeddedKafkaBroker);
        ProducerFactory<String, String> pf = new DefaultKafkaProducerFactory<>(producerProps);
        KafkaTemplate<String, String> producer = new KafkaTemplate<>(pf);

        // 3. Send a message
        producer.setDefaultTopic("test-topic");
        producer.sendDefault("hello-kafka");
        producer.flush();

        // 4. Receive and verify
        ConsumerRecords<String, String> records =
                KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(5));
        assertThat(records.count()).isGreaterThanOrEqualTo(1);
        assertThat(records.iterator().next().value()).isEqualTo("hello-kafka");
    }
}
```

### What happens step by step:

1. `@EmbeddedKafka` starts ZooKeeper + Kafka broker on random ports inside the JVM
2. The test creates a consumer subscribed to `test-topic`
3. A producer sends `"hello-kafka"` to `test-topic`
4. `KafkaTestUtils.getRecords(...)` polls for messages with a 5-second timeout
5. The test asserts the message arrived correctly

---

## Key Helper Classes

| Class | Purpose |
|---|---|
| `EmbeddedKafkaBroker` | The embedded Kafka broker instance |
| `KafkaTestUtils.producerProps(broker)` | Generate producer config pointing to the embedded broker |
| `KafkaTestUtils.consumerProps(group, autoCommit, broker)` | Generate consumer config |
| `KafkaTestUtils.getRecords(consumer, timeout)` | Poll for records with timeout |

---

## How to Add a New Kafka Test

1. Define the topic in `@EmbeddedKafka(topics = {"your-topic"})`
2. Create producer and consumer using `KafkaTestUtils` helpers
3. Send a message, then receive and assert
4. **Run:** `./gradlew test --tests "*.KafkaEmbeddedTest"`

---

## Gotchas

- `AUTO_OFFSET_RESET_CONFIG = "earliest"` is essential — without it, the consumer starts reading from the latest offset and misses messages sent before it subscribed
- The embedded broker uses random ports, so it won't conflict with a real Kafka instance
- Tests using `@SpringBootTest` + `@EmbeddedKafka` are slower (~5-10 seconds) because they start the full Spring context plus the Kafka broker
- The `@TestConfiguration` inner class provides a `KafkaTemplate` bean wired to the embedded broker, overriding the default one
