package com.sequencegen.util;

/**
 * 基于集合部署的工具
 */
public class SetUtils {

    /**
     * 获取用于序列格式化的源代码
     */
    public static String getSourceCode(String source) {
        if (source == null || source.trim().isEmpty()) {
            return "1"; // 默认源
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
                return "9"; // 未知源
        }
    }

    /**
     * 基于哈希计算集合ID以实现负载均衡
     */
    public static int calculateSetId(String input, int maxSets) {
        if (input == null || input.isEmpty()) {
            return 1;
        }
        
        int hash = input.hashCode();
        return Math.abs(hash % maxSets) + 1;
    }

    /**
     * 验证集合ID范围
     */
    public static boolean isValidSetId(Integer setId) {
        return setId != null && setId >= 1 && setId <= 99;
    }
}