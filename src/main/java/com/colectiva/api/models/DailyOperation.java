package com.colectiva.api.models;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Data
@Table(name = "daily_operation",
        uniqueConstraints = @UniqueConstraint(columnNames = {"branch_id", "operation_date"}))
public class DailyOperation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate operationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "forced_route_id")
    private Route forcedRoute;

    @Enumerated(EnumType.STRING)
    private OperationStatus forcedStatus;

    private String manualMessage; // Ej: "Cancelado por niebla", "Lancha rota" TODO: Se pueden usar predets en el frontend
}

