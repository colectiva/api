package com.colectiva.api.controllers.security;

import com.colectiva.api.models.Role;
import com.colectiva.api.models.security.User;
import com.colectiva.api.models.security.records.PermissionRequest;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository; // TODO: Quitar más adelante

    public UserController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('User.Manage')")
    public ResponseEntity<Page<User>> listUsers(Pageable pageable) {
        return ResponseEntity.ok(userRepository.findAll(pageable));
    }

    @GetMapping("/{username}")
    @PreAuthorize("hasAuthority('User.Manage')")
    public ResponseEntity<User> getUser(@PathVariable String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        return ResponseEntity.ok(user);
    }

    @GetMapping("/{username}/roles")
    @PreAuthorize("hasAuthority('Role.Manage')")
    public ResponseEntity<Set<Role>> getUserRoles(@PathVariable String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        return ResponseEntity.ok(user.getRoles());
    }


    @PostMapping("/{username}/permissions")
    @PreAuthorize("hasAuthority('Role.Manage')")
    public ResponseEntity<Void> addPermission(
            @PathVariable String username,
            @RequestBody PermissionRequest req) {

        rejectSelfModification(username);
        userService.addAuthority(username, req.permission());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{username}/permissions/{permission}")
    @PreAuthorize("hasAuthority('Role.Manage')")
    public ResponseEntity<Void> removePermission(
            @PathVariable String username,
            @PathVariable String permission) {

        rejectSelfModification(username);
        userService.deleteAuthority(username, permission);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{username}")
    @PreAuthorize("hasAuthority('User.Manage')")
    public ResponseEntity<Void> deleteUser(@PathVariable String username) {
        userService.deleteUser(username);
        return ResponseEntity.noContent().build();
    }

    /** Nadie puede agregarse ni quitarse permisos a sí mismo. */
    private static void rejectSelfModification(String username) {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        if (current != null && username != null && username.equalsIgnoreCase(current.getName())) {
            throw new AccessDeniedException("No se pueden modificar los permisos propios");
        }
    }
}
