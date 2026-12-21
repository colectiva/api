package com.colectiva.api.controllers.security;

import com.colectiva.api.models.Role;
import com.colectiva.api.models.security.User;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.UserService;
import com.colectiva.api.services.security.impl.JwtService;
import com.colectiva.api.services.security.impl.LoginAttemptLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerTest {
    private static final String BODY = "{\"email\":\"user@example.test\",\"password\":\"secret\"}";

    private final UserRepository users = mock(UserRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final AuthenticationManager authentication = mock(AuthenticationManager.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new AuthController(mock(UserService.class), authentication, jwt, users, new LoginAttemptLimiter())).build();

    @Test
    void loginReturnsTokenAndUserSummaryWithoutPassword() throws Exception {
        User user = new User();
        user.setId(7L);
        user.setEmail("user@example.test");
        user.setPassword("hash");
        user.setRoles(Set.of(new Role("Route.Manage"), new Role("Dock.Manage")));
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(jwt.generateToken(user.getEmail())).thenReturn("test-token");

        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("test-token"))
                .andExpect(jsonPath("$.user.id").value(7))
                .andExpect(jsonPath("$.user.email").value("user@example.test"))
                .andExpect(jsonPath("$.user.permissions[0]").value("Dock.Manage"))
                .andExpect(jsonPath("$.user.permissions[1]").value("Route.Manage"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.roles").doesNotExist());
        verify(authentication).authenticate(any());
    }

    @Test
    void failedLoginReturns401AndFiveFailuresBlockWith429() throws Exception {
        when(authentication.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        for (int i = 0; i < LoginAttemptLimiter.MAX_FAILURES; i++) {
            mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").exists());
        }
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error").exists());
        verify(authentication, times(LoginAttemptLimiter.MAX_FAILURES)).authenticate(any());
        verifyNoInteractions(jwt);
    }
}
