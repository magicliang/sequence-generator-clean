package com.sequencegen.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SequenceEntity
 */
@DisplayName("SequenceEntity Tests")
class SequenceEntityTest {

    @Test
    @DisplayName("Should create entity with all parameters")
    void shouldCreateEntityWithAllParameters() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        Long currentValue = 10000L;
        Integer stepSize = 1000;
        String businessType = "ORDER";

        // When
        SequenceEntity entity = new SequenceEntity(sequenceName, currentValue, stepSize, businessType);

        // Then
        assertEquals(sequenceName, entity.getSequenceName());
        assertEquals(currentValue, entity.getCurrentValue());
        assertEquals(stepSize, entity.getStepSize());
        assertEquals(businessType, entity.getBusinessType());
        assertTrue(entity.getIsActive());
        assertNull(entity.getId());
        assertNull(entity.getSetId());
    }

    @Test
    @DisplayName("Should create entity with default constructor")
    void shouldCreateEntityWithDefaultConstructor() {
        // When
        SequenceEntity entity = new SequenceEntity();

        // Then
        assertNull(entity.getSequenceName());
        assertNull(entity.getCurrentValue());
        assertNull(entity.getStepSize());
        assertNull(entity.getBusinessType());
        assertTrue(entity.getIsActive()); // Default value is true as per entity definition
        assertNull(entity.getId());
        assertNull(entity.getSetId());
    }

    @Test
    @DisplayName("Should set and get all properties")
    void shouldSetAndGetAllProperties() {
        // Given
        SequenceEntity entity = new SequenceEntity();
        
        // When
        entity.setId(1L);
        entity.setSequenceName("TEST_SEQUENCE");
        entity.setCurrentValue(10000L);
        entity.setStepSize(1000);
        entity.setBusinessType("ORDER");
        entity.setSetId(1);
        entity.setIsActive(true);
        
        LocalDateTime now = LocalDateTime.now();
        entity.setCreatedTime(now);
        entity.setUpdatedTime(now);

        // Then
        assertEquals(1L, entity.getId());
        assertEquals("TEST_SEQUENCE", entity.getSequenceName());
        assertEquals(10000L, entity.getCurrentValue());
        assertEquals(1000, entity.getStepSize());
        assertEquals("ORDER", entity.getBusinessType());
        assertEquals(1, entity.getSetId());
        assertTrue(entity.getIsActive());
        assertEquals(now, entity.getCreatedTime());
        assertEquals(now, entity.getUpdatedTime());
    }

    @Test
    @DisplayName("Should handle null values")
    void shouldHandleNullValues() {
        // Given
        SequenceEntity entity = new SequenceEntity();

        // When
        entity.setSequenceName(null);
        entity.setCurrentValue(null);
        entity.setStepSize(null);
        entity.setBusinessType(null);
        entity.setSetId(null);
        entity.setIsActive(null);

        // Then
        assertNull(entity.getSequenceName());
        assertNull(entity.getCurrentValue());
        assertNull(entity.getStepSize());
        assertNull(entity.getBusinessType());
        assertNull(entity.getSetId());
        assertNull(entity.getIsActive());
    }

    @Test
    @DisplayName("Should handle edge case values")
    void shouldHandleEdgeCaseValues() {
        // Given
        SequenceEntity entity = new SequenceEntity();

        // When
        entity.setSequenceName("");
        entity.setCurrentValue(0L);
        entity.setStepSize(0);
        entity.setBusinessType("");
        entity.setSetId(0);
        entity.setIsActive(false);

        // Then
        assertEquals("", entity.getSequenceName());
        assertEquals(0L, entity.getCurrentValue());
        assertEquals(0, entity.getStepSize());
        assertEquals("", entity.getBusinessType());
        assertEquals(0, entity.getSetId());
        assertFalse(entity.getIsActive());
    }

    @Test
    @DisplayName("Should handle large values")
    void shouldHandleLargeValues() {
        // Given
        SequenceEntity entity = new SequenceEntity();

        // When
        entity.setCurrentValue(Long.MAX_VALUE);
        entity.setStepSize(Integer.MAX_VALUE);
        entity.setSetId(Integer.MAX_VALUE);

        // Then
        assertEquals(Long.MAX_VALUE, entity.getCurrentValue());
        assertEquals(Integer.MAX_VALUE, entity.getStepSize());
        assertEquals(Integer.MAX_VALUE, entity.getSetId());
    }

    @Test
    @DisplayName("Should handle negative values")
    void shouldHandleNegativeValues() {
        // Given
        SequenceEntity entity = new SequenceEntity();

        // When
        entity.setCurrentValue(-1L);
        entity.setStepSize(-1);
        entity.setSetId(-1);

        // Then
        assertEquals(-1L, entity.getCurrentValue());
        assertEquals(-1, entity.getStepSize());
        assertEquals(-1, entity.getSetId());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        SequenceEntity entity1 = new SequenceEntity("TEST", 1000L, 100, "ORDER");
        entity1.setId(1L);
        
        SequenceEntity entity2 = new SequenceEntity("TEST", 1000L, 100, "ORDER");
        entity2.setId(1L);
        
        SequenceEntity entity3 = new SequenceEntity("TEST2", 1000L, 100, "ORDER");
        entity3.setId(2L);

        // Then
        assertEquals(entity1, entity2);
        assertEquals(entity1.hashCode(), entity2.hashCode());
        assertNotEquals(entity1, entity3);
        assertNotEquals(entity1.hashCode(), entity3.hashCode());
    }

    @Test
    @DisplayName("Should support toString")
    void shouldSupportToString() {
        // Given
        SequenceEntity entity = new SequenceEntity("TEST", 1000L, 100, "ORDER");
        entity.setId(1L);

        // When
        String toString = entity.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("TEST"));
        assertTrue(toString.contains("1000"));
        assertTrue(toString.contains("ORDER"));
    }
}