# My Goal: Setup Java 17 based Gradle Project with Spring Boot and JUnit 5

## Objective

Set up a Java 17 based Gradle project using Spring Boot and JUnit 5. Demonstrate best practices for unit testing with dependency isolation and mocking frameworks.

## Learning Outcomes

### Project Setup

- Configure a modern Java 17 Gradle project
- Integrate Spring Boot as the application framework
- Configure JUnit 5 as the testing framework

### Data Layer Testing

- Mock database interactions
- Use H2 in-memory database for repository layer unit tests
- Test DDL/DML operations with JPA Repository and Spring Data JPA
- Create sample database setup scripts
- Test stored procedure calls via JPA Repository
- Implement custom queries with JPA Repository

### Service & Controller Layer Testing

- Mock service layer using JUnit 5 and Mockito
- Mock controller layer using JUnit 5 and Mockito
- Test REST APIs using MockMvc framework

### External Integration Testing

- Mock external API calls using WireMock or MockWebServer
- Test multiple response scenarios from external APIs
- Mock Kafka brokers using embedded Kafka for producer/consumer testing
- Mock message brokers (RabbitMQ, ActiveMQ) using embedded brokers for producer/consumer testing
