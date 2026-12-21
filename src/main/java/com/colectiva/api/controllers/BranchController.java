package com.colectiva.api.controllers;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.BranchRequestFromDockDto;
import com.colectiva.api.models.dto.BranchRoutesDto;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.services.BranchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.regex.Pattern;
import java.util.List;

@RestController
@RequestMapping("/branches")
public class BranchController {
    private static final Pattern VALID_DAYS = Pattern.compile("[LMXJVSDF]");

    private final BranchRepository branchRepository;
    private final DockRepository dockRepository;
    private final CompanyRepository companyRepository;
    @Autowired
    public BranchController(BranchRepository branchRepository, DockRepository dockRepository, CompanyRepository companyRepository) {
        this.branchRepository = branchRepository;
        this.dockRepository = dockRepository;
        this.companyRepository = companyRepository;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('Branch.Manage')")
    public ResponseEntity<Branch> createFromDock(@RequestBody BranchRequestFromDockDto dto) {
        return ResponseEntity.ok(saveBranch(dto.id(), dto));
    }

    private Branch saveBranch(Long id, BranchRequestFromDockDto dto) {
        var branch = id == null
                ? new Branch()
                : branchRepository.findById(id)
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
        return branchRepository.save(branch);
    }

    @PutMapping("/i/{id}")
    @PreAuthorize("hasAuthority('Branch.Manage')")
    public ResponseEntity<Branch> edit(@PathVariable long id, @RequestBody BranchRequestFromDockDto dto) {
        return ResponseEntity.ok(saveBranch(id, dto));
    }

    @Autowired
    private BranchService branchService;

    @GetMapping("/page")
    @Transactional(readOnly = true)
    public ResponseEntity<Page<BranchRoutesDto>> getPaginatedBranches(Pageable pageable) {
        Page<BranchRoutesDto> branches = branchRepository.findAll(pageable).map(BranchRoutesDto::from);
        return ResponseEntity.ok(branches);
    }

    @GetMapping("/departures")
    public ResponseEntity<List<BranchExpectedRouteDto>> getBranches(
            @RequestParam String day,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate) {

        String normalizedDay = day == null ? "" : day.trim().toUpperCase();
        if (!VALID_DAYS.matcher(normalizedDay).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "day debe ser una sola letra: L, M, X, J, V, S, D o F");
        }
        List<BranchExpectedRouteDto> response = branchService.getBranchesWithExpectedRoute(normalizedDay, targetDate);
        return ResponseEntity.ok(response);
    }

}
