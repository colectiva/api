package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.DockSearchDto;
import com.colectiva.api.services.DockSearchService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.rest.webmvc.RepositoryRestController;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RepositoryRestController
public class DockSearchController {
    private final DockSearchService docks;

    public DockSearchController(DockSearchService docks) {
        this.docks = docks;
    }

    @GetMapping("/docks/search/findNearby")
    @ResponseBody
    public PagedModel<EntityModel<DockSearchDto>> findNearby(
            @RequestParam(required = false) String q,
            @RequestParam Double lat,
            @RequestParam Double lng,
            Pageable pageable,
            PagedResourcesAssembler<DockSearchDto> assembler) {
        return assembler.toModel(docks.findNearby(q, lat, lng, pageable), dock -> {
            String uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/api/docks/{id}").buildAndExpand(dock.id()).toUriString();
            return EntityModel.of(dock, Link.of(uri).withSelfRel(), Link.of(uri).withRel("dock"),
                    Link.of(uri + "/via").withRel("via"));
        });
    }
}
