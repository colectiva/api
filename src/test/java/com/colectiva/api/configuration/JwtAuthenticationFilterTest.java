package com.colectiva.api.configuration;

import com.colectiva.api.models.Role;
import com.colectiva.api.models.security.User;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.services.security.impl.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    private final JwtService jwtService = mock(JwtService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter();

    JwtAuthenticationFilterTest() {
        ReflectionTestUtils.setField(filter, "jwtService", jwtService);
        ReflectionTestUtils.setField(filter, "userRepository", users);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void invalidAndExpiredTokensReturnReadableUnauthorizedWithoutCallingChain() throws Exception {
        when(jwtService.extractUsername("invalid")).thenThrow(new MalformedJwtException("invalid"));
        when(jwtService.extractUsername("expired")).thenThrow(new ExpiredJwtException(null, null, "expired"));
        for (String token : Set.of("invalid", "expired")) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer " + token);
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            assertEquals(401, response.getStatus());
            assertEquals("application/json", response.getContentType());
            assertEquals("{\"error\":\"Invalid or expired token\"}", response.getContentAsString());
            assertNull(chain.getRequest());
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }
        verifyNoInteractions(users);
    }

    @Test
    void validTokenLoadsAuthoritiesAndMissingUserDoesNotAuthenticate() throws Exception {
        User user = new User();
        user.setEmail("user@example.test");
        user.setRoles(Set.of(new Role("User.Manage")));
        when(jwtService.extractUsername("valid")).thenReturn(user.getEmail());
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user), Optional.empty());

        for (boolean exists : new boolean[]{true, false}) {
            SecurityContextHolder.clearContext();
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer valid");
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(request, new MockHttpServletResponse(), chain);
            assertNotNull(chain.getRequest());
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (exists) {
                assertSame(user, authentication.getPrincipal());
                assertEquals("User.Manage", authentication.getAuthorities().iterator().next().getAuthority());
            } else {
                assertNull(authentication);
            }
        }
    }

    @Test
    void requestWithoutBearerContinuesWithoutLoadingUser() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);
        assertNotNull(chain.getRequest());
        verifyNoInteractions(jwtService, users);
    }
}
