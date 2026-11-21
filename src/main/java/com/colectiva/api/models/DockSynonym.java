package com.colectiva.api.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "dock_synonyms")
@Getter
@Setter
public class DockSynonym {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String synonym;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dock_id", nullable = false)
    private Dock dock;
}
