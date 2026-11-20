package com.colectiva.api.controllers.security;

import com.colectiva.api.models.security.User;
import com.colectiva.api.models.security.records.SignupRequest;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.UserService;
import com.colectiva.api.services.security.impl.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final UserService userService;

    @Autowired
    public AuthController(UserService userService, AuthenticationManager authenticationManager, JwtService jwtService, UserRepository userRepository) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public record LoginRequest(String email, String password) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        User user = userRepository.findByEmail(request.email()).orElseThrow();
        return ResponseEntity.ok(Map.of(
                "token", jwtService.generateToken(user.getEmail()),
                "user", user
        ));
    }

    @PostMapping("/signup")
    @PreAuthorize("hasAuthority('User.Manage')")
    public ResponseEntity<String> signup(@RequestBody SignupRequest req) {
        // req.username() ahora se guarda en el campo email de la BD
        userService.registerUser(req.username(), req.password());
        return ResponseEntity.ok("Usuario creado exitosamente");
    }



}
