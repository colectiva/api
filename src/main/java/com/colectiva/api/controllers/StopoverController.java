package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.CopyStopoversRequest;
import com.colectiva.api.services.StopoverService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/stopovers")
public class StopoverController {

    @Autowired
    private StopoverService stopoverService;

    @PostMapping("/copy")
    @PreAuthorize("hasAuthority('Stopover.Manage')")
    public ResponseEntity<Map<String, Integer>> copyStopovers(@RequestBody CopyStopoversRequest request) {

        int rowsAffected = stopoverService.copyStopovers(request);

        Map<String, Integer> response = new HashMap<String, Integer>();
        response.put("rowsAffected", rowsAffected);

        return ResponseEntity.ok(response);
    }
}
