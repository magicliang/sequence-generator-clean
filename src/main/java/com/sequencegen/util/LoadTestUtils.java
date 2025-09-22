package com.sequencegen.util;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Load testing utilities for sequence isolation
 */
public class LoadTestUtils {

    private static final int LOAD_TEST_OFFSET_DAYS = 8000;
    private static final LocalDate EPOCH_DATE = LocalDate.of(1970, 1, 1);

    /**
     * Get time prefix for sequence generation
     * In load test mode, returns a date 8000 days in the past to avoid conflicts
     */
    public static long getTimePrefix(boolean isLoadTest) {
        LocalDate currentDate = LocalDate.now();
        
        if (isLoadTest && isLoadTestEnvironment()) {
            // Offset by 8000 days for load testing isolation
            currentDate = currentDate.minusDays(LOAD_TEST_OFFSET_DAYS);
        }
        
        // Calculate days since epoch
        long daysSinceEpoch = ChronoUnit.DAYS.between(EPOCH_DATE, currentDate);
        
        return daysSinceEpoch;
    }

    /**
     * Check if current environment is load testing
     * This can be determined by system properties, environment variables, or other means
     */
    private static boolean isLoadTestEnvironment() {
        // Check system property
        String loadTestFlag = System.getProperty("load.test.mode");
        if ("true".equalsIgnoreCase(loadTestFlag)) {
            return true;
        }
        
        // Check environment variable
        String envFlag = System.getenv("LOAD_TEST_MODE");
        if ("true".equalsIgnoreCase(envFlag)) {
            return true;
        }
        
        // Check thread name (common in load testing frameworks)
        String threadName = Thread.currentThread().getName();
        return threadName.contains("load-test") || threadName.contains("stress-test");
    }

    /**
     * Get formatted date string for sequence naming
     */
    public static String getDateString(boolean isLoadTest) {
        long timePrefix = getTimePrefix(isLoadTest);
        return String.format("%05d", timePrefix); // 5-digit format
    }
}