# Service Layer Testing with Mockito

## What This Covers

Testing the **business logic layer** (`UserService`) in complete isolation. The real database repository is replaced with a **mock** — a fake object that returns predetermined values. This means the test runs instantly with no database, no Spring context, and no external dependencies.

## Key Concepts

### Why Mock?

The service layer depends on the repository. If you use the real repository, you're testing two things at once and need a database. By mocking the repository, you:

- Test **only** the service logic
- Run tests in **milliseconds** (no Spring startup, no DB)
- Control exactly what the repository returns
- Simulate edge cases (empty results, exceptions) easily

### Mockito Annotations

| Annotation | Purpose |
|---|---|
| `@Mock` | Creates a fake (mock) version of a dependency |
| `@InjectMocks` | Creates the real object and injects the mocks into it |
| `MockitoAnnotations.openMocks(this)` | Activates the annotations (called in `@BeforeEach`) |

---

## Project Files Involved

| File | Role |
|------|------|
| `src/main/java/.../service/UserService.java` | Service under test |
| `src/main/java/.../repository/UserRepository.java` | Dependency to be mocked |
| `src/test/java/.../service/UserServiceTest.java` | Test class |

---

## How It Works

### The Service (production code)

```java
@Service
public class UserService {
    private final UserRepository repo;

    public UserService(UserRepository repo) {
        this.repo = repo;
    }

    public List<User> findAll() { return repo.findAll(); }
    public Optional<User> findById(Long id) { return repo.findById(id); }
    public User save(User user) { return repo.save(user); }
}
```

### The Test

```java
class UserServiceTest {

    @Mock
    private UserRepository repo;       // Fake repository

    @InjectMocks
    private UserService service;       // Real service, with mock injected

    @BeforeEach
    void init() {
        MockitoAnnotations.openMocks(this);   // Wire up mocks
    }

    @Test
    void findAllReturnsList() {
        // ARRANGE: Tell the mock what to return
        when(repo.findAll()).thenReturn(List.of(new User("A", "a@e")));

        // ACT: Call the service
        List<User> result = service.findAll();

        // ASSERT: Verify the result
        assertThat(result).hasSize(1);
    }

    @Test
    void findByIdDelegates() {
        User u = new User("X", "x@e");
        u.setId(5L);
        when(repo.findById(5L)).thenReturn(Optional.of(u));

        assertThat(service.findById(5L)).isPresent();
    }
}
```

### What happens step by step:

1. `@Mock` creates a fake `UserRepository` that returns `null`/empty by default
2. `@InjectMocks` creates a real `UserService(fakeRepo)`
3. `when(...).thenReturn(...)` programs the mock to return specific data
4. You call the service method and assert the result

---

## Common Mockito Patterns

### Stubbing (controlling return values)

```java
// Return a specific value
when(repo.findById(1L)).thenReturn(Optional.of(user));

// Return empty
when(repo.findById(99L)).thenReturn(Optional.empty());

// Throw an exception
when(repo.findById(-1L)).thenThrow(new RuntimeException("DB error"));
```

### Verification (checking methods were called)

```java
// Verify the repository was called exactly once
verify(repo, times(1)).save(any(User.class));

// Verify a method was never called
verify(repo, never()).deleteById(anyLong());
```

### Argument Matchers

```java
when(repo.findById(anyLong())).thenReturn(Optional.of(user));
when(repo.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
```

---

## How to Add a New Service Test

1. Add the method to `UserService.java`
2. In the test class, use `when(...)` to set up the mock behavior
3. Call the service method
4. Use `assertThat(...)` to verify the result
5. Optionally use `verify(...)` to ensure the right dependency methods were called
6. **Run:** `./gradlew test --tests "*.UserServiceTest"`

---

## No Spring Context = Fast Tests

Notice there is **no** `@SpringBootTest` or `@DataJpaTest` on `UserServiceTest`. This is a plain JUnit 5 + Mockito test. It starts instantly because no Spring application context is created.

This is the recommended pattern for service layer tests — mock the dependencies, test the logic.
