package com.example.theunittest.service;

import com.example.theunittest.model.User;
import com.example.theunittest.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class UserServiceTest {

    @Mock
    private UserRepository repo;

    @InjectMocks
    private UserService service;

    @BeforeEach
    void init() { MockitoAnnotations.openMocks(this); }

    @Test
    void findAllReturnsList() {
        when(repo.findAll()).thenReturn(List.of(new User("A","a@e")));
        assertThat(service.findAll()).hasSize(1);
    }

    @Test
    void findByIdDelegates() {
        User u = new User("X","x@e");
        u.setId(5L);
        when(repo.findById(5L)).thenReturn(Optional.of(u));
        assertThat(service.findById(5L)).isPresent();
    }
}
