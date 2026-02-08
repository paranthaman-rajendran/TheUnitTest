package com.example.theunittest.repository;

import com.example.theunittest.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // --- Derived query methods ---
    Optional<User> findByEmail(String email);

    List<User> findByNameContainingIgnoreCase(String fragment);

    // --- JPQL @Query methods ---
    @Query("SELECT u FROM User u WHERE u.email LIKE %:domain")
    List<User> findUsersByEmailDomain(@Param("domain") String domain);

    @Query("SELECT COUNT(u) FROM User u WHERE u.name LIKE CONCAT(:prefix, '%')")
    long countByNamePrefix(@Param("prefix") String prefix);

    // --- Native SQL @Query methods ---
    @Query(value = "SELECT * FROM users WHERE LOWER(email) = LOWER(:email)", nativeQuery = true)
    User findByEmailCaseInsensitive(@Param("email") String email);

    // --- Stored procedure alias calls (H2 CREATE ALIAS) ---
    @Query(value = "SELECT FIND_USER_NAME_BY_EMAIL(:email)", nativeQuery = true)
    String findUserNameByAlias(@Param("email") String email);

    @Query(value = "SELECT COUNT_USERS_BY_NAME_PREFIX(:prefix)", nativeQuery = true)
    int countUsersByNamePrefixAlias(@Param("prefix") String prefix);
}
