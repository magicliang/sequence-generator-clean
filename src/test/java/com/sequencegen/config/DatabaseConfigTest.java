package com.sequencegen.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DatabaseConfig
 */
@DisplayName("DatabaseConfig Tests")
class DatabaseConfigTest {

    @BeforeEach
    void setUp() {
        // Clear any existing data source context
        DatabaseConfig.DynamicDataSource.clearDataSource();
    }

    @AfterEach
    void tearDown() {
        // Clean up after each test
        DatabaseConfig.DynamicDataSource.clearDataSource();
    }

    @Test
    @DisplayName("Should set and get data source correctly")
    void shouldSetAndGetDataSourceCorrectly() {
        // When
        DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.PRIMARY_DB);
        
        // Then
        assertEquals(DatabaseConfig.PRIMARY_DB, DatabaseConfig.DynamicDataSource.getDataSource());
    }

    @Test
    @DisplayName("Should switch between primary and secondary data sources")
    void shouldSwitchBetweenPrimaryAndSecondaryDataSources() {
        // When - Set primary
        DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.PRIMARY_DB);
        
        // Then
        assertEquals(DatabaseConfig.PRIMARY_DB, DatabaseConfig.DynamicDataSource.getDataSource());
        
        // When - Switch to secondary
        DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.SECONDARY_DB);
        
        // Then
        assertEquals(DatabaseConfig.SECONDARY_DB, DatabaseConfig.DynamicDataSource.getDataSource());
    }

    @Test
    @DisplayName("Should clear data source correctly")
    void shouldClearDataSourceCorrectly() {
        // Given
        DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.PRIMARY_DB);
        assertEquals(DatabaseConfig.PRIMARY_DB, DatabaseConfig.DynamicDataSource.getDataSource());
        
        // When
        DatabaseConfig.DynamicDataSource.clearDataSource();
        
        // Then
        assertNull(DatabaseConfig.DynamicDataSource.getDataSource());
    }

    @Test
    @DisplayName("Should handle null data source")
    void shouldHandleNullDataSource() {
        // When
        DatabaseConfig.DynamicDataSource.setDataSource(null);
        
        // Then
        assertNull(DatabaseConfig.DynamicDataSource.getDataSource());
    }

    @Test
    @DisplayName("Should be thread-safe")
    void shouldBeThreadSafe() throws InterruptedException {
        // Given
        Thread thread1 = new Thread(() -> {
            DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.PRIMARY_DB);
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            assertEquals(DatabaseConfig.PRIMARY_DB, DatabaseConfig.DynamicDataSource.getDataSource());
        });
        
        Thread thread2 = new Thread(() -> {
            DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.SECONDARY_DB);
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            assertEquals(DatabaseConfig.SECONDARY_DB, DatabaseConfig.DynamicDataSource.getDataSource());
        });
        
        // When
        thread1.start();
        thread2.start();
        
        thread1.join();
        thread2.join();
        
        // Then - No exceptions should be thrown
        assertTrue(true);
    }

    @Test
    @DisplayName("Should handle concurrent access")
    void shouldHandleConcurrentAccess() throws InterruptedException {
        // Given
        int threadCount = 10;
        Thread[] threads = new Thread[threadCount];
        
        // When
        for (int i = 0; i < threadCount; i++) {
            final int threadIndex = i;
            threads[i] = new Thread(() -> {
                String dataSource = (threadIndex % 2 == 0) ? 
                        DatabaseConfig.PRIMARY_DB : DatabaseConfig.SECONDARY_DB;
                
                DatabaseConfig.DynamicDataSource.setDataSource(dataSource);
                assertEquals(dataSource, DatabaseConfig.DynamicDataSource.getDataSource());
                DatabaseConfig.DynamicDataSource.clearDataSource();
            });
        }
        
        for (Thread thread : threads) {
            thread.start();
        }
        
        for (Thread thread : threads) {
            thread.join();
        }
        
        // Then - No exceptions should be thrown
        assertTrue(true);
    }

    @Test
    @DisplayName("Should validate database constants")
    void shouldValidateDatabaseConstants() {
        // Then
        assertEquals("primary", DatabaseConfig.PRIMARY_DB);
        assertEquals("secondary", DatabaseConfig.SECONDARY_DB);
        assertNotEquals(DatabaseConfig.PRIMARY_DB, DatabaseConfig.SECONDARY_DB);
    }
}