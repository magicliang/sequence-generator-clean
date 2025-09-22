package com.sequencegen.repository;

import com.sequencegen.entity.SequenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository for sequence operations
 */
@Repository
public interface SequenceRepository extends JpaRepository<SequenceEntity, Long> {

    /**
     * Find sequence by name
     */
    Optional<SequenceEntity> findBySequenceName(String sequenceName);

    /**
     * Update current value atomically
     */
    @Modifying
    @Transactional
    @Query("UPDATE SequenceEntity s SET s.currentValue = s.currentValue + s.stepSize, s.updatedTime = :updateTime WHERE s.sequenceName = :sequenceName")
    int updateCurrentValue(@Param("sequenceName") String sequenceName, @Param("updateTime") LocalDateTime updateTime);

    /**
     * Update current value with specific increment
     */
    @Modifying
    @Transactional
    @Query("UPDATE SequenceEntity s SET s.currentValue = s.currentValue + :increment, s.updatedTime = :updateTime WHERE s.sequenceName = :sequenceName")
    int updateCurrentValueWithIncrement(@Param("sequenceName") String sequenceName, 
                                       @Param("increment") Integer increment,
                                       @Param("updateTime") LocalDateTime updateTime);

    /**
     * Check if sequence exists and is active
     */
    boolean existsBySequenceNameAndIsActiveTrue(String sequenceName);

    /**
     * Find all sequences by business type
     */
    @Query("SELECT s FROM SequenceEntity s WHERE s.businessType = :businessType AND s.isActive = true")
    java.util.List<SequenceEntity> findByBusinessTypeAndActive(@Param("businessType") String businessType);
}