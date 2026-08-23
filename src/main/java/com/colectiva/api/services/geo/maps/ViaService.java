package com.colectiva.api.services.geo.maps;

import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.geo.maps.dto.ViaCreationRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface ViaService {

    Optional<Via> findById(long id);
    Via getById(long id);
    Via create(ViaCreationRequest request);
    Page<Via> search(String q, Pageable pageable);
    Via edit(long id, ViaCreationRequest request);
    void remove(long id);
    Via restore(long id);

}
