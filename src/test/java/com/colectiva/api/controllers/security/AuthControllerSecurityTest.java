package com.colectiva.api.controllers.security;

import com.colectiva.api.models.security.records.SignupRequest;
import com.colectiva.api.models.security.records.PermissionRequest;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.UserService;
import com.colectiva.api.services.security.impl.JwtService;
import com.colectiva.api.services.security.impl.LoginAttemptLimiter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AuthControllerSecurityTest {
    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void signupRequiresUserManageAuthority() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class)) {
            AuthController controller = context.getBean(AuthController.class);
            UserService service = context.getBean(UserService.class);
            SignupRequest request = new SignupRequest("user@example.test", "password");

            assertThrows(AuthenticationCredentialsNotFoundException.class, () -> controller.signup(request));
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("user", null,
                            List.of(new SimpleGrantedAuthority("Role.Manage"))));
            assertThrows(AccessDeniedException.class, () -> controller.signup(request));
            verifyNoInteractions(service);

            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("admin", null,
                            List.of(new SimpleGrantedAuthority("User.Manage"))));
            controller.signup(request);
            verify(service).registerUser("user@example.test", "password");
        }
    }

    @Test
    void roleManagerMayChangeOtherUsersPermissionsButNotTheirOwn() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class)) {
            UserController controller = context.getBean(UserController.class);
            UserService service = context.getBean(UserService.class);
            PermissionRequest request = new PermissionRequest("Map.Editor");
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("user@example.test", null, List.of()));
            assertThrows(AccessDeniedException.class,
                    () -> controller.addPermission("other@example.test", request));
            verifyNoInteractions(service);

            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("user@example.test", null,
                            List.of(new SimpleGrantedAuthority("Role.Manage"))));
            assertThrows(AccessDeniedException.class,
                    () -> controller.addPermission("user@example.test", request));
            assertThrows(AccessDeniedException.class,
                    () -> controller.addPermission("USER@example.test", request));
            assertThrows(AccessDeniedException.class,
                    () -> controller.removePermission("user@example.test", "Role.Manage"));
            verifyNoInteractions(service);

            controller.addPermission("other@example.test", request);
            verify(service).addAuthority("other@example.test", "Map.Editor");
            controller.removePermission("other@example.test", "Map.Editor");
            verify(service).deleteAuthority("other@example.test", "Map.Editor");
        }
    }

    @EnableMethodSecurity
    static class Config {
        @Bean UserService userService() { return mock(UserService.class); }
        @Bean AuthController authController(UserService service) {
            return new AuthController(service, mock(AuthenticationManager.class),
                    mock(JwtService.class), mock(UserRepository.class), new LoginAttemptLimiter());
        }
        @Bean UserController userController(UserService service) {
            return new UserController(service, mock(UserRepository.class));
        }
    }
}
