package com.colectiva.api.controllers;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Company;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.dto.BranchRequestFromDockDto;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.DockRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class BranchControllerTest {
    private final BranchRepository branches = mock(BranchRepository.class);
    private final DockRepository docks = mock(DockRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final BranchController controller = new BranchController(branches, docks, companies);

    @Test
    void postWithExistingIdUpdatesInsteadOfCreatingAnotherBranch() {
        Branch branch = new Branch();
        branch.setId(5L);
        Dock dock = new Dock();
        Company company = new Company();
        BranchRequestFromDockDto request = new BranchRequestFromDockDto(
                "Updated branch", "L-M-X", 2L, 3L, LocalTime.of(9, 0), 5L);
        when(branches.findById(5L)).thenReturn(Optional.of(branch));
        when(docks.findById(3L)).thenReturn(Optional.of(dock));
        when(companies.findById(2L)).thenReturn(Optional.of(company));
        when(branches.save(branch)).thenReturn(branch);

        var response = controller.createFromDock(request);

        assertSame(branch, response.getBody());
        verify(branches, times(1)).save(branch);
    }
}
