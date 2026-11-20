package com.colectiva.api.repositories.security;

import org.junit.jupiter.api.Test;
import org.springframework.data.repository.core.support.DefaultRepositoryMetadata;
import org.springframework.data.rest.core.mapping.RepositoryDetectionStrategy.RepositoryDetectionStrategies;

import static org.junit.jupiter.api.Assertions.assertFalse;

class UserRepositoryExposureTest {
    @Test
    void defaultDataRestDetectionDoesNotExposeUserRepository() {
        assertFalse(RepositoryDetectionStrategies.DEFAULT.isExported(
                new DefaultRepositoryMetadata(UserRepository.class)));
    }
}
