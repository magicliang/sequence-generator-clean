package com.sequencegen.core;

import com.sequencegen.config.DatabaseConfig;
import com.sequencegen.entity.SequenceEntity;
import com.sequencegen.repository.SequenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for SequenceManager
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SequenceManager Tests")
class SequenceManagerTest {

    @Mock
    private SequenceRepository sequenceRepository;

    @InjectMocks
    private SequenceManager sequenceManager;

    private SequenceEntity testSequence;

    @BeforeEach
    void setUp() {
        testSequence = new SequenceEntity();
        testSequence.setId(1L);
        testSequence.setSequenceName("TEST_SEQUENCE");
        testSequence.setCurrentValue(11000L);
        testSequence.setStepSize(1000);
        testSequence.setBusinessType("ORDER");
        testSequence.setIsActive(true);
    }

    @Test
    @DisplayName("Should get sequence range from primary database successfully")
    void shouldGetSequenceRangeFromPrimaryDatabase() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        String businessType = "ORDER";
        Integer stepSize = 1000;

        when(sequenceRepository.updateCurrentValue(eq(sequenceName), any(LocalDateTime.class)))
                .thenReturn(1);
        when(sequenceRepository.findBySequenceName(sequenceName))
                .thenReturn(Optional.of(testSequence));

        // When
        SequenceEntity result = sequenceManager.getNextSequenceRange(sequenceName, businessType, stepSize);

        // Then
        assertNotNull(result);
        assertEquals(sequenceName, result.getSequenceName());
        assertEquals(businessType, result.getBusinessType());
        verify(sequenceRepository).updateCurrentValue(eq(sequenceName), any(LocalDateTime.class));
        verify(sequenceRepository).findBySequenceName(sequenceName);
    }

    @Test
    @DisplayName("Should create new sequence when sequence doesn't exist")
    void shouldCreateNewSequenceWhenNotExists() {
        // Given
        String sequenceName = "NEW_SEQUENCE";
        String businessType = "PAYMENT";
        Integer stepSize = 500;

        when(sequenceRepository.updateCurrentValue(eq(sequenceName), any(LocalDateTime.class)))
                .thenReturn(0); // No rows updated
        when(sequenceRepository.save(any(SequenceEntity.class)))
                .thenReturn(testSequence);

        // When
        SequenceEntity result = sequenceManager.getNextSequenceRange(sequenceName, businessType, stepSize);

        // Then
        assertNotNull(result);
        verify(sequenceRepository).updateCurrentValue(eq(sequenceName), any(LocalDateTime.class));
        verify(sequenceRepository).save(any(SequenceEntity.class));
    }

    @Test
    @DisplayName("Should failover to secondary database when primary fails")
    void shouldFailoverToSecondaryDatabase() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        String businessType = "ORDER";
        Integer stepSize = 1000;

        // Primary database fails
        when(sequenceRepository.updateCurrentValue(eq(sequenceName), any(LocalDateTime.class)))
                .thenThrow(new DataAccessException("Database connection failed") {})
                .thenReturn(1); // Secondary succeeds
        when(sequenceRepository.findBySequenceName(sequenceName))
                .thenReturn(Optional.of(testSequence));

        try (MockedStatic<DatabaseConfig.DynamicDataSource> mockedStatic = 
             mockStatic(DatabaseConfig.DynamicDataSource.class)) {
            
            // When
            SequenceEntity result = sequenceManager.getNextSequenceRange(sequenceName, businessType, stepSize);

            // Then
            assertNotNull(result);
            // Verify database switching occurred
            mockedStatic.verify(() -> DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.PRIMARY_DB));
            mockedStatic.verify(() -> DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.SECONDARY_DB));
            mockedStatic.verify(() -> DatabaseConfig.DynamicDataSource.clearDataSource(), atLeast(1));
        }
    }

    @Test
    @DisplayName("Should throw exception when both databases fail")
    void shouldThrowExceptionWhenBothDatabasesFail() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        String businessType = "ORDER";
        Integer stepSize = 1000;

        when(sequenceRepository.updateCurrentValue(eq(sequenceName), any(LocalDateTime.class)))
                .thenThrow(new DataAccessException("Primary DB failed") {})
                .thenThrow(new DataAccessException("Secondary DB failed") {});

        try (MockedStatic<DatabaseConfig.DynamicDataSource> mockedStatic = 
             mockStatic(DatabaseConfig.DynamicDataSource.class)) {
            
            // When & Then
            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                sequenceManager.getNextSequenceRange(sequenceName, businessType, stepSize);
            });

            assertEquals("All databases unavailable", exception.getMessage());
        }
    }

    @Test
    @DisplayName("Should create sequence with correct initial values for different databases")
    void shouldCreateSequenceWithCorrectInitialValues() {
        // Given
        String sequenceName = "NEW_SEQUENCE";
        String businessType = "ORDER";
        Integer stepSize = 1000;

        when(sequenceRepository.save(any(SequenceEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // When - Test primary database
        SequenceEntity primaryResult = sequenceManager.createNewSequence(sequenceName, businessType, stepSize, true);

        // Then
        assertEquals(10_000_000L + stepSize, primaryResult.getCurrentValue());

        // When - Test secondary database
        SequenceEntity secondaryResult = sequenceManager.createNewSequence(sequenceName, businessType, stepSize, false);

        // Then
        assertEquals(20_000_000L + stepSize, secondaryResult.getCurrentValue());
    }

    @Test
    @DisplayName("Should handle concurrent sequence creation")
    void shouldHandleConcurrentSequenceCreation() {
        // Given
        String sequenceName = "CONCURRENT_SEQUENCE";
        String businessType = "ORDER";
        Integer stepSize = 1000;

        // Create a sequence entity with the correct name for this test
        SequenceEntity concurrentSequence = new SequenceEntity();
        concurrentSequence.setId(2L);
        concurrentSequence.setSequenceName(sequenceName);
        concurrentSequence.setCurrentValue(11000L);
        concurrentSequence.setStepSize(stepSize);
        concurrentSequence.setBusinessType(businessType);
        concurrentSequence.setIsActive(true);

        when(sequenceRepository.save(any(SequenceEntity.class)))
                .thenThrow(new DataAccessException("Duplicate key") {});
        when(sequenceRepository.findBySequenceName(sequenceName))
                .thenReturn(Optional.of(concurrentSequence));

        // When
        SequenceEntity result = sequenceManager.createNewSequence(sequenceName, businessType, stepSize, true);

        // Then
        assertNotNull(result);
        assertEquals(sequenceName, result.getSequenceName());
        verify(sequenceRepository).save(any(SequenceEntity.class));
        verify(sequenceRepository).findBySequenceName(sequenceName);
    }

    @Test
    @DisplayName("Should check database health correctly")
    void shouldCheckDatabaseHealthCorrectly() {
        try (MockedStatic<DatabaseConfig.DynamicDataSource> mockedStatic = 
             mockStatic(DatabaseConfig.DynamicDataSource.class)) {
            
            // Given - Healthy database
            when(sequenceRepository.count()).thenReturn(5L);

            // When
            boolean isHealthy = sequenceManager.isDatabaseHealthy(true);

            // Then
            assertTrue(isHealthy);
            mockedStatic.verify(() -> DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.PRIMARY_DB));
            mockedStatic.verify(() -> DatabaseConfig.DynamicDataSource.clearDataSource());
        }
    }

    @Test
    @DisplayName("Should detect unhealthy database")
    void shouldDetectUnhealthyDatabase() {
        try (MockedStatic<DatabaseConfig.DynamicDataSource> mockedStatic = 
             mockStatic(DatabaseConfig.DynamicDataSource.class)) {
            
            // Given - Unhealthy database
            when(sequenceRepository.count()).thenThrow(new DataAccessException("Connection failed") {});

            // When
            boolean isHealthy = sequenceManager.isDatabaseHealthy(false);

            // Then
            assertFalse(isHealthy);
            mockedStatic.verify(() -> DatabaseConfig.DynamicDataSource.setDataSource(DatabaseConfig.SECONDARY_DB));
            mockedStatic.verify(() -> DatabaseConfig.DynamicDataSource.clearDataSource());
        }
    }

    @Test
    @DisplayName("Should switch database correctly")
    void shouldSwitchDatabaseCorrectly() {
        // Given
        boolean initialState = sequenceManager.isUsingPrimaryDB();

        // When
        sequenceManager.switchDatabase();

        // Then
        assertEquals(!initialState, sequenceManager.isUsingPrimaryDB());
    }

    @Test
    @DisplayName("Should use default step size when not provided")
    void shouldUseDefaultStepSizeWhenNotProvided() {
        // Given
        String sequenceName = "DEFAULT_STEP_SEQUENCE";
        String businessType = "ORDER";
        Integer stepSize = null; // Not provided

        when(sequenceRepository.save(any(SequenceEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // When
        SequenceEntity result = sequenceManager.createNewSequence(sequenceName, businessType, stepSize, true);

        // Then
        assertEquals(1000, result.getStepSize()); // Default step size
    }
}