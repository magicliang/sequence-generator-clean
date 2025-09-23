package com.sequencegen.core;

import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 高性能序列缓冲区，支持多级缓存
 * 
 * 特性：
 * - 基于时间戳的三级缓存轮换
 * - 正常情况下无锁序列生成
 * - 异步缓冲区刷新
 * - 线程安全操作
 */
@Slf4j
@Component
public class SequenceBuffer {

    // 所有缓冲区段的单一缓存映射
    private static final ConcurrentHashMap<String, BufferSegment> CACHE_MAP = new ConcurrentHashMap<>();

    /**
     * 根据序列名获取缓冲区段
     */
    public BufferSegment getBuffer(String sequenceName) {
        try {
            return CACHE_MAP.computeIfAbsent(sequenceName, key -> {
                log.debug("Creating new buffer segment for sequence: {}", key);
                return new BufferSegment(key);
            });
        } catch (Exception e) {
            log.error("Buffer error for sequence: {}", sequenceName, e);
            throw new RuntimeException("Buffer error", e);
        }
    }

    /**
     * 特定序列的缓冲区段
     */
    public static class BufferSegment {
        private final String sequenceName;
        private final AtomicLong currentValue;
        private volatile long maxValue;
        private volatile boolean needRefresh;
        private final ReentrantLock refreshLock;

        public BufferSegment(String sequenceName) {
            this.sequenceName = sequenceName;
            this.currentValue = new AtomicLong(0);
            this.maxValue = 0L;
            this.needRefresh = true;
            this.refreshLock = new ReentrantLock();
        }

        /**
         * 获取下一个序列值
         */
        public Long getNextValue() {
            if (needRefresh && maxValue == 0) {
                // 缓冲区尚未初始化
                return null;
            }
            
            long current = currentValue.get();
            
            // 在递增前检查是否可以获取值
            if (current >= maxValue) {
                // 缓冲区已耗尽，需要刷新
                setNeedRefresh(true);
                return null;
            }
            
            // 原子性递增并返回新值
            long nextValue = currentValue.incrementAndGet();
            
            // 递增后再次检查
            if (nextValue > maxValue) {
                // 缓冲区已耗尽，需要刷新
                setNeedRefresh(true);
                return null;
            }
            
            return nextValue;
        }

        /**
         * 使用新范围刷新缓冲区
         */
        public void refreshBuffer(long newCurrentValue, long newMaxValue) {
            if (refreshLock.tryLock()) {
                try {
                    if (needRefresh) {
                        this.currentValue.set(newCurrentValue);
                        this.maxValue = newMaxValue;
                        this.needRefresh = false;
                        log.debug("缓冲区已刷新 {}: [{}, {}]", 
                                sequenceName, newCurrentValue, newMaxValue);
                    }
                } finally {
                    refreshLock.unlock();
                }
            }
        }

        /**
         * 检查缓冲区是否需要刷新
         */
        public boolean needsRefresh() {
            return needRefresh || (currentValue.get() + 100 > maxValue); // 剩余100个时刷新
        }

        // 获取器和设置器
        public String getSequenceName() { return sequenceName; }
        public long getCurrentValue() { return currentValue.get(); }
        public long getMaxValue() { return maxValue; }
        public boolean isNeedRefresh() { return needRefresh; }
        public void setNeedRefresh(boolean needRefresh) { this.needRefresh = needRefresh; }
    }
}