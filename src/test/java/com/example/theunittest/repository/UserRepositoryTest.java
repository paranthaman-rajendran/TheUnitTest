package com.example.theunittest.repository;

import com.example.theunittest.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository repo;

    @Test
    void saveAndFind() {
        User u = new User("RepoUser", "repo@e");
        User saved = repo.save(u);
        assertThat(repo.findById(saved.getId())).isPresent();
    }

    // --- Derived query tests ---

    @Test
    void findByEmail_returnsUserForExistingEmail() {
        // data.sql seeds Alice with alice@example.com
        Optional<User> user = repo.findByEmail("alice@example.com");
        assertThat(user).isPresent();
        assertThat(user.get().getName()).isEqualTo("Alice");
    }

    @Test
    void findByEmail_returnsEmptyForNonExistentEmail() {
        Optional<User> user = repo.findByEmail("nobody@example.com");
        assertThat(user).isEmpty();
    }

    @Test
    void findByNameContainingIgnoreCase_findsMatches() {
        List<User> users = repo.findByNameContainingIgnoreCase("lic");
        assertThat(users).hasSize(1);
        assertThat(users.get(0).getName()).isEqualTo("Alice");
    }

    @Test
    void findByNameContainingIgnoreCase_caseInsensitive() {
        List<User> users = repo.findByNameContainingIgnoreCase("BOB");
        assertThat(users).hasSize(1);
    }

    @Test
    void findByNameContainingIgnoreCase_noMatchReturnsEmpty() {
        List<User> users = repo.findByNameContainingIgnoreCase("xyz");
        assertThat(users).isEmpty();
    }

    // --- JPQL @Query tests ---

    @Test
    void findUsersByEmailDomain_findsUsersWithDomain() {
        // Both Alice and Bob have @example.com emails
        List<User> users = repo.findUsersByEmailDomain("@example.com");
        assertThat(users).hasSize(2);
    }

    @Test
    void findUsersByEmailDomain_noMatchReturnsEmpty() {
        List<User> users = repo.findUsersByEmailDomain("@other.com");
        assertThat(users).isEmpty();
    }

    @Test
    void countByNamePrefix_countsCorrectly() {
        long count = repo.countByNamePrefix("A");
        assertThat(count).isEqualTo(1); // Only Alice
    }

    @Test
    void countByNamePrefix_returnsZeroForNoMatch() {
        long count = repo.countByNamePrefix("Z");
        assertThat(count).isEqualTo(0);
    }

    // --- Native SQL @Query tests ---

    @Test
    void findByEmailCaseInsensitive_findsRegardlessOfCase() {
        User user = repo.findByEmailCaseInsensitive("ALICE@EXAMPLE.COM");
        assertThat(user).isNotNull();
        assertThat(user.getName()).isEqualTo("Alice");
    }

    @Test
    void findByEmailCaseInsensitive_returnsNullForNoMatch() {
        User user = repo.findByEmailCaseInsensitive("nobody@nowhere.com");
        assertThat(user).isNull();
    }

    // --- Stored procedure alias tests ---

    @Test
    void findUserNameByAlias_returnsNameForExistingEmail() {
        String name = repo.findUserNameByAlias("alice@example.com");
        assertThat(name).isEqualTo("Alice");
    }

    @Test
    void findUserNameByAlias_returnsNullForNonExistentEmail() {
        String name = repo.findUserNameByAlias("nobody@example.com");
        assertThat(name).isNull();
    }

    @Test
    void countUsersByNamePrefixAlias_countsCorrectly() {
        // data.sql seeds Alice and Bob
        int count = repo.countUsersByNamePrefixAlias("Al");
        assertThat(count).isEqualTo(1);
    }

    @Test
    void countUsersByNamePrefixAlias_returnsZeroForNoMatch() {
        int count = repo.countUsersByNamePrefixAlias("Zzz");
        assertThat(count).isEqualTo(0);
    }
}
