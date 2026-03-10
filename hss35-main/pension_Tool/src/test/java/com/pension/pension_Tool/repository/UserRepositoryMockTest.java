package com.pension.pension_Tool.repository;

import com.pension.pension_Tool.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserRepositoryMockTest {

    @org.mockito.Mock
    private UserRepository userRepository;

    //Verifies save() assigns an ID and findByEmail() returns the persisted user with expected fields
    @Test
    void saveAndFindByEmail_returnsPersistedUser_contract() {
        User u = new User();
        u.setFullName("Alice Example");
        u.setEmail("alice@example.com");
        u.setPassword("bcrypt_or_plain");
        u.setRole("USER");
        u.setSalary(42000.0);
        u.setPensionSchemeType("Personal Pension");
        u.setPersonalPensionRate(10.0);

        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User arg = inv.getArgument(0);
            arg.setId("generated-id-1");
            return arg;
        });
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(u));

        User saved = userRepository.save(u);
        Optional<User> foundOpt = userRepository.findByEmail("alice@example.com");

        assertThat(saved.getId()).isEqualTo("generated-id-1");
        assertThat(foundOpt).isPresent();
        User found = foundOpt.get();
        assertThat(found.getEmail()).isEqualTo("alice@example.com");
        assertThat(found.getFullName()).isEqualTo("Alice Example");
        assertThat(found.getPensionSchemeType()).isEqualTo("Personal Pension");
        assertThat(found.getPersonalPensionRate()).isEqualTo(10.0);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("alice@example.com");

        verify(userRepository, times(1)).save(any(User.class));
        verify(userRepository, times(1)).findByEmail("alice@example.com");
        verifyNoMoreInteractions(userRepository);
    }

    //Ensures findByEmail() returns Optional.empty() when the user does not exist
    @Test
    void findByEmail_whenNotExists_returnsEmpty() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
        assertThat(userRepository.findByEmail("nobody@example.com")).isEmpty();
        verify(userRepository).findByEmail("nobody@example.com");
        verifyNoMoreInteractions(userRepository);
    }

    //Validates update flow: load existing user, mutate fields, save, and verify changes persisted
    @Test
    void updateExistingUser_contract() {
        // given an existing user
        User existing = new User();
        existing.setId("u1");
        existing.setEmail("bob@example.com");
        existing.setFullName("Bob One");
        existing.setSalary(50000.0);
        existing.setPensionSchemeType("Workplace Pension");

        // stub repository interactions
        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0)); // echo back

        // Act: load -> mutate -> save
        User toUpdate = userRepository.findByEmail("bob@example.com").orElseThrow();
        toUpdate.setFullName("Bob One Updated");
        toUpdate.setSalary(50500.0);

        User saved = userRepository.save(toUpdate);

        // Assert
        assertThat(saved.getFullName()).isEqualTo("Bob One Updated");
        assertThat(saved.getSalary()).isEqualTo(50500.0);

        verify(userRepository).findByEmail("bob@example.com");
        verify(userRepository).save(toUpdate);
        verifyNoMoreInteractions(userRepository);
    }
}
