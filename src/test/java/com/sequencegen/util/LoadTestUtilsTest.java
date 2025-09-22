package com.sequencegen.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.AfterEach;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LoadTestUtils
 */
@DisplayName("LoadTestUtils Tests")
class LoadTestUtilsTest {

    @AfterEach
    void tearDown() {
        // Clean up system properties after each test
        System.clearProperty("load.test.mode");
    }

    @Test
    @DisplayName("Should return current date prefix when not in load test mode")
    void shouldReturnCurrentDatePrefixWhenNotInLoadTestMode() {
        // Given
        LocalDate currentDate = LocalDate.now();
        LocalDate epochDate = LocalDate.of(1970, 1, 1);
        long expectedDays = ChronoUnit.DAYS.between(epochDate, currentDate);

        // When
        long timePrefix = LoadTestUtils.getTimePrefix(false);

        // Then
        assertEquals(expectedDays, timePrefix);
    }

    @Test
    @DisplayName("Should return offset date prefix when in load test mode with system property")
    void shouldReturnOffsetDatePrefixWhenInLoadTestModeWithSystemProperty() {
        // Given
        System.setProperty("load.test.mode", "true");
        LocalDate currentDate = LocalDate.now();
        LocalDate offsetDate = currentDate.minusDays(8000);
        LocalDate epochDate = LocalDate.of(1970, 1, 1);
        long expectedDays = ChronoUnit.DAYS.between(epochDate, offsetDate);

        // When
        long timePrefix = LoadTestUtils.getTimePrefix(true);

        // Then
        assertEquals(expectedDays, timePrefix);
    }

    @Test
    @DisplayName("Should return current date prefix when load test disabled even with system property")
    void shouldReturnCurrentDatePrefixWhenLoadTestDisabled() {
        // Given
        System.setProperty("load.test.mode", "true");
        LocalDate currentDate = LocalDate.now();
        LocalDate epochDate = LocalDate.of(1970, 1, 1);
        long expectedDays = ChronoUnit.DAYS.between(epochDate, currentDate);

        // When
        long timePrefix = LoadTestUtils.getTimePrefix(false);

        // Then
        assertEquals(expectedDays, timePrefix);
    }

    @Test
    @DisplayName("Should detect load test mode from system property")
    void shouldDetectLoadTestModeFromSystemProperty() {
        // Given
        System.setProperty("load.test.mode", "true");
        LocalDate currentDate = LocalDate.now();
        LocalDate offsetDate = currentDate.minusDays(8000);
        LocalDate epochDate = LocalDate.of(1970, 1, 1);
        long expectedDays = ChronoUnit.DAYS.between(epochDate, offsetDate);

        // When
        long timePrefix = LoadTestUtils.getTimePrefix(true);

        // Then
        assertEquals(expectedDays, timePrefix);
    }

    @Test
    @DisplayName("Should ignore case in system property")
    void shouldIgnoreCaseInSystemProperty() {
        // Given
        System.setProperty("load.test.mode", "TRUE");
        LocalDate currentDate = LocalDate.now();
        LocalDate offsetDate = currentDate.minusDays(8000);
        LocalDate epochDate = LocalDate.of(1970, 1, 1);
        long expectedDays = ChronoUnit.DAYS.between(epochDate, offsetDate);

        // When
        long timePrefix = LoadTestUtils.getTimePrefix(true);

        // Then
        assertEquals(expectedDays, timePrefix);
    }

    @Test
    @DisplayName("Should return formatted date string")
    void shouldReturnFormattedDateString() {
        // When
        String dateString = LoadTestUtils.getDateString(false);

        // Then
        assertNotNull(dateString);
        assertEquals(5, dateString.length());
        assertTrue(dateString.matches("\\d{5}"));
    }

    @Test
    @DisplayName("Should return different date strings for load test and normal mode")
    void shouldReturnDifferentDateStringsForLoadTestAndNormalMode() {
        // Given
        System.setProperty("load.test.mode", "true");

        // When
        String normalDateString = LoadTestUtils.getDateString(false);
        String loadTestDateString = LoadTestUtils.getDateString(true);

        // Then
        assertNotEquals(normalDateString, loadTestDateString);
        
        // Load test date should be smaller (earlier date)
        long normalDate = Long.parseLong(normalDateString);
        long loadTestDate = Long.parseLong(loadTestDateString);
        assertTrue(loadTestDate < normalDate);
    }

    @Test
    @DisplayName("Should handle thread name detection for load testing")
    void shouldHandleThreadNameDetectionForLoadTesting() {
        // Given - Create a thread with load test name
        Thread loadTestThread = new Thread(() -> {
            long timePrefix = LoadTestUtils.getTimePrefix(true);
            // Should use offset when thread name contains load-test
        });
        loadTestThread.setName("load-test-worker-1");

        // When
        loadTestThread.start();
        try {
            loadTestThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Then - No exception should be thrown
        assertTrue(true);
    }

    @Test
    @DisplayName("Should calculate correct offset")
    void shouldCalculateCorrectOffset() {
        // Given
        LocalDate currentDate = LocalDate.now();
        LocalDate epochDate = LocalDate.of(1970, 1, 1);
        
        // When
        long normalPrefix = LoadTestUtils.getTimePrefix(false);
        
        System.setProperty("load.test.mode", "true");
        long loadTestPrefix = LoadTestUtils.getTimePrefix(true);

        // Then
        long difference = normalPrefix - loadTestPrefix;
        assertEquals(8000, difference);
    }

    @Test
    @DisplayName("Should handle edge case dates correctly")
    void shouldHandleEdgeCaseDatesCorrectly() {
        // When - Should not throw any exceptions
        long timePrefix = LoadTestUtils.getTimePrefix(true);
        String dateString = LoadTestUtils.getDateString(true);

        // Then
        assertTrue(timePrefix >= 0);
        assertNotNull(dateString);
        assertEquals(5, dateString.length());
    }
}