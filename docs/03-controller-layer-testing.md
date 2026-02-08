# Controller Layer Testing with MockMvc

## What This Covers

Testing **REST API endpoints** (`UserController`) without starting a real HTTP server. MockMvc simulates HTTP requests and lets you assert on status codes, response bodies, and headers — all in-memory.

## Key Concepts

### MockMvc

`MockMvc` is Spring's test utility that simulates HTTP requests against your controller. It:

- Does **not** start a real web server (no port binding)
- Tests the full request-to-response cycle (URL mapping, serialization, status codes)
- Runs in milliseconds
- Can be used in two modes:
  - **Standalone** (this project): You create MockMvc manually with just the controller + mocked service
  - **With Spring context**: Uses `@WebMvcTest` to load the web layer slice

### Standalone Setup vs `@WebMvcTest`

| Approach | When to Use |
|---|---|
| `MockMvcBuilders.standaloneSetup(controller)` | Simple, fast. No Spring context needed. |
| `@WebMvcTest(UserController.class)` | When you need filters, interceptors, security, or exception handlers from Spring config |

This project uses **standalone setup** for maximum speed.

---

## Project Files Involved

| File | Role |
|------|------|
| `src/main/java/.../controller/UserController.java` | REST controller under test |
| `src/main/java/.../service/UserService.java` | Dependency to be mocked |
| `src/test/java/.../controller/UserControllerTest.java` | Test class |

---

## How It Works

### The Controller (production code)

```java
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public List<User> all() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> get(@PathVariable Long id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<User> create(@RequestBody User user) {
        User saved = service.save(user);
        return ResponseEntity.created(URI.create("/api/users/" + saved.getId())).body(saved);
    }
}
```

### The Test

```java
class UserControllerTest {

    private MockMvc mvc;

    @Mock
    private UserService service;    // Fake service

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        // Build MockMvc with just the controller (no Spring context)
        mvc = MockMvcBuilders.standaloneSetup(new UserController(service)).build();
    }

    @Test
    void getAllReturnsJson() throws Exception {
        // Mock the service
        when(service.findAll()).thenReturn(List.of(new User("Alice", "a@e")));

        // Perform GET /api/users and assert
        mvc.perform(get("/api/users").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())                         // HTTP 200
                .andExpect(jsonPath("$[0].name").value("Alice"));   // JSON body check
    }
}
```

### What happens step by step:

1. `@Mock` creates a fake `UserService`
2. `MockMvcBuilders.standaloneSetup(...)` creates an in-memory web layer with the real controller wired to the mock
3. `mvc.perform(get(...))` simulates an HTTP GET request
4. `.andExpect(...)` asserts on the HTTP response

---

## Common MockMvc Patterns

### Request types

```java
// GET
mvc.perform(get("/api/users"))

// GET with path variable
mvc.perform(get("/api/users/{id}", 1L))

// POST with JSON body
mvc.perform(post("/api/users")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Alice\",\"email\":\"a@e\"}"))
```

### Response assertions

```java
// Status code
.andExpect(status().isOk())            // 200
.andExpect(status().isNotFound())      // 404
.andExpect(status().isCreated())       // 201

// JSON body
.andExpect(jsonPath("$.name").value("Alice"))
.andExpect(jsonPath("$").isArray())
.andExpect(jsonPath("$", hasSize(2)))

// Headers
.andExpect(header().string("Location", "/api/users/1"))
```

### JSONPath cheat sheet

| Expression | Meaning |
|---|---|
| `$` | Root element |
| `$[0]` | First array element |
| `$[0].name` | `name` field of first element |
| `$.length()` | Array size |

---

## How to Add a New Controller Test

1. Add the endpoint to `UserController.java`
2. In the test, mock the service dependency with `when(...).thenReturn(...)`
3. Use `mvc.perform(...)` to simulate the HTTP request
4. Assert status code and response body with `.andExpect(...)`
5. **Run:** `./gradlew test --tests "*.UserControllerTest"`

---

## No Server = No Port Conflicts

MockMvc never opens a network port. You can run these tests in parallel with other tests or on CI without worrying about port 8080 being in use.
