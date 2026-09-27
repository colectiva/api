package com.colectiva.api.models.tide;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Data
@Entity
public class NetworkSource {
    @Id
    private Long id;

    @Column
    private String name;

}
