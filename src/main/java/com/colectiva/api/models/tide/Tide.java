package com.colectiva.api.models.tide;

import jakarta.persistence.*;
import lombok.Data;

import java.sql.Timestamp;

@Data
@Entity
public class Tide {

    @Id
    private String id;
    @Column(name = "start_time")
    private Timestamp start;
    @Column(name = "end_time")
    private Timestamp end;
    private Double value;
    private boolean forecast;
    private Timestamp lastRetrieved;
    @ManyToOne
    @JoinColumn(name = "station_id")
    private NetworkStation station;

}
