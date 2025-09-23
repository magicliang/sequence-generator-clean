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
 * 序列操作的仓库
 */
@Repository
public interface SequenceRepository extends JpaRepository<SequenceEntity, Long> {

    /**
     * 根据名称查找序列
     */
    Optional<SequenceEntity> findBySequenceName(String sequenceName);

    /**
     * 原子性更新当前值
     */
    @Modifying
    @Transactional
    @Query("UPDATE SequenceEntity s SET s.currentValue = s.currentValue + s.stepSize, s.updatedTime = :updateTime WHERE s.sequenceName = :sequenceName")
    int updateCurrentValue(@Param("sequenceName") String sequenceName, @Param("updateTime") LocalDateTime updateTime);

    /**
     * 使用指定增量更新当前值
     */
    @Modifying
    @Transactional
    @Query("UPDATE SequenceEntity s SET s.currentValue = s.currentValue + :increment, s.updatedTime = :updateTime WHERE s.sequenceName = :sequenceName")
    int updateCurrentValueWithIncrement(@Param("sequenceName") String sequenceName, 
                                       @Param("increment") Long increment,
                                       @Param("updateTime") LocalDateTime updateTime);

    /**
     * 检查序列是否存在且激活
     */
    boolean existsBySequenceNameAndIsActiveTrue(String sequenceName);

    /**
     * 根据业务类型查找所有序列
     */
    @Query("SELECT s FROM SequenceEntity s WHERE s.businessType = :businessType AND s.isActive = true")
    java.util.List<SequenceEntity> findByBusinessTypeAndActive(@Param("businessType") String businessType);
}