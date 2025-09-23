package com.sequencegen.util;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 用于序列隔离的负载测试工具
 */
public class LoadTestUtils {

    private static final int LOAD_TEST_OFFSET_DAYS = 8000;
    private static final LocalDate EPOCH_DATE = LocalDate.of(1970, 1, 1);

    /**
     * 获取序列生成的时间前缀
     * 在负载测试模式下，返回8000天前的日期以避免冲突
     */
    public static long getTimePrefix(boolean isLoadTest) {
        LocalDate currentDate = LocalDate.now();
        
        if (isLoadTest && isLoadTestEnvironment()) {
            // 为负载测试隔离偏移8000天
            currentDate = currentDate.minusDays(LOAD_TEST_OFFSET_DAYS);
        }
        
        // 计算自纪元以来的天数
        long daysSinceEpoch = ChronoUnit.DAYS.between(EPOCH_DATE, currentDate);
        
        return daysSinceEpoch;
    }

    /**
     * 检查当前环境是否为负载测试
     * 可以通过系统属性、环境变量或其他方式确定
     */
    private static boolean isLoadTestEnvironment() {
        // 检查系统属性
        String loadTestFlag = System.getProperty("load.test.mode");
        if ("true".equalsIgnoreCase(loadTestFlag)) {
            return true;
        }
        
        // 检查环境变量
        String envFlag = System.getenv("LOAD_TEST_MODE");
        if ("true".equalsIgnoreCase(envFlag)) {
            return true;
        }
        
        // 检查线程名称（在负载测试框架中常见）
        String threadName = Thread.currentThread().getName();
        return threadName.contains("load-test") || threadName.contains("stress-test");
    }

    /**
     * 获取用于序列命名的格式化日期字符串
     */
    public static String getDateString(boolean isLoadTest) {
        long timePrefix = getTimePrefix(isLoadTest);
        return String.format("%05d", timePrefix); // 5位数格式
    }
}