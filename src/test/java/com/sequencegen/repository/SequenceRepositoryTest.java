package com.sequencegen.repository;

import com.sequencegen.entity.SequenceEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for SequenceRepository
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("SequenceRepository Tests")
class SequenceRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private SequenceRepository sequenceRepository;

    @Test
    @DisplayName("Should save and find sequence by name")
    void shouldSaveAndFindSequenceByName() {
        // Given
        SequenceEntity sequence = new SequenceEntity(
                "TEST_SEQUENCE", 
                10000L, 
                1000, 
                "ORDER"
        );

        // When
        SequenceEntity saved = sequenceRepository.save(sequence);
        entityManager.flush();
        
        Optional<SequenceEntity> found = sequenceRepository.findBySequenceName("TEST_SEQUENCE");

        // Then
        assertTrue(found.isPresent());
        assertEquals(saved.getId(), found.get().getId());
        assertEquals("TEST_SEQUENCE", found.get().getSequenceName());
        assertEquals(10000L, found.get().getCurrentValue());
        assertEquals(1000, found.get().getStepSize());
        assertEquals("ORDER", found.get().getBusinessType());
    }

    @Test
    @DisplayName("Should return empty when sequence not found")
    void shouldReturnEmptyWhenSequenceNotFound() {
        // When
        Optional<SequenceEntity> found = sequenceRepository.findBySequenceName("NON_EXISTENT");

        // Then
        assertFalse(found.isPresent());
    }

    @Test
    @DisplayName("Should update current value atomically")
    void shouldUpdateCurrentValueAtomically() {
        // Given
        SequenceEntity sequence = new SequenceEntity(
                "UPDATE_TEST", 
                10000L, 
                1000, 
                "ORDER"
        );
        sequenceRepository.save(sequence);
        entityManager.flush();

        // When
        int updated = sequenceRepository.updateCurrentValue("UPDATE_TEST", LocalDateTime.now());
        entityManager.flush();
        entityManager.clear();

        // Then
        assertEquals(1, updated);
        
        Optional<SequenceEntity> found = sequenceRepository.findBySequenceName("UPDATE_TEST");
        assertTrue(found.isPresent());
        assertEquals(11000L, found.get().getCurrentValue()); // 10000 + 1000
    }

    @Test
    @DisplayName("Should update current value with specific increment")
    void shouldUpdateCurrentValueWithSpecificIncrement() {
        // Given
        SequenceEntity sequence = new SequenceEntity(
                "INCREMENT_TEST", 
                10000L, 
                1000, 
                "ORDER"
        );
        sequenceRepository.save(sequence);
        entityManager.flush();

        // When
        int updated = sequenceRepository.updateCurrentValueWithIncrement(
                "INCREMENT_TEST", 
                500L, 
                LocalDateTime.now()
        );
        entityManager.flush();
        entityManager.clear();

        // Then
        assertEquals(1, updated);
        
        Optional<SequenceEntity> found = sequenceRepository.findBySequenceName("INCREMENT_TEST");
        assertTrue(found.isPresent());
        assertEquals(10500L, found.get().getCurrentValue()); // 10000 + 500
    }

    @Test
    @DisplayName("Should check if sequence exists and is active")
    void shouldCheckIfSequenceExistsAndIsActive() {
        // Given
        SequenceEntity activeSequence = new SequenceEntity(
                "ACTIVE_SEQUENCE", 
                10000L, 
                1000, 
                "ORDER"
        );
        activeSequence.setIsActive(true);
        
        SequenceEntity inactiveSequence = new SequenceEntity(
                "INACTIVE_SEQUENCE", 
                10000L, 
                1000, 
                "ORDER"
        );
        inactiveSequence.setIsActive(false);
        
        sequenceRepository.save(activeSequence);
        sequenceRepository.save(inactiveSequence);
        entityManager.flush();

        // When & Then
        assertTrue(sequenceRepository.existsBySequenceNameAndIsActiveTrue("ACTIVE_SEQUENCE"));
        assertFalse(sequenceRepository.existsBySequenceNameAndIsActiveTrue("INACTIVE_SEQUENCE"));
        assertFalse(sequenceRepository.existsBySequenceNameAndIsActiveTrue("NON_EXISTENT"));
    }

    @Test
    @DisplayName("Should find sequences by business type and active status")
    void shouldFindSequencesByBusinessTypeAndActiveStatus() {
        // Given
        SequenceEntity orderSequence1 = new SequenceEntity(
                "ORDER_SEQ_1", 
                10000L, 
                1000, 
                "ORDER"
        );
        orderSequence1.setIsActive(true);
        
        SequenceEntity orderSequence2 = new SequenceEntity(
                "ORDER_SEQ_2", 
                20000L, 
                1000, 
                "ORDER"
        );
        orderSequence2.setIsActive(false);
        
        SequenceEntity paymentSequence = new SequenceEntity(
                "PAYMENT_SEQ_1", 
                30000L, 
                500, 
                "PAYMENT"
        );
        paymentSequence.setIsActive(true);
        
        sequenceRepository.save(orderSequence1);
        sequenceRepository.save(orderSequence2);
        sequenceRepository.save(paymentSequence);
        entityManager.flush();

        // When
        List<SequenceEntity> orderSequences = sequenceRepository.findByBusinessTypeAndActive("ORDER");
        List<SequenceEntity> paymentSequences = sequenceRepository.findByBusinessTypeAndActive("PAYMENT");

        // Then
        assertEquals(1, orderSequences.size());
        assertEquals("ORDER_SEQ_1", orderSequences.get(0).getSequenceName());
        
        assertEquals(1, paymentSequences.size());
        assertEquals("PAYMENT_SEQ_1", paymentSequences.get(0).getSequenceName());
    }

    @Test
    @DisplayName("Should handle unique constraint on sequence name")
    void shouldHandleUniqueConstraintOnSequenceName() {
        // Given
        SequenceEntity sequence1 = new SequenceEntity(
                "UNIQUE_TEST", 
                10000L, 
                1000, 
                "ORDER"
        );
        
        SequenceEntity sequence2 = new SequenceEntity(
                "UNIQUE_TEST", // Same name
                20000L, 
                1000, 
                "PAYMENT"
        );

        // When & Then
        sequenceRepository.save(sequence1);
        entityManager.flush();
        
        assertThrows(Exception.class, () -> {
            sequenceRepository.save(sequence2);
            entityManager.flush();
        });
    }

    @Test
    @DisplayName("Should handle null business type")
    void shouldHandleNullBusinessType() {
        // Given
        SequenceEntity sequence = new SequenceEntity(
                "NULL_BUSINESS_TYPE", 
                10000L, 
                1000, 
                null
        );

        // When
        SequenceEntity saved = sequenceRepository.save(sequence);
        entityManager.flush();

        // Then
        assertNotNull(saved.getId());
        assertNull(saved.getBusinessType());
    }

    @Test
    @DisplayName("Should set timestamps automatically")
    void shouldSetTimestampsAutomatically() {
        // Given
        SequenceEntity sequence = new SequenceEntity(
                "TIMESTAMP_TEST", 
                10000L, 
                1000, 
                "ORDER"
        );

        // When
        SequenceEntity saved = sequenceRepository.save(sequence);
        entityManager.flush();

        // Then
        assertNotNull(saved.getCreatedTime());
        assertNotNull(saved.getUpdatedTime());
        // Allow for small time differences (within 1 second)
        assertTrue(Math.abs(java.time.Duration.between(saved.getCreatedTime(), saved.getUpdatedTime()).toMillis()) <= 1000);
    }
}