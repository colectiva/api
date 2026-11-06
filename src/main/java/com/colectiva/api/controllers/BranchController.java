package com.colectiva.api.controllers;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.BranchRequestFromDockDto;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.projections.BranchRoutesProjection;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.services.BranchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.projection.ProjectionFactory;
import org.springframework.data.projection.SpelAwareProxyProjectionFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/branches")
public class BranchController {
    private final BranchRepository branchRepository;
    private final DockRepository dockRepository;
    private final CompanyRepository companyRepository;
    private final ProjectionFactory projectionFactory = new SpelAwareProxyProjectionFactory();
    @Autowired
    public BranchController(BranchRepository branchRepository, DockRepository dockRepository, CompanyRepository companyRepository) {
        this.branchRepository = branchRepository;
        this.dockRepository = dockRepository;
        this.companyRepository = companyRepository;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('Branch.Manage')")
    public ResponseEntity<Branch> createFromDock(@RequestBody BranchRequestFromDockDto dto) {
        var dock = dockRepository.findById(dto.departureDock())
                .orElseThrow(() -> new ResourceNotFoundException("Muelle no encontrado."));
        var company = companyRepository.findById(dto.company())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa no encontrada."));
        var branch = new Branch();
        branch.setAvailability(dto.availability());
        branch.setCompany(company);
        branch.setDepartureDock(dock);
        branch.setName(dto.name());
        branch.setDepartureTime(dto.departureTime());
        return ResponseEntity.ok(branchRepository.save(branch));
    }

    @PutMapping("/i/{id}")
    public ResponseEntity<Branch> edit(@PathVariable long id, @RequestBody BranchRequestFromDockDto dto) {
        var branch = branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ramal no encontrado."));
        var dock = dockRepository.findById(dto.departureDock())
                .orElseThrow(() -> new ResourceNotFoundException("Muelle no encontrado."));
        var company = companyRepository.findById(dto.company())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa no encontrada."));
        branch.setAvailability(dto.availability());
        branch.setCompany(company);
        branch.setDepartureDock(dock);
        branch.setName(dto.name());
        branch.setDepartureTime(dto.departureTime());
        return ResponseEntity.ok(branchRepository.save(branch));
    }

    @Autowired
    private BranchService branchService;

    @GetMapping("/page")
    @Transactional(readOnly = true)
    public ResponseEntity<Page<BranchRoutesProjection>> getPaginatedBranches(Pageable pageable) {
        Page<BranchRoutesProjection> branches = branchRepository.findAll(pageable)
                .map(branch -> projectionFactory.createProjection(BranchRoutesProjection.class, branch));
        return ResponseEntity.ok(branches);
    }

    @GetMapping("/departures")
    public ResponseEntity<List<BranchExpectedRouteDto>> getBranches(
            @RequestParam String day,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate) {

        List<BranchExpectedRouteDto> response = branchService.getBranchesWithExpectedRoute(day, targetDate);
        return ResponseEntity.ok(response);
    }

}
