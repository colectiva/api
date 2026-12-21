package com.colectiva.api.controllers.security;

import com.colectiva.api.models.security.User;
import com.colectiva.api.models.security.records.SignupRequest;
import com.colectiva.api.models.security.records.UserSummaryDto;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.UserService;
import com.colectiva.api.services.security.impl.JwtService;
import com.colectiva.api.services.security.impl.LoginAttemptLimiter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final LoginAttemptLimiter loginAttempts;

    @Autowired
    public AuthController(UserService userService, AuthenticationManager authenticationManager, JwtService jwtService,
                          UserRepository userRepository, LoginAttemptLimiter loginAttempts) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.loginAttempts = loginAttempts;
    }

    public record LoginRequest(String email, String password) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String key = LoginAttemptLimiter.key(request.email(), httpRequest.getRemoteAddr());
        Optional<Duration> blocked = loginAttempts.blockedFor(key);
        if (blocked.isPresent()) {
            long seconds = Math.max(1, blocked.get().toSeconds());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds))
                    .body(Map.of("error", "Demasiados intentos fallidos. Probá de nuevo más tarde."));
        }
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (AuthenticationException e) {
            loginAttempts.recordFailure(key);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciales inválidas"));
        }
        loginAttempts.reset(key);
        User user = userRepository.findByEmail(request.email()).orElseThrow();
        return ResponseEntity.ok(Map.of(
                "token", jwtService.generateToken(user.getEmail()),
                "user", UserSummaryDto.from(user)
        ));
    }

    @PostMapping("/signup")
    @PreAuthorize("hasAuthority('User.Manage')")
    public ResponseEntity<String> signup(@RequestBody SignupRequest req) {
        // req.username() se guarda en el campo email de la BD
        userService.registerUser(req.username(), req.password());
        return ResponseEntity.ok("Usuario creado exitosamente");
    }
}
