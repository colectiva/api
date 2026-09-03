package com.colectiva.api.models.geo.maps;

import jakarta.persistence.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "vias")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(AuditingEntityListener.class)
@SQLDelete(sql = "UPDATE vias SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
public class Via {
    
    private long id;
    private String name;
    private ViaCategory category;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public Via() {}

    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE)
    public long getId() { return this.id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    @Enumerated(EnumType.STRING)
    public ViaCategory getCategory() { return this.category; }
    public void setCategory(ViaCategory category) { this.category = category; }

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    public LocalDateTime getCreatedAt() {return createdAt;}
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @LastModifiedDate
    @Column(name = "updated_at")
    public LocalDateTime getUpdatedAt() {return updatedAt;}
    public void setUpdatedAt(LocalDateTime updatedAt) {this.updatedAt = updatedAt; }

    @Column(name = "deleted_at")
    public LocalDateTime getDeletedAt() {return deletedAt;}
    public void setDeletedAt(LocalDateTime deletedAt) {this.deletedAt = deletedAt;}


}
