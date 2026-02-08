# External API Mocking with WireMock and MockWebServer

## What This Covers

Testing code that calls **external HTTP APIs** without hitting real servers. This project demonstrates two tools:

- **WireMock** — Full-featured HTTP mock server with rich stubbing, multiple scenarios
- **MockWebServer** (OkHttp) — Lightweight queue-based mock server

Both run a local HTTP server on a random port during tests. Your code talks to `localhost:<port>` instead of the real API.

---

## Why Mock External APIs?

- The real API might be **slow**, **unreliable**, or **rate-limited**
- You need to test **error scenarios** (404, 500, timeouts) that are hard to trigger on real APIs
- Tests should be **deterministic** — same input, same output, every time
- You don't want tests to **depend on network access**

---

## Project Files Involved

| File | Role |
|------|------|
| `src/main/java/.../external/ExternalClient.java` | HTTP client under test |
| `src/test/java/.../external/ExternalClientWireMockTest.java` | WireMock tests (4 scenarios) |
| `src/test/java/.../external/ExternalClientMockWebServerTest.java` | MockWebServer test (1 scenario) |

### The Client Under Test

```java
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
```

---

## Approach 1: WireMock (Recommended for Multiple Scenarios)

### Setup

Uses JUnit 5 `@RegisterExtension` with a dynamic port:

```java
@RegisterExtension
static WireMockExtension wireMock = WireMockExtension.newInstance()
        .options(wireMockConfig().dynamicPort())
        .build();
```

WireMock starts a real HTTP server before tests and shuts it down after. `wireMock.baseUrl()` gives you `http://localhost:<random-port>`.

### Scenario 1: Happy Path (200 OK)

```java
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
```

### Scenario 2: Not Found (404)

`RestTemplate` throws `HttpClientErrorException` for 4xx responses:

```java
@Test
void notFound_throws404() {
    wireMock.stubFor(get(urlEqualTo("/greet"))
            .willReturn(aResponse().withStatus(404).withBody("not found")));

    ExternalClient client = new ExternalClient(new RestTemplate());
    assertThatThrownBy(() -> client.getGreeting(wireMock.baseUrl()))
            .isInstanceOf(HttpClientErrorException.class);
}
```

### Scenario 3: Server Error (500)

`RestTemplate` throws `HttpServerErrorException` for 5xx responses:

```java
@Test
void serverError_throws500() {
    wireMock.stubFor(get(urlEqualTo("/greet"))
            .willReturn(aResponse().withStatus(500).withBody("server error")));

    ExternalClient client = new ExternalClient(new RestTemplate());
    assertThatThrownBy(() -> client.getGreeting(wireMock.baseUrl()))
            .isInstanceOf(HttpServerErrorException.class);
}
```

### Scenario 4: Timeout

WireMock can simulate slow responses with `withFixedDelay()`. Configure the `RestTemplate` with a short timeout:

```java
@Test
void timeout_throwsResourceAccessException() {
    wireMock.stubFor(get(urlEqualTo("/greet"))
            .willReturn(aResponse()
                    .withStatus(200)
                    .withBody("delayed")
                    .withFixedDelay(3000)));  // Server takes 3 seconds

    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setReadTimeout(1000);      // Client gives up after 1 second
    factory.setConnectTimeout(1000);
    ExternalClient client = new ExternalClient(new RestTemplate(factory));

    assertThatThrownBy(() -> client.getGreeting(wireMock.baseUrl()))
            .isInstanceOf(ResourceAccessException.class);
}
```

---

## Approach 2: MockWebServer (OkHttp)

Simpler queue-based model — you enqueue responses and they are returned in order.

### Setup

```java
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
```

### Test

```java
@Test
void returnsGreeting() throws Exception {
    server.enqueue(new MockResponse().setResponseCode(200).setBody("hello-mockwebserver"));

    ExternalClient client = new ExternalClient(new RestTemplate());
    String base = server.url("").toString();
    String result = client.getGreeting(base.substring(0, base.length() - 1));
    assertThat(result).isEqualTo("hello-mockwebserver");
}
```

---

## WireMock vs MockWebServer

| Feature | WireMock | MockWebServer |
|---|---|---|
| **Stubbing model** | URL-matching rules (`stubFor`) | Queue-based (`enqueue`) |
| **Multiple endpoints** | Each URL can have its own stub | Responses are returned in order regardless of URL |
| **Verification** | Can verify requests were made | Can inspect recorded requests |
| **Scenarios** | Stateful stubs (change behavior over time) | Not built-in |
| **Complexity** | More features, slightly heavier | Minimal, lightweight |
| **Best for** | Multiple scenarios per endpoint, complex APIs | Simple happy-path tests |

---

## How to Add a New External API Test

1. Add the API call method to your client class
2. Choose WireMock (for multiple scenarios) or MockWebServer (for simple tests)
3. Stub the expected HTTP response
4. Call your client method
5. Assert the result (or the exception for error cases)
6. **Run:** `./gradlew test --tests "*.ExternalClient*"`

---

## Dependency Note

This project uses `wiremock-jre8-standalone` (not `wiremock-jre8`) because Spring Boot 3.x uses Jakarta EE (not javax), and the non-standalone version has classpath conflicts with `javax.servlet`.
