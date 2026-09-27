package com.colectiva.api.models.tide;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
public class NetworkStation {
    @Id
    private Long id;
    @Column
    private String name;
    @ManyToOne
    @JoinColumn(name = "source_id")
    private NetworkSource source;
    @Column
    private Double latitude;
    @Column
    private Double longitude;
    @Column
    private String river;
    @Column(nullable = true)
    private Double warningLevel;
    @Column(nullable = true)
    private Double evacuationLevel;
    @Column(nullable = true)
    private Double lowTideLevel;
    @OneToOne(mappedBy = "station", fetch = FetchType.LAZY)
    private StationsToSync stationsToSync;
    public boolean isSync() {
        return stationsToSync != null && stationsToSync.isSync();
    }
}
