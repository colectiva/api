package com.colectiva.api.models.security.records;

import com.colectiva.api.models.Role;
import com.colectiva.api.models.security.User;

import java.util.List;
import java.util.Objects;

/** Datos públicos del usuario que devuelve el login. */
public record UserSummaryDto(Long id, String email, List<String> permissions) {
    public static UserSummaryDto from(User user) {
        List<String> permissions = user.getRoles() == null ? List.of() : user.getRoles().stream()
                .map(Role::getName)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
        return new UserSummaryDto(user.getId(), user.getEmail(), permissions);
    }
}
