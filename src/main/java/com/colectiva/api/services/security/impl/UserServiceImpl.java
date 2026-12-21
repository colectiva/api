package com.colectiva.api.services.security.impl;

import com.colectiva.api.models.Role;
import com.colectiva.api.models.exceptions.ResourceAlreadyExistsException;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.security.User;
import com.colectiva.api.repositories.RoleRepository;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;

@Service
public class UserServiceImpl implements UserService {
    public static final int MIN_PASSWORD_LENGTH = 8;

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserServiceImpl(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void registerUser(String email, String rawPassword) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El email es obligatorio");
        }
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos " + MIN_PASSWORD_LENGTH + " caracteres");
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ResourceAlreadyExistsException("El usuario ya existe");
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRoles(new HashSet<>());

        userRepository.save(user);
    }

    @Override
    public void addAuthority(String email, String authority) {
        User user = findUser(email);
        // No se crean permisos nuevos al vuelo: tiene que existir en la tabla roles.
        Role role = roleRepository.findByName(authority)
                .orElseThrow(() -> new IllegalArgumentException("El permiso no existe: " + authority));

        user.getRoles().add(role);
        userRepository.save(user);
    }

    @Override
    public void deleteAuthority(String email, String authority) {
        User user = findUser(email);
        user.getRoles().removeIf(r -> r.getName().equals(authority));
        userRepository.save(user);
    }

    @Override
    public void deleteUser(String email) {
        userRepository.findByEmail(email).ifPresent(userRepository::delete);
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }
}
