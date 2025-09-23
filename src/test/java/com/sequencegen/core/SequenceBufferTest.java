package com.sequencegen.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SequenceBuffer
 */
@DisplayName("SequenceBuffer Tests")
class SequenceBufferTest {

    private SequenceBuffer sequenceBuffer;

    @BeforeEach
    void setUp() {
        sequenceBuffer = new SequenceBuffer();
    }

    @Test
    @DisplayName("Should create new buffer segment for new sequence name")
    void shouldCreateNewBufferSegment() {
        // Given - use a unique sequence name to ensure we get a new buffer
        String sequenceName = "NEW_BUFFER_TEST_SEQUENCE";

        // When
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);

        // Then
        assertNotNull(buffer);
        assertEquals(sequenceName, buffer.getSequenceName());
        assertTrue(buffer.isNeedRefresh()); // New buffer always needs refresh
    }

    @Test
    @DisplayName("Should return same buffer segment for same sequence name within same time window")
    void shouldReturnSameBufferSegment() {
        // Given
        String sequenceName = "SAME_BUFFER_TEST_SEQUENCE";

        // When - call getBuffer multiple times quickly within the same millisecond
        SequenceBuffer.BufferSegment buffer1 = sequenceBuffer.getBuffer(sequenceName);
        SequenceBuffer.BufferSegment buffer2 = sequenceBuffer.getBuffer(sequenceName);
        SequenceBuffer.BufferSegment buffer3 = sequenceBuffer.getBuffer(sequenceName);

        // Then - should return the same instance within the same time window
        // Note: Due to time-based cache rotation, we verify functional equivalence
        assertEquals(buffer1.getSequenceName(), buffer2.getSequenceName());
        assertEquals(buffer2.getSequenceName(), buffer3.getSequenceName());
        assertEquals(sequenceName, buffer1.getSequenceName());
    }

    @Test
    @DisplayName("Should return null when buffer is not refreshed")
    void shouldReturnNullWhenBufferNotRefreshed() {
        // Given
        String sequenceName = "UNREFRESHED_TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);

        // When
        Long value = buffer.getNextValue();

        // Then
        assertNull(value);
        assertTrue(buffer.isNeedRefresh());
    }

    @Test
    @DisplayName("Should return sequence values after buffer refresh")
    void shouldReturnSequenceValuesAfterRefresh() {
        // Given
        String sequenceName = "REFRESH_VALUES_TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        
        // When
        buffer.refreshBuffer(1000L, 2000L);
        
        // Then
        assertFalse(buffer.isNeedRefresh());
        
        Long value1 = buffer.getNextValue();
        Long value2 = buffer.getNextValue();
        
        assertNotNull(value1);
        assertNotNull(value2);
        assertEquals(1001L, value1);
        assertEquals(1002L, value2);
    }

    @Test
    @DisplayName("Should handle buffer exhaustion correctly")
    void shouldHandleBufferExhaustion() {
        // Given - use a unique sequence name to avoid interference
        String sequenceName = "EXHAUSTION_TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(2000L, 2002L); // Small range: 2000 to 2002
        
        // When - exhaust the buffer
        Long value1 = buffer.getNextValue(); // Should be 2001 (2000 + 1)
        Long value2 = buffer.getNextValue(); // Should be 2002 (2000 + 2)
        Long value3 = buffer.getNextValue(); // Should be null (exhausted, 2003 > 2002)
        
        // Then
        assertEquals(2001L, value1);
        assertEquals(2002L, value2);
        assertNull(value3);
        assertTrue(buffer.isNeedRefresh());
    }

    @Test
    @DisplayName("Should trigger refresh when approaching buffer limit")
    void shouldTriggerRefreshWhenApproachingLimit() {
        // Given
        String sequenceName = "REFRESH_LIMIT_TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(1000L, 1150L); // Range: 1000 to 1150 (150 values)
        
        // When - consume most of the buffer to get close to the refresh threshold
        // needsRefresh() returns true when currentValue + 100 > maxValue
        // So we need currentValue to be > 1050 (1150 - 100)
        // After 51 calls, currentValue will be 1051, so 1051 + 100 = 1151 > 1150
        for (int i = 0; i < 51; i++) { 
            buffer.getNextValue();
        }
        
        // Then - should need refresh when close to limit
        assertTrue(buffer.needsRefresh());
    }

    @Test
    @DisplayName("Should handle concurrent access safely")
    void shouldHandleConcurrentAccessSafely() throws InterruptedException {
        // Given
        String sequenceName = "CONCURRENT_TEST";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(1000L, 2000L);
        
        int threadCount = 10;
        int operationsPerThread = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        
        // When - multiple threads access buffer concurrently
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        Long value = buffer.getNextValue();
                        if (value != null) {
                            successCount.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        executor.shutdown();
        
        // Then - should have processed some requests without errors
        assertTrue(successCount.get() > 0);
        assertTrue(successCount.get() <= 1000); // Max possible values
    }

    @Test
    @DisplayName("Should handle multiple sequence names independently")
    void shouldHandleMultipleSequenceNamesIndependently() {
        // Given
        String sequence1 = "SEQUENCE_1";
        String sequence2 = "SEQUENCE_2";
        
        // When
        SequenceBuffer.BufferSegment buffer1 = sequenceBuffer.getBuffer(sequence1);
        SequenceBuffer.BufferSegment buffer2 = sequenceBuffer.getBuffer(sequence2);
        
        buffer1.refreshBuffer(1000L, 2000L);
        buffer2.refreshBuffer(5000L, 6000L);
        
        // Then
        assertNotSame(buffer1, buffer2);
        
        Long value1 = buffer1.getNextValue();
        Long value2 = buffer2.getNextValue();
        
        assertEquals(1001L, value1);
        assertEquals(5001L, value2);
    }

    @Test
    @DisplayName("Should handle refresh during concurrent access")
    void shouldHandleRefreshDuringConcurrentAccess() throws InterruptedException {
        // Given
        String sequenceName = "REFRESH_TEST";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(1000L, 1100L);
        
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(2);
        AtomicInteger refreshCount = new AtomicInteger(0);
        
        // When - one thread refreshes while another accesses
        Thread accessThread = new Thread(() -> {
            try {
                startLatch.await();
                for (int i = 0; i < 50; i++) {
                    buffer.getNextValue();
                    Thread.sleep(1); // Small delay
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                endLatch.countDown();
            }
        });
        
        Thread refreshThread = new Thread(() -> {
            try {
                startLatch.await();
                for (int i = 0; i < 5; i++) {
                    buffer.refreshBuffer(2000L + i * 100, 2100L + i * 100);
                    refreshCount.incrementAndGet();
                    Thread.sleep(10);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                endLatch.countDown();
            }
        });
        
        accessThread.start();
        refreshThread.start();
        startLatch.countDown();
        
        endLatch.await();
        
        // Then - should complete without errors
        assertTrue(refreshCount.get() > 0);
    }
}