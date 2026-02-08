# Unit Testing Guide — TheUnitTest Project

## Overview

This project demonstrates **6 types of unit/integration testing** in a Spring Boot 3.1.4 / Java 17 / Gradle application. Each testing type has its own detailed guide.

## Quick Reference

| # | Testing Type | What It Tests | Key Tool | Spring Context? | Guide |
|---|---|---|---|---|---|
| 1 | [JPA Repository](01-jpa-repository-testing.md) | Database queries, stored procedures | H2 + `@DataJpaTest` | Partial (JPA slice) | `01-jpa-repository-testing.md` |
| 2 | [Service Layer](02-service-layer-testing.md) | Business logic | Mockito | None | `02-service-layer-testing.md` |
| 3 | [Controller Layer](03-controller-layer-testing.md) | REST endpoints | MockMvc + Mockito | None | `03-controller-layer-testing.md` |
| 4 | [External APIs](04-external-api-mocking.md) | HTTP client calls | WireMock / MockWebServer | None | `04-external-api-mocking.md` |
| 5 | [Kafka](05-kafka-embedded-testing.md) | Message producer/consumer | Embedded Kafka | Full | `05-kafka-embedded-testing.md` |
| 6 | [JMS/Artemis](06-jms-artemis-embedded-testing.md) | JMS queue send/receive | Embedded Artemis | Full | `06-jms-artemis-embedded-testing.md` |

---

## Architecture

```
┌──────────────────────────────────────────────────────────┐
│                    REST Client                           │
│                        │                                 │
│                        ▼                                 │
│   ┌─────────────────────────────┐                        │
│   │   UserController (REST)     │ ◄── MockMvc tests      │
│   └──────────┬──────────────────┘                        │
│              │                                           │
│              ▼                                           │
│   ┌─────────────────────────────┐                        │
│   │   UserService (Logic)       │ ◄── Mockito tests      │
│   └──────────┬──────────────────┘                        │
│              │                                           │
│              ▼                                           │
│   ┌─────────────────────────────┐                        │
│   │   UserRepository (JPA)      │ ◄── @DataJpaTest + H2  │
│   └──────────┬──────────────────┘                        │
│              │                                           │
│              ▼                                           │
│        H2 Database                                       │
│                                                          │
│   ┌─────────────────────────────┐                        │
│   │   ExternalClient (HTTP)     │ ◄── WireMock tests     │
│   └─────────────────────────────┘                        │
│                                                          │
│   ┌─────────────────────────────┐                        │
│   │   KafkaSender (Messaging)   │ ◄── Embedded Kafka     │
│   └─────────────────────────────┘                        │
│                                                          │
│   ┌─────────────────────────────┐                        │
│   │   JmsSender (Messaging)     │ ◄── Embedded Artemis   │
│   └─────────────────────────────┘                        │
└──────────────────────────────────────────────────────────┘
```

---

## Project Structure

```
src/
├── main/java/com/example/theunittest/
│   ├── TheUnitTestApplication.java        # Spring Boot entry point + RestTemplate bean
│   ├── model/
│   │   └── User.java                      # JPA Entity
│   ├── repository/
│   │   └── UserRepository.java            # JPA Repository with custom queries
│   ├── service/
│   │   └── UserService.java               # Business logic
│   ├── controller/
│   │   └── UserController.java            # REST API endpoints
│   ├── external/
│   │   └── ExternalClient.java            # HTTP client (RestTemplate)
│   ├── kafka/
│   │   └── KafkaSender.java               # Kafka producer
│   ├── jms/
│   │   └── JmsSender.java                 # JMS producer
│   └── util/
│       └── UserStoredProcedures.java       # H2 stored procedure implementations
├── main/resources/
│   ├── application.properties              # Main config
│   ├── schema.sql                          # DDL + stored procedure aliases
│   └── data.sql                            # Seed data
└── test/java/com/example/theunittest/
    ├── repository/
    │   └── UserRepositoryTest.java         # 14 tests (H2, queries, stored procs)
    ├── service/
    │   └── UserServiceTest.java            # 2 tests (Mockito)
    ├── controller/
    │   └── UserControllerTest.java         # 1 test (MockMvc)
    ├── external/
    │   ├── ExternalClientWireMockTest.java # 4 tests (200, 404, 500, timeout)
    │   └── ExternalClientMockWebServerTest.java  # 1 test (happy path)
    ├── kafka/
    │   └── KafkaEmbeddedTest.java          # 1 test (send/receive)
    └── jms/
        └── ActiveMQEmbeddedTest.java       # 1 test (send/receive)
```

---

## How to Run Tests

```bash
# Run ALL tests
./gradlew test

# Run a specific test class
./gradlew test --tests "*.UserRepositoryTest"
./gradlew test --tests "*.UserServiceTest"
./gradlew test --tests "*.UserControllerTest"
./gradlew test --tests "*.ExternalClientWireMockTest"
./gradlew test --tests "*.KafkaEmbeddedTest"
./gradlew test --tests "*.ActiveMQEmbeddedTest"

# Run with verbose output
./gradlew test --info

# Clean and run
./gradlew clean test
```

---

## Testing Pyramid Applied

```
         /\
        /  \      Integration Tests (slow, full context)
       / K  \     - KafkaEmbeddedTest
      / JMS  \    - ActiveMQEmbeddedTest
     /--------\
    /          \   Slice Tests (medium, partial context)
   / Repository \  - UserRepositoryTest (@DataJpaTest)
  /--------------\
 /                \ Unit Tests (fast, no context)
/ Service, Ctrl,   \ - UserServiceTest (Mockito)
/ WireMock, MockWS  \ - UserControllerTest (MockMvc)
/____________________\ - ExternalClientWireMockTest, MockWebServerTest
```

**Bottom of pyramid (unit tests):** Fast, isolated, no Spring context. Most of your tests should be here.

**Middle (slice tests):** Partial Spring context (`@DataJpaTest`). Use for testing framework integrations (JPA, web layer).

**Top (integration tests):** Full Spring context (`@SpringBootTest`). Use sparingly for message brokers, full end-to-end flows.

---

## Gradle Dependencies for Testing

```groovy
dependencies {
    // Production
    implementation 'org.springframework.boot:spring-boot-starter-web'
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    runtimeOnly    'com.h2database:h2'
    implementation 'org.springframework.kafka:spring-kafka'
    implementation 'org.springframework.boot:spring-boot-starter-artemis'

    // Testing
    testImplementation 'org.springframework.boot:spring-boot-starter-test'  // JUnit 5, Mockito, AssertJ
    testImplementation 'com.github.tomakehurst:wiremock-jre8-standalone:2.35.0'
    testImplementation 'com.squareup.okhttp3:mockwebserver:4.9.3'
    testImplementation 'org.springframework.kafka:spring-kafka-test'
    testImplementation 'org.apache.activemq:artemis-jakarta-server'
}
```

### What Each Test Dependency Provides

| Dependency | Provides |
|---|---|
| `spring-boot-starter-test` | JUnit 5, Mockito, AssertJ, MockMvc, `@DataJpaTest`, `@SpringBootTest` |
| `wiremock-jre8-standalone` | WireMock HTTP mock server (standalone avoids Jakarta conflicts) |
| `mockwebserver` | OkHttp lightweight HTTP mock server |
| `spring-kafka-test` | `@EmbeddedKafka`, `KafkaTestUtils` |
| `artemis-jakarta-server` | Embedded Artemis JMS broker runtime |

---

## Key Lessons

1. **Use `@DataJpaTest` for repository tests** — loads only JPA beans, auto-configures H2
2. **Use plain Mockito for service tests** — no Spring context needed, fastest tests
3. **Use MockMvc standalone for controller tests** — no server, no port, fast
4. **Use `wiremock-jre8-standalone`** (not `wiremock-jre8`) with Spring Boot 3.x
5. **Use `spring-boot-starter-artemis`** (not `activemq`) with Spring Boot 3.x (Jakarta EE)
6. **H2 stored procedures** use `CREATE ALIAS ... FOR` with external Java classes (not inline `$$` syntax)
7. **Always test both positive and negative cases** — found and not-found, success and error
