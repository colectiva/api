package com.colectiva.api.services;

import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.models.dto.CopyDirection;
import com.colectiva.api.models.dto.CopyStopoversRequest;
import com.colectiva.api.repositories.StopoverRepository;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class StopoverService {

    @Autowired
    private StopoverRepository stopoverRepository;

    @Autowired
    private EntityManager entityManager;

    @Transactional
    public int copyStopovers(CopyStopoversRequest request) {
        Itinerary targetItinerary = entityManager.getReference(Itinerary.class, request.getTargetItineraryId());

        List<Stopover> sourceStopovers;

        if (request.getDirection() == CopyDirection.FROM) {
            sourceStopovers = stopoverRepository.findByItineraryIdAndDistanceGreaterThanEqual(
                    request.getSourceItineraryId(), request.getReferenceDistance());
        } else {
            sourceStopovers = stopoverRepository.findByItineraryIdAndDistanceLessThanEqual(
                    request.getSourceItineraryId(), request.getReferenceDistance());
        }

        List<Stopover> newStopovers = sourceStopovers.stream().map(original -> {
            long distance = (long) original.getDistance() + request.getDistanceOffset();
            if (distance < 0 || distance > Integer.MAX_VALUE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stopover distance");
            }
            Stopover copy = new Stopover();
            copy.setItinerary(targetItinerary);
            copy.setDock(original.getDock());
            copy.setDistance((int) distance);
            return copy;
        }).collect(Collectors.toList());

        stopoverRepository.saveAll(newStopovers);
        return newStopovers.size();
    }
}