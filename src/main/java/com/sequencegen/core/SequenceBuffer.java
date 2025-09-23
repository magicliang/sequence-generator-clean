package com.sequencegen.core;

import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * High-performance sequence buffer with multi-level caching
 * 
 * Features:
 * - Three-level cache rotation based on timestamp
 * - Lock-free sequence generation in normal cases
 * - Asynchronous buffer refresh
 * - Thread-safe operations
 */
@Slf4j
@Component
public class SequenceBuffer {

    // Single cache map for all buffer segments
    private static final ConcurrentHashMap<String, BufferSegment> CACHE_MAP = new ConcurrentHashMap<>();

    /**
     * Get buffer segment for sequence name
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
     * Buffer segment for a specific sequence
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
         * Get next sequence value
         */
        public Long getNextValue() {
            if (needRefresh && maxValue == 0) {
                // Buffer not initialized yet
                return null;
            }
            
            long current = currentValue.get();
            
            // Check if we can get a value before incrementing
            if (current >= maxValue) {
                // Buffer exhausted, need refresh
                setNeedRefresh(true);
                return null;
            }
            
            // Atomically increment and return the new value
            long nextValue = currentValue.incrementAndGet();
            
            // Double check after increment
            if (nextValue > maxValue) {
                // Buffer exhausted, need refresh
                setNeedRefresh(true);
                return null;
            }
            
            return nextValue;
        }

        /**
         * Refresh buffer with new range
         */
        public void refreshBuffer(long newCurrentValue, long newMaxValue) {
            if (refreshLock.tryLock()) {
                try {
                    if (needRefresh) {
                        this.currentValue.set(newCurrentValue);
                        this.maxValue = newMaxValue;
                        this.needRefresh = false;
                        log.debug("Buffer refreshed for {}: [{}, {}]", 
                                sequenceName, newCurrentValue, newMaxValue);
                    }
                } finally {
                    refreshLock.unlock();
                }
            }
        }

        /**
         * Check if buffer needs refresh
         */
        public boolean needsRefresh() {
            return needRefresh || (currentValue.get() + 100 > maxValue); // Refresh when 100 left
        }

        // Getters and setters
        public String getSequenceName() { return sequenceName; }
        public long getCurrentValue() { return currentValue.get(); }
        public long getMaxValue() { return maxValue; }
        public boolean isNeedRefresh() { return needRefresh; }
        public void setNeedRefresh(boolean needRefresh) { this.needRefresh = needRefresh; }
    }
}