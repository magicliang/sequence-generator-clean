package com.sequencegen.util;

/**
 * Set-based deployment utilities
 */
public class SetUtils {

    /**
     * Get source code for sequence formatting
     */
    public static String getSourceCode(String source) {
        if (source == null || source.trim().isEmpty()) {
            return "1"; // Default source
        }
        
        switch (source.toUpperCase()) {
            case "WEB":
                return "1";
            case "MOBILE":
                return "2";
            case "API":
                return "3";
            case "BATCH":
                return "4";
            default:
                return "9"; // Unknown source
        }
    }

    /**
     * Calculate set ID based on hash for load balancing
     */
    public static int calculateSetId(String input, int maxSets) {
        if (input == null || input.isEmpty()) {
            return 1;
        }
        
        int hash = input.hashCode();
        return Math.abs(hash % maxSets) + 1;
    }

    /**
     * Validate set ID range
     */
    public static boolean isValidSetId(Integer setId) {
        return setId != null && setId >= 1 && setId <= 99;
    }
}