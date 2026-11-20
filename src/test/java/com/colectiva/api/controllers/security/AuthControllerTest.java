package com.colectiva.api.controllers.security;

import com.colectiva.api.models.security.User;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.UserService;
import com.colectiva.api.services.security.impl.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerTest {
    @Test
    void loginReturnsTokenWithoutPassword() throws Exception {
        UserRepository users = mock(UserRepository.class);
        JwtService jwt = mock(JwtService.class);
        AuthenticationManager authentication = mock(AuthenticationManager.class);
        User user = new User();
        user.setEmail("user@example.test");
        user.setPassword("hash");
        user.setRoles(Set.of());
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(jwt.generateToken(user.getEmail())).thenReturn("test-token");
        MockMvc mvc = MockMvcBuilders.standaloneSetup(
                new AuthController(mock(UserService.class), authentication, jwt, users)).build();

        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.test\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("test-token"))
                .andExpect(jsonPath("$.user.email").value("user@example.test"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
        verify(authentication).authenticate(any());
    }
}
