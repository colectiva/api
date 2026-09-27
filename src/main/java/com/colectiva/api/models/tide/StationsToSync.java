package com.colectiva.api.models.tide;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
public class StationsToSync {

    @Id
    private Long id;

    @OneToOne
    @MapsId
    @JoinColumn(name = "station_id")
    private NetworkStation station;

    private boolean sync;
}
