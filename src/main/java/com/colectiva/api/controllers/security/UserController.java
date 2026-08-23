package com.colectiva.api.controllers.security;

import com.colectiva.api.models.security.records.PermissionRequest;
import com.colectiva.api.models.security.records.SignupRequest;
import com.colectiva.api.services.security.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/{username}/permissions")
    @PreAuthorize("hasAuthority('User.edit')")
    public ResponseEntity<Void> addPermission(
            @PathVariable String username,
            @RequestBody PermissionRequest req) {

        userService.addAuthority(username, req.permission());
        return ResponseEntity.ok().build();
    }

    // ELIMINAR PERMISO
    @DeleteMapping("/{username}/permissions/{permission}")
    @PreAuthorize("hasAuthority('User.edit')")
    public ResponseEntity<Void> removePermission(
            @PathVariable String username,
            @PathVariable String permission) {

        userService.deleteAuthority(username, permission);
        return ResponseEntity.noContent().build();
    }

    // ELIMINAR USUARIO COMPLETO
    @DeleteMapping("/{username}")
    @PreAuthorize("hasAuthority('User.remove')")
    public ResponseEntity<Void> deleteUser(@PathVariable String username) {
        userService.deleteUser(username);
        return ResponseEntity.noContent().build();
    }

}

