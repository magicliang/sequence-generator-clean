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
 * Core sequence manager with dual-database failover support
 * 
 * Features:
 * - Automatic failover between primary and secondary databases
 * - Atomic sequence range allocation
 * - Database health monitoring
 * - Transaction isolation for sequence operations
 */
@Slf4j
@Component
public class SequenceManager {

    @Autowired
    private SequenceRepository sequenceRepository;

    // Database selection state
    private static final AtomicBoolean usePrimaryDB = new AtomicBoolean(true);

    // Initial values for different databases to avoid conflicts
    private static final long PRIMARY_DB_INIT = 10_000_000L;
    private static final long SECONDARY_DB_INIT = 20_000_000L;
    private static final int DEFAULT_STEP = 1000;

    /**
     * Get next sequence range with failover support
     */
    public SequenceEntity getNextSequenceRange(String sequenceName, String businessType, Integer stepSize) {
        // Try primary database first
        boolean currentDB = usePrimaryDB.get();
        
        try {
            setCurrentDatabase(currentDB);
            return getSequenceRange(sequenceName, businessType, stepSize, currentDB);
        } catch (Exception e) {
            log.warn("Failed to get sequence from {} database, switching to backup", 
                    currentDB ? "primary" : "secondary", e);
            
            // Switch to backup database
            currentDB = !currentDB;
            usePrimaryDB.set(currentDB);
            
            try {
                setCurrentDatabase(currentDB);
                return getSequenceRange(sequenceName, businessType, stepSize, currentDB);
            } catch (Exception backupException) {
                log.error("Both databases failed for sequence: {}", sequenceName, backupException);
                throw new RuntimeException("All databases unavailable", backupException);
            }
        } finally {
            DatabaseConfig.DynamicDataSource.clearDataSource();
        }
    }

    /**
     * Get sequence range from specific database
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SequenceEntity getSequenceRange(String sequenceName, String businessType, Integer stepSize, boolean isPrimary) {
        // Try to update existing sequence
        int updated = sequenceRepository.updateCurrentValue(sequenceName, LocalDateTime.now());
        
        if (updated > 0) {
            // Successfully updated, return current state
            return sequenceRepository.findBySequenceName(sequenceName)
                    .orElseThrow(() -> new RuntimeException("Sequence not found after update: " + sequenceName));
        } else {
            // Sequence doesn't exist, create new one
            return createNewSequence(sequenceName, businessType, stepSize, isPrimary);
        }
    }

    /**
     * Create new sequence with appropriate initial value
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
            // Handle concurrent creation - another thread might have created it
            log.info("Concurrent sequence creation detected for: {}", sequenceName);
            return sequenceRepository.findBySequenceName(sequenceName)
                    .orElseThrow(() -> new RuntimeException("Failed to create or find sequence: " + sequenceName));
        }
    }

    /**
     * Set current database for routing
     */
    private void setCurrentDatabase(boolean usePrimary) {
        String dataSource = usePrimary ? DatabaseConfig.PRIMARY_DB : DatabaseConfig.SECONDARY_DB;
        DatabaseConfig.DynamicDataSource.setDataSource(dataSource);
    }

    /**
     * Check database health
     */
    public boolean isDatabaseHealthy(boolean isPrimary) {
        try {
            setCurrentDatabase(isPrimary);
            sequenceRepository.count(); // Simple health check
            return true;
        } catch (Exception e) {
            log.warn("Database health check failed for {}: {}", 
                    isPrimary ? "primary" : "secondary", e.getMessage());
            return false;
        } finally {
            DatabaseConfig.DynamicDataSource.clearDataSource();
        }
    }

    /**
     * Get current database status
     */
    public boolean isUsingPrimaryDB() {
        return usePrimaryDB.get();
    }

    /**
     * Force switch database (for testing/maintenance)
     */
    public void switchDatabase() {
        boolean current = usePrimaryDB.get();
        usePrimaryDB.set(!current);
        log.info("Database switched from {} to {}", 
                current ? "primary" : "secondary",
                !current ? "primary" : "secondary");
    }
}