package com.sequencegen.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SetUtils
 */
@DisplayName("SetUtils Tests")
class SetUtilsTest {

    @Test
    @DisplayName("Should return correct source codes for known sources")
    void shouldReturnCorrectSourceCodesForKnownSources() {
        // When & Then
        assertEquals("1", SetUtils.getSourceCode("WEB"));
        assertEquals("2", SetUtils.getSourceCode("MOBILE"));
        assertEquals("3", SetUtils.getSourceCode("API"));
        assertEquals("4", SetUtils.getSourceCode("BATCH"));
    }

    @Test
    @DisplayName("Should be case insensitive for source codes")
    void shouldBeCaseInsensitiveForSourceCodes() {
        // When & Then
        assertEquals("1", SetUtils.getSourceCode("web"));
        assertEquals("2", SetUtils.getSourceCode("mobile"));
        assertEquals("3", SetUtils.getSourceCode("api"));
        assertEquals("4", SetUtils.getSourceCode("batch"));
        assertEquals("1", SetUtils.getSourceCode("WeB"));
        assertEquals("2", SetUtils.getSourceCode("MoBiLe"));
    }

    @Test
    @DisplayName("Should return default source code for unknown sources")
    void shouldReturnDefaultSourceCodeForUnknownSources() {
        // When & Then
        assertEquals("9", SetUtils.getSourceCode("UNKNOWN"));
        assertEquals("9", SetUtils.getSourceCode("DESKTOP"));
        assertEquals("9", SetUtils.getSourceCode("IOT"));
        assertEquals("9", SetUtils.getSourceCode("RANDOM_STRING"));
    }

    @Test
    @DisplayName("Should return default source code for null input")
    void shouldReturnDefaultSourceCodeForNullInput() {
        // When & Then
        assertEquals("1", SetUtils.getSourceCode(null));
    }

    @Test
    @DisplayName("Should return default source code for empty input")
    void shouldReturnDefaultSourceCodeForEmptyInput() {
        // When & Then
        assertEquals("1", SetUtils.getSourceCode(""));
        assertEquals("1", SetUtils.getSourceCode("   "));
    }

    @Test
    @DisplayName("Should calculate set ID correctly using hash")
    void shouldCalculateSetIdCorrectlyUsingHash() {
        // Given
        String input = "test-input";
        int maxSets = 5;

        // When
        int setId = SetUtils.calculateSetId(input, maxSets);

        // Then
        assertTrue(setId >= 1 && setId <= maxSets);
    }

    @Test
    @DisplayName("Should return consistent set ID for same input")
    void shouldReturnConsistentSetIdForSameInput() {
        // Given
        String input = "consistent-input";
        int maxSets = 10;

        // When
        int setId1 = SetUtils.calculateSetId(input, maxSets);
        int setId2 = SetUtils.calculateSetId(input, maxSets);

        // Then
        assertEquals(setId1, setId2);
    }

    @Test
    @DisplayName("Should return different set IDs for different inputs")
    void shouldReturnDifferentSetIdsForDifferentInputs() {
        // Given
        String input1 = "input-1";
        String input2 = "input-2";
        int maxSets = 10;

        // When
        int setId1 = SetUtils.calculateSetId(input1, maxSets);
        int setId2 = SetUtils.calculateSetId(input2, maxSets);

        // Then
        // Note: This might occasionally fail due to hash collisions, but very unlikely
        assertNotEquals(setId1, setId2);
    }

    @Test
    @DisplayName("Should handle null input for set ID calculation")
    void shouldHandleNullInputForSetIdCalculation() {
        // When
        int setId = SetUtils.calculateSetId(null, 5);

        // Then
        assertEquals(1, setId);
    }

    @Test
    @DisplayName("Should handle empty input for set ID calculation")
    void shouldHandleEmptyInputForSetIdCalculation() {
        // When
        int setId = SetUtils.calculateSetId("", 5);

        // Then
        assertEquals(1, setId);
    }

    @Test
    @DisplayName("Should distribute set IDs across range")
    void shouldDistributeSetIdsAcrossRange() {
        // Given
        int maxSets = 5;
        boolean[] usedSetIds = new boolean[maxSets + 1]; // 1-indexed

        // When - Generate set IDs for different inputs
        for (int i = 0; i < 100; i++) {
            String input = "input-" + i;
            int setId = SetUtils.calculateSetId(input, maxSets);
            usedSetIds[setId] = true;
        }

        // Then - Should use multiple set IDs (not all the same)
        int usedCount = 0;
        for (int i = 1; i <= maxSets; i++) {
            if (usedSetIds[i]) {
                usedCount++;
            }
        }
        assertTrue(usedCount > 1, "Should distribute across multiple set IDs");
    }

    @Test
    @DisplayName("Should validate set ID correctly")
    void shouldValidateSetIdCorrectly() {
        // When & Then - Valid set IDs
        assertTrue(SetUtils.isValidSetId(1));
        assertTrue(SetUtils.isValidSetId(50));
        assertTrue(SetUtils.isValidSetId(99));

        // Invalid set IDs
        assertFalse(SetUtils.isValidSetId(null));
        assertFalse(SetUtils.isValidSetId(0));
        assertFalse(SetUtils.isValidSetId(-1));
        assertFalse(SetUtils.isValidSetId(100));
        assertFalse(SetUtils.isValidSetId(1000));
    }

    @Test
    @DisplayName("Should handle edge cases for set ID validation")
    void shouldHandleEdgeCasesForSetIdValidation() {
        // When & Then - Boundary values
        assertTrue(SetUtils.isValidSetId(1));   // Minimum valid
        assertTrue(SetUtils.isValidSetId(99));  // Maximum valid
        assertFalse(SetUtils.isValidSetId(0));  // Just below minimum
        assertFalse(SetUtils.isValidSetId(100)); // Just above maximum
    }

    @Test
    @DisplayName("Should handle large hash values correctly")
    void shouldHandleLargeHashValuesCorrectly() {
        // Given - Input that might produce large hash
        String largeInput = "This is a very long input string that might produce a large hash value for testing purposes";
        int maxSets = 10;

        // When
        int setId = SetUtils.calculateSetId(largeInput, maxSets);

        // Then
        assertTrue(setId >= 1 && setId <= maxSets);
    }

    @Test
    @DisplayName("Should handle negative hash values correctly")
    void shouldHandleNegativeHashValuesCorrectly() {
        // Given - We can't easily force a negative hash, but we can test the math
        // The implementation uses Math.abs() which should handle negative values
        
        // When - Test with various inputs
        for (int i = 0; i < 50; i++) {
            String input = "test-input-" + i;
            int setId = SetUtils.calculateSetId(input, 7);
            
            // Then
            assertTrue(setId >= 1 && setId <= 7, 
                "Set ID " + setId + " should be in range [1, 7] for input: " + input);
        }
    }
}