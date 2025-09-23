package com.sequencegen.core;

import com.sequencegen.config.DatabaseConfig;
import com.sequencegen.entity.SequenceEntity;
import com.sequencegen.repository.SequenceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 核心序列管理器，支持双数据库故障转移
 * 
 * 特性：
 * - 主数据库和备用数据库之间的自动故障转移
 * - 原子性序列范围分配
 * - 数据库健康监控
 * - 序列操作的事务隔离
 */
@Slf4j
@Component
public class SequenceManager {

    @Autowired
    private SequenceRepository sequenceRepository;

    // 数据库选择状态
    private static final AtomicBoolean usePrimaryDB = new AtomicBoolean(true);

    // 不同数据库的初始值，避免冲突
    private static final long PRIMARY_DB_INIT = 10_000_000L;
    private static final long SECONDARY_DB_INIT = 20_000_000L;
    private static final int DEFAULT_STEP = 1000;

    /**
     * 获取下一个序列范围，支持故障转移
     */
    public SequenceEntity getNextSequenceRange(String sequenceName, String businessType, Integer stepSize) {
        // 首先尝试主数据库
        boolean currentDB = usePrimaryDB.get();
        
        try {
            setCurrentDatabase(currentDB);
            return getSequenceRange(sequenceName, businessType, stepSize, currentDB);
        } catch (Exception e) {
            log.warn("从{}数据库获取序列失败，切换到备用数据库", 
                    currentDB ? "主" : "备用", e);
            
            // 切换到备用数据库
            currentDB = !currentDB;
            usePrimaryDB.set(currentDB);
            
            try {
                setCurrentDatabase(currentDB);
                return getSequenceRange(sequenceName, businessType, stepSize, currentDB);
            } catch (Exception backupException) {
                log.error("序列{}的两个数据库都失败了", sequenceName, backupException);
                throw new RuntimeException("所有数据库都不可用", backupException);
            }
        } finally {
            DatabaseConfig.DynamicDataSource.clearDataSource();
        }
    }

    /**
     * 从指定数据库获取序列范围
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SequenceEntity getSequenceRange(String sequenceName, String businessType, Integer stepSize, boolean isPrimary) {
        // 尝试更新现有序列
        int updated = sequenceRepository.updateCurrentValue(sequenceName, LocalDateTime.now());
        
        if (updated > 0) {
            // 更新成功，返回当前状态
            return sequenceRepository.findBySequenceName(sequenceName)
                    .orElseThrow(() -> new RuntimeException("更新后未找到序列: " + sequenceName));
        } else {
            // 序列不存在，创建新的
            return createNewSequence(sequenceName, businessType, stepSize, isPrimary);
        }
    }

    /**
     * 使用适当的初始值创建新序列
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SequenceEntity createNewSequence(String sequenceName, String businessType, Integer stepSize, boolean isPrimary) {
        try {
            long initialValue = isPrimary ? PRIMARY_DB_INIT : SECONDARY_DB_INIT;
            int step = stepSize != null ? stepSize : DEFAULT_STEP;
            
            SequenceEntity newSequence = new SequenceEntity(
                    sequenceName, 
                    initialValue + step, 
                    step, 
                    businessType
            );
            
            return sequenceRepository.save(newSequence);
        } catch (Exception e) {
            // 处理并发创建 - 另一个线程可能已经创建了它
            log.info("检测到序列并发创建: {}", sequenceName);
            return sequenceRepository.findBySequenceName(sequenceName)
                    .orElseThrow(() -> new RuntimeException("创建或查找序列失败: " + sequenceName));
        }
    }

    /**
     * 设置用于路由的当前数据库
     */
    private void setCurrentDatabase(boolean usePrimary) {
        String dataSource = usePrimary ? DatabaseConfig.PRIMARY_DB : DatabaseConfig.SECONDARY_DB;
        DatabaseConfig.DynamicDataSource.setDataSource(dataSource);
    }

    /**
     * 检查数据库健康状态
     */
    public boolean isDatabaseHealthy(boolean isPrimary) {
        try {
            setCurrentDatabase(isPrimary);
            sequenceRepository.count(); // 简单的健康检查
            return true;
        } catch (Exception e) {
            log.warn("{}数据库健康检查失败: {}", 
                    isPrimary ? "主" : "备用", e.getMessage());
            return false;
        } finally {
            DatabaseConfig.DynamicDataSource.clearDataSource();
        }
    }

    /**
     * 获取当前数据库状态
     */
    public boolean isUsingPrimaryDB() {
        return usePrimaryDB.get();
    }

    /**
     * 强制切换数据库（用于测试/维护）
     */
    public void switchDatabase() {
        boolean current = usePrimaryDB.get();
        usePrimaryDB.set(!current);
        log.info("数据库从{}切换到{}", 
                current ? "主" : "备用",
                !current ? "主" : "备用");
    }
}