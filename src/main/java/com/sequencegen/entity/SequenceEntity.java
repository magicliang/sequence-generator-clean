package com.sequencegen.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Sequence entity for database storage
 */
@Entity
@Table(name = "sequence_info", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"sequence_name"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SequenceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sequence_name", nullable = false, length = 100)
    private String sequenceName;

    @Column(name = "current_value", nullable = false)
    private Long currentValue;

    @Column(name = "step_size", nullable = false)
    private Integer stepSize;

    @Column(name = "business_type", length = 50)
    private String businessType;

    @Column(name = "set_id")
    private Integer setId;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_time", nullable = false)
    private LocalDateTime createdTime;

    @Column(name = "updated_time", nullable = false)
    private LocalDateTime updatedTime;

    @PrePersist
    protected void onCreate() {
        createdTime = LocalDateTime.now();
        updatedTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedTime = LocalDateTime.now();
    }

    public SequenceEntity(String sequenceName, Long currentValue, Integer stepSize, String businessType) {
        this.sequenceName = sequenceName;
        this.currentValue = currentValue;
        this.stepSize = stepSize;
        this.businessType = businessType;
        this.isActive = true;
    }
}