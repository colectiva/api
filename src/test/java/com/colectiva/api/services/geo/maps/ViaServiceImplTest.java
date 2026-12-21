package com.colectiva.api.services.geo.maps;

import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.geo.maps.dto.ViaCreationRequest;
import com.colectiva.api.repositories.geo.maps.ViaRepository;
import com.colectiva.api.services.geo.maps.impl.ViaServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ViaServiceImplTest {
    private final ViaRepository repository = mock(ViaRepository.class);
    private final ViaServiceImpl service = new ViaServiceImpl(repository);

    @Test
    void removingActiveViaSetsDeletionTimestampOnce() {
        Via via = new Via();
        when(repository.findById(1L)).thenReturn(Optional.of(via));
        service.remove(1L);
        assertNotNull(via.getDeletedAt());
        LocalDateTime deletedAt = via.getDeletedAt();
        service.remove(1L);
        assertEquals(deletedAt, via.getDeletedAt());
        verify(repository, times(1)).save(via);
    }

    @Test
    void deletedViaIsNotEditedAndCanBeRestoredWhenFound() {
        Via via = new Via();
        via.setName("old");
        via.setDeletedAt(LocalDateTime.now());
        when(repository.findById(1L)).thenReturn(Optional.of(via));
        when(repository.save(via)).thenReturn(via);
        ViaCreationRequest request = new ViaCreationRequest();
        request.name = "new";
        assertSame(via, service.edit(1L, request));
        assertEquals("old", via.getName());
        verify(repository, never()).save(via);
        assertSame(via, service.restore(1L));
        assertNull(via.getDeletedAt());
        verify(repository).save(via);
    }

    @Test
    void missingViaIsRejected() {
        assertThrows(ResourceNotFoundException.class, () -> service.remove(1L));
        verify(repository, never()).save(any());
    }

    @Test
    void searchUsesCaseInsensitiveContainsPatternWithEscapedWildcards() {
        var pageable = org.springframework.data.domain.PageRequest.of(0, 10);
        service.search("Río", pageable);
        verify(repository).search("%río%", pageable);
        service.search("", pageable);
        service.search(null, pageable);
        verify(repository, times(2)).search("%", pageable);
        assertEquals("%50!%!_a!!b%", ViaServiceImpl.likePattern(" 50%_A!b "));
    }
}
