# JPA Repository Testing with H2 In-Memory Database

## What This Covers

Testing the **data access layer** (Spring Data JPA repositories) using an embedded H2 database. This includes derived queries, JPQL queries, native SQL queries, and stored procedure calls — all running against a real database without needing an external server.

## Key Concepts

### `@DataJpaTest`

This is the core annotation for repository testing. It:

- Loads **only** JPA-related beans (not the full Spring context)
- Auto-configures an embedded H2 database
- Makes each test **transactional** and rolls back after each test
- Is much faster than `@SpringBootTest` because it loads a minimal context

### H2 In-Memory Database

H2 runs entirely in memory within the test JVM. No installation, no cleanup, no port conflicts. The test `application.properties` configures it:

```properties
spring.jpa.hibernate.ddl-auto=create-drop        # Hibernate creates tables, drops after
spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1
spring.jpa.defer-datasource-initialization=true   # SQL scripts run AFTER Hibernate DDL
spring.sql.init.mode=always                        # Ensures schema.sql executes
```

### Seed Data

`data.sql` automatically inserts test records (Alice and Bob) before each test class runs. This provides a known baseline for query tests.

---

## Project Files Involved

| File | Role |
|------|------|
| `src/main/java/.../model/User.java` | JPA Entity (id, name, email) |
| `src/main/java/.../repository/UserRepository.java` | Repository interface with custom queries |
| `src/main/java/.../util/UserStoredProcedures.java` | Java functions called as H2 stored procedures |
| `src/main/resources/schema.sql` | Table DDL + CREATE ALIAS for stored procedures |
| `src/main/resources/data.sql` | Seed data (Alice, Bob) |
| `src/test/java/.../repository/UserRepositoryTest.java` | All repository tests |

---

## Query Types Demonstrated

### 1. Standard JPA Methods (inherited from `JpaRepository`)

These come free with Spring Data JPA — no code needed in the repository interface:

```java
repo.save(user);           // INSERT
repo.findById(id);         // SELECT by primary key
repo.findAll();            // SELECT all
repo.deleteById(id);       // DELETE by primary key
```

**Test:**

```java
@Test
void saveAndFind() {
    User u = new User("RepoUser", "repo@e");
    User saved = repo.save(u);
    assertThat(repo.findById(saved.getId())).isPresent();
}
```

### 2. Derived Query Methods

Spring Data JPA parses the method name and generates the SQL automatically. No annotations needed.

**Repository:**

```java
Optional<User> findByEmail(String email);
List<User> findByNameContainingIgnoreCase(String fragment);
```

**How it works:** `findByEmail` becomes `SELECT * FROM users WHERE email = ?`. `findByNameContainingIgnoreCase` becomes `WHERE LOWER(name) LIKE LOWER('%fragment%')`.

**Test:**

```java
@Test
void findByEmail_returnsUserForExistingEmail() {
    Optional<User> user = repo.findByEmail("alice@example.com");
    assertThat(user).isPresent();
    assertThat(user.get().getName()).isEqualTo("Alice");
}

@Test
void findByNameContainingIgnoreCase_findsMatches() {
    List<User> users = repo.findByNameContainingIgnoreCase("lic");
    assertThat(users).hasSize(1);
}
```

**Common naming patterns:**

| Method Name Part | SQL Equivalent |
|---|---|
| `findBy` | `WHERE` |
| `ContainingIgnoreCase` | `LIKE '%value%'` (case insensitive) |
| `StartingWith` | `LIKE 'value%'` |
| `OrderByNameAsc` | `ORDER BY name ASC` |
| `And` / `Or` | `AND` / `OR` |

### 3. JPQL `@Query` Methods

For queries too complex for method naming. Uses entity field names (not table column names).

**Repository:**

```java
@Query("SELECT u FROM User u WHERE u.email LIKE %:domain")
List<User> findUsersByEmailDomain(@Param("domain") String domain);

@Query("SELECT COUNT(u) FROM User u WHERE u.name LIKE CONCAT(:prefix, '%')")
long countByNamePrefix(@Param("prefix") String prefix);
```

**Key difference from SQL:** JPQL uses `User` (entity class) and `u.email` (Java fields), not `users` (table) and `email` (column).

**Test:**

```java
@Test
void findUsersByEmailDomain_findsUsersWithDomain() {
    List<User> users = repo.findUsersByEmailDomain("@example.com");
    assertThat(users).hasSize(2);   // Alice and Bob
}

@Test
void countByNamePrefix_countsCorrectly() {
    long count = repo.countByNamePrefix("A");
    assertThat(count).isEqualTo(1); // Only Alice
}
```

### 4. Native SQL `@Query` Methods

When you need database-specific SQL features. Uses actual table/column names.

**Repository:**

```java
@Query(value = "SELECT * FROM users WHERE LOWER(email) = LOWER(:email)", nativeQuery = true)
User findByEmailCaseInsensitive(@Param("email") String email);
```

**Test:**

```java
@Test
void findByEmailCaseInsensitive_findsRegardlessOfCase() {
    User user = repo.findByEmailCaseInsensitive("ALICE@EXAMPLE.COM");
    assertThat(user).isNotNull();
    assertThat(user.getName()).isEqualTo("Alice");
}
```

### 5. Stored Procedure Calls (H2 CREATE ALIAS)

H2 doesn't have traditional stored procedures. Instead, it maps SQL function names to Java static methods using `CREATE ALIAS`.

**Step 1 — Java class with static methods:**

```java
// src/main/java/.../util/UserStoredProcedures.java
public class UserStoredProcedures {
    public static String findUserNameByEmail(Connection conn, String email) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT name FROM users WHERE email = ?");
        ps.setString(1, email);
        ResultSet rs = ps.executeQuery();
        return rs.next() ? rs.getString(1) : null;
    }
}
```

- Methods must be `public static`
- First parameter is always `java.sql.Connection` (H2 injects it automatically)
- Remaining parameters map to the SQL function arguments

**Step 2 — Register in schema.sql:**

```sql
CREATE ALIAS IF NOT EXISTS FIND_USER_NAME_BY_EMAIL
    FOR 'com.example.theunittest.util.UserStoredProcedures.findUserNameByEmail';
```

**Step 3 — Call from repository as a native query:**

```java
@Query(value = "SELECT FIND_USER_NAME_BY_EMAIL(:email)", nativeQuery = true)
String findUserNameByAlias(@Param("email") String email);
```

**Test:**

```java
@Test
void findUserNameByAlias_returnsNameForExistingEmail() {
    String name = repo.findUserNameByAlias("alice@example.com");
    assertThat(name).isEqualTo("Alice");
}
```

---

## How to Add a New Repository Test

1. **Add the query method** to `UserRepository.java` (derived, JPQL, or native)
2. **Write a test** in `UserRepositoryTest.java` using `@Test`
3. **Run it:** `./gradlew test --tests "*.UserRepositoryTest"`

Always test both the **positive case** (data found) and the **negative case** (no match / null / empty).

---

## Gotchas

- H2's `CREATE ALIAS` does **not** support `$$` inline Java syntax via Spring's ScriptUtils. Always use `FOR 'fully.qualified.ClassName.methodName'` instead.
- `spring.jpa.defer-datasource-initialization=true` is required so `schema.sql` runs **after** Hibernate creates tables (otherwise your `CREATE ALIAS` may execute before the `users` table exists).
- `@DataJpaTest` rolls back each test by default — tests don't see each other's inserted data, but they do see `data.sql` seed data.
