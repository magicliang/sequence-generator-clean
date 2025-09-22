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

    private static final int CACHE_LEVELS = 3;
    
    // Three-level cache maps for rotation
    private static final List<ConcurrentHashMap<String, BufferSegment>> CACHE_MAPS = 
            Lists.newArrayList(
                new ConcurrentHashMap<>(),
                new ConcurrentHashMap<>(), 
                new ConcurrentHashMap<>()
            );

    /**
     * Get buffer segment for sequence name
     */
    public BufferSegment getBuffer(String sequenceName) {
        long currentTime = System.currentTimeMillis();
        int cacheIndex = (int) (currentTime % CACHE_LEVELS);
        
        ConcurrentHashMap<String, BufferSegment> cacheMap = CACHE_MAPS.get(cacheIndex);
        
        return cacheMap.computeIfAbsent(sequenceName, key -> {
            log.debug("Creating new buffer segment for sequence: {}", key);
            return new BufferSegment(key);
        });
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
            long current = currentValue.incrementAndGet();
            
            if (current > maxValue) {
                // Buffer exhausted, need refresh
                setNeedRefresh(true);
                return null;
            }
            
            return current;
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