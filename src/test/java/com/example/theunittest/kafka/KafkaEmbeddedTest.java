package com.example.theunittest.kafka;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = { "test-topic" })
class KafkaEmbeddedTest {

    @TestConfiguration
    static class TestKafkaConfig {
        @Bean
        public KafkaTemplate<String, String> kafkaTemplate(EmbeddedKafkaBroker embeddedKafkaBroker) {
            Map<String, Object> producerProps = KafkaTestUtils.producerProps(embeddedKafkaBroker);
            org.springframework.kafka.core.ProducerFactory<String, String> pf = new org.springframework.kafka.core.DefaultKafkaProducerFactory<>(
                    producerProps);
            return new KafkaTemplate<>(pf);
        }
    }

    @Autowired
    EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    KafkaTemplate<String, String> kafkaTemplate;

    @Test
    void sendAndReceive() {
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps("testGroup", "true", embeddedKafkaBroker);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        ConsumerFactory<String, String> cf = new DefaultKafkaConsumerFactory<>(consumerProps, new StringDeserializer(),
                new StringDeserializer());
        Consumer<String, String> consumer = cf.createConsumer();
        embeddedKafkaBroker.consumeFromAnEmbeddedTopic(consumer, "test-topic");

        // create producer (KafkaTemplate) manually using embedded broker
        Map<String, Object> producerProps = KafkaTestUtils.producerProps(embeddedKafkaBroker);
        org.springframework.kafka.core.ProducerFactory<String, String> pf = new org.springframework.kafka.core.DefaultKafkaProducerFactory<>(
                producerProps);
        KafkaTemplate<String, String> producer = new KafkaTemplate<>(pf);
        producer.setDefaultTopic("test-topic");

        producer.sendDefault("hello-kafka");
        producer.flush();

        ConsumerRecords<String, String> records = KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(5));
        assertThat(records.count()).isGreaterThanOrEqualTo(1);
        assertThat(records.iterator().next().value()).isEqualTo("hello-kafka");
    }
}
