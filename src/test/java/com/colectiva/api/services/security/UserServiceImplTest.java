package com.colectiva.api.services.security;

import com.colectiva.api.models.Role;
import com.colectiva.api.models.exceptions.ResourceAlreadyExistsException;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.security.User;
import com.colectiva.api.repositories.RoleRepository;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.impl.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceImplTest {
    private final RoleRepository roles = mock(RoleRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final UserServiceImpl service = new UserServiceImpl(roles, users, encoder);

    @Test
    void registrationHashesPasswordAndRejectsDuplicateEmail() {
        service.registerUser("user@example.test", "long-secret");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertTrue(encoder.matches("long-secret", captor.getValue().getPassword()));
        assertNotEquals("long-secret", captor.getValue().getPassword());
        assertTrue(captor.getValue().getRoles().isEmpty());

        when(users.findByEmail("user@example.test")).thenReturn(Optional.of(captor.getValue()));
        assertThrows(ResourceAlreadyExistsException.class, () -> service.registerUser("user@example.test", "long-secret"));
        verify(users, times(1)).save(any(User.class));
    }

    @Test
    void addAndRemovePermissionWithoutDuplicatingExistingRole() {
        User user = new User();
        user.setEmail("user@example.test");
        Role role = new Role("Role.Manage");
        user.setRoles(new HashSet<>(Set.of(role)));
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(roles.findByName("Role.Manage")).thenReturn(Optional.of(role));

        service.addAuthority(user.getEmail(), "Role.Manage");
        assertEquals(1, user.getRoles().size());
        verify(roles, never()).save(any(Role.class));
        service.deleteAuthority(user.getEmail(), "Role.Manage");
        assertTrue(user.getRoles().isEmpty());
        verify(users, times(2)).save(user);
    }

    @Test
    void assigningPermissionToMissingUserNeverCreatesRole() {
        assertThrows(ResourceNotFoundException.class, () -> service.addAuthority("missing@example.test", "Role.Manage"));
        verifyNoInteractions(roles);
        verify(users, never()).save(any());
    }

    @Test
    void rejectsShortPasswordsAndUnknownPermissions() {
        assertThrows(IllegalArgumentException.class, () -> service.registerUser("user@example.test", "1234567"));
        verify(users, never()).save(any());

        User user = new User();
        user.setEmail("user@example.test");
        user.setRoles(new HashSet<>());
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(roles.findByName("Invented.Permission")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.addAuthority(user.getEmail(), "Invented.Permission"));
        verify(roles, never()).save(any(Role.class));
        assertTrue(user.getRoles().isEmpty());
    }
}
