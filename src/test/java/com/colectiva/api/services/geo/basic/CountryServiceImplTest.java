package com.colectiva.api.services.geo.basic;

import com.colectiva.api.models.exceptions.ResourceAlreadyExistsException;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.geo.basic.Country;
import com.colectiva.api.models.geo.basic.dto.CountryRequest;
import com.colectiva.api.repositories.geo.basic.CountryRepository;
import com.colectiva.api.services.geo.basic.impl.CountryServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CountryServiceImplTest {
    private final CountryRepository repository = mock(CountryRepository.class);
    private final CountryServiceImpl service = new CountryServiceImpl(repository);

    @Test
    void createsActiveCountryAndRejectsDuplicateActiveCode() {
        CountryRequest request = new CountryRequest();
        request.setCode("AR");
        request.setName("Argentina");
        when(repository.save(any(Country.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Country created = service.create(request);
        assertEquals("AR", created.getCode());
        assertEquals("Argentina", created.getName());
        assertTrue(created.isActive());
        when(repository.findActiveByCode("AR")).thenReturn(Optional.of(created));
        assertThrows(ResourceAlreadyExistsException.class, () -> service.create(request));
        verify(repository, times(1)).save(any(Country.class));
    }

    @Test
    void removesActiveAndRestoresInactiveCountry() {
        Country country = new Country();
        country.setActive(true);
        when(repository.findActiveByCode("AR")).thenReturn(Optional.of(country));
        when(repository.findByCode("AR")).thenReturn(Optional.of(country));
        when(repository.save(country)).thenReturn(country);
        service.remove("AR");
        assertFalse(country.isActive());
        service.restore("AR");
        assertTrue(country.isActive());
        verify(repository, times(2)).save(country);
    }

    @Test
    void missingCountryCannotBeRemovedOrRestored() {
        assertThrows(ResourceNotFoundException.class, () -> service.remove("missing"));
        assertThrows(ResourceNotFoundException.class, () -> service.restore("missing"));
        verify(repository, never()).save(any());
    }
}
